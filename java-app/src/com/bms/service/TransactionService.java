package com.bms.service;

import com.bms.dao.*;
import com.bms.db.DatabaseManager;
import com.bms.model.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

/**
 * TransactionService — Core Banking Transaction Engine.
 * 
 * Provides thread-safe deposit, withdrawal, and transfer operations with
 * full ACID compliance. Transfers are intercepted by the FraudInterceptor
 * for ML-based anomaly detection before commit.
 * 
 * Transaction Flow (Transfer):
 *   1. BEGIN transaction (autoCommit=false)
 *   2. LOCK source and destination accounts (SELECT ... FOR UPDATE)
 *   3. VALIDATE balances and account status
 *   4. STAGE balance mutations
 *   5. INTERCEPT — send to FraudInterceptor for ML scoring
 *   6. COMMIT or ROLLBACK based on interception result
 *   7. LOG to audit trail
 */
public class TransactionService {

    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private final QuarantineDAO quarantineDAO = new QuarantineDAO();
    private final FraudInterceptor fraudInterceptor = new FraudInterceptor();

    // Synchronization lock for thread safety
    private static final Object TRANSFER_LOCK = new Object();

    // =========================================================================
    // DEPOSIT
    // =========================================================================

    /**
     * Deposit funds into an account.
     * Thread-safe with ACID transaction boundaries.
     *
     * @param accountId  Target account ID
     * @param amount     Amount to deposit (must be positive)
     * @param userId     User initiating the deposit
     * @return TransactionResult indicating success or failure
     */
    public TransactionResult deposit(int accountId, BigDecimal amount, int userId) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return new TransactionResult(false, "Deposit amount must be positive.", null);
        }

        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();

            // Lock the account row
            Account account = accountDAO.getForUpdate(conn, accountId);
            if (account == null) {
                return new TransactionResult(false, "Account not found.", null);
            }
            if (!"ACTIVE".equals(account.getStatus())) {
                return new TransactionResult(false, "Account is not active.", null);
            }

            // Update balance
            BigDecimal newBalance = account.getBalance().add(amount);
            accountDAO.updateBalance(conn, accountId, newBalance);

            // Create transaction record
            Transaction txn = new Transaction("DEPOSIT", amount, null, accountId,
                    "SUCCESS", "Deposit of $" + amount);
            int txnId = transactionDAO.insertTransaction(conn, txn);

            // Log to audit trail
            auditLogDAO.log(conn, userId, "DEPOSIT", "TRANSACTION", txnId,
                    "{\"amount\": " + amount + ", \"account\": \"" +
                    account.getAccountNumber() + "\", \"new_balance\": " + newBalance + "}",
                    "INFO");

            conn.commit();
            System.out.println("[TXN] Deposit successful: $" + amount + " → " +
                    account.getAccountNumber() + " (New balance: $" + newBalance + ")");

            return new TransactionResult(true,
                    "Deposit of $" + amount + " successful. New balance: $" + newBalance,
                    txnId);

        } catch (Exception e) {
            DatabaseManager.rollbackTransaction(conn);
            System.err.println("[TXN] Deposit failed: " + e.getMessage());
            return new TransactionResult(false, "Deposit failed: " + e.getMessage(), null);

        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    // =========================================================================
    // WITHDRAWAL
    // =========================================================================

    /**
     * Withdraw funds from an account.
     * Thread-safe with ACID transaction boundaries.
     *
     * @param accountId  Source account ID
     * @param amount     Amount to withdraw (must be positive, <= balance)
     * @param userId     User initiating the withdrawal
     * @return TransactionResult indicating success or failure
     */
    public TransactionResult withdraw(int accountId, BigDecimal amount, int userId) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return new TransactionResult(false, "Withdrawal amount must be positive.", null);
        }

        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();

            // Lock the account row
            Account account = accountDAO.getForUpdate(conn, accountId);
            if (account == null) {
                return new TransactionResult(false, "Account not found.", null);
            }
            if (!"ACTIVE".equals(account.getStatus())) {
                return new TransactionResult(false, "Account is not active.", null);
            }
            if (account.getBalance().compareTo(amount) < 0) {
                // Insufficient funds — log and abort
                Transaction txn = new Transaction("WITHDRAWAL", amount, accountId, null,
                        "FAILED", "Insufficient funds");
                transactionDAO.insertTransaction(conn, txn);
                auditLogDAO.log(conn, userId, "WITHDRAWAL_FAILED", "TRANSACTION", null,
                        "{\"reason\": \"Insufficient funds\", \"balance\": " +
                        account.getBalance() + ", \"requested\": " + amount + "}",
                        "WARNING");
                conn.commit();
                return new TransactionResult(false, "Insufficient funds.", null);
            }

            // Update balance
            BigDecimal newBalance = account.getBalance().subtract(amount);
            accountDAO.updateBalance(conn, accountId, newBalance);

            // Create transaction record
            Transaction txn = new Transaction("WITHDRAWAL", amount, accountId, null,
                    "SUCCESS", "Withdrawal of $" + amount);
            int txnId = transactionDAO.insertTransaction(conn, txn);

            // Log to audit trail
            auditLogDAO.log(conn, userId, "WITHDRAWAL", "TRANSACTION", txnId,
                    "{\"amount\": " + amount + ", \"account\": \"" +
                    account.getAccountNumber() + "\", \"new_balance\": " + newBalance + "}",
                    "INFO");

            conn.commit();
            System.out.println("[TXN] Withdrawal successful: $" + amount + " from " +
                    account.getAccountNumber() + " (New balance: $" + newBalance + ")");

            return new TransactionResult(true,
                    "Withdrawal of $" + amount + " successful. New balance: $" + newBalance,
                    txnId);

        } catch (Exception e) {
            DatabaseManager.rollbackTransaction(conn);
            System.err.println("[TXN] Withdrawal failed: " + e.getMessage());
            return new TransactionResult(false, "Withdrawal failed: " + e.getMessage(), null);

        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    // =========================================================================
    // TRANSFER (with ML Fraud Interception)
    // =========================================================================

    /**
     * Transfer funds between accounts with ML-based fraud detection.
     * 
     * This is the most complex operation — it integrates the FraudInterceptor
     * pipeline to screen transfers for anomalies before committing.
     *
     * @param fromAccountId  Source account ID
     * @param toAccountId    Destination account ID
     * @param amount         Amount to transfer
     * @param userId         User initiating the transfer
     * @return TransactionResult indicating success, failure, or quarantine
     */
    public TransactionResult transfer(int fromAccountId, int toAccountId,
                                       BigDecimal amount, int userId) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return new TransactionResult(false, "Transfer amount must be positive.", null);
        }
        if (fromAccountId == toAccountId) {
            return new TransactionResult(false, "Cannot transfer to the same account.", null);
        }

        Connection conn = null;

        // Synchronized block to prevent double-spending under concurrent access
        synchronized (TRANSFER_LOCK) {
            try {
                conn = DatabaseManager.getInstance().getConnection();

                // === STEP 1 & 2: LOCK ROWS ===
                // Always lock in account_id order to prevent deadlocks
                int firstLock = Math.min(fromAccountId, toAccountId);
                int secondLock = Math.max(fromAccountId, toAccountId);

                Account firstAccount = accountDAO.getForUpdate(conn, firstLock);
                Account secondAccount = accountDAO.getForUpdate(conn, secondLock);

                Account fromAccount = (fromAccountId == firstLock) ? firstAccount : secondAccount;
                Account toAccount = (toAccountId == firstLock) ? firstAccount : secondAccount;

                // === STEP 3: VALIDATE ===
                if (fromAccount == null || toAccount == null) {
                    return new TransactionResult(false, "One or both accounts not found.", null);
                }
                if (!"ACTIVE".equals(fromAccount.getStatus())) {
                    return new TransactionResult(false, "Source account is not active.", null);
                }
                if (!"ACTIVE".equals(toAccount.getStatus())) {
                    return new TransactionResult(false, "Destination account is not active.", null);
                }
                if (fromAccount.getBalance().compareTo(amount) < 0) {
                    Transaction txn = new Transaction("TRANSFER", amount, fromAccountId,
                            toAccountId, "FAILED", "Insufficient funds");
                    transactionDAO.insertTransaction(conn, txn);
                    auditLogDAO.log(conn, userId, "TRANSFER_FAILED", "TRANSACTION", null,
                            "{\"reason\": \"Insufficient funds\"}", "WARNING");
                    conn.commit();
                    return new TransactionResult(false, "Insufficient funds.", null);
                }

                // === STEP 4: STAGE BALANCE MUTATIONS ===
                BigDecimal newFromBalance = fromAccount.getBalance().subtract(amount);
                BigDecimal newToBalance = toAccount.getBalance().add(amount);

                // === STEP 5: ML FRAUD INTERCEPTION ===
                FraudInterceptor.InterceptResult interceptResult =
                        fraudInterceptor.evaluate(conn, fromAccountId, toAccountId, amount, userId);

                if (interceptResult.isFlagged()) {
                    // === QUARANTINE: Anomaly detected ===
                    // Record the transaction as QUARANTINED (don't update balances)
                    Transaction txn = new Transaction("TRANSFER", amount, fromAccountId,
                            toAccountId, "QUARANTINED",
                            "Flagged by ML: " + interceptResult.getMessage());
                    txn.setAnomalyScore(interceptResult.getAnomalyScore());
                    int txnId = transactionDAO.insertTransaction(conn, txn);

                    // Register in quarantine queue
                    fraudInterceptor.quarantine(conn, txnId, fromAccountId, toAccountId,
                            amount, interceptResult.getAnomalyScore(),
                            interceptResult.getFeatures(), userId);

                    conn.commit();
                    System.out.println("[TXN] Transfer QUARANTINED — anomaly score: " +
                            interceptResult.getAnomalyScore());

                    return new TransactionResult(false,
                            "⚠ Transfer flagged for review. Anomaly score: " +
                            String.format("%.4f", interceptResult.getAnomalyScore()) +
                            ". An administrator will review this transaction.",
                            txnId, true, interceptResult.getAnomalyScore());

                } else {
                    // === COMMIT: Transaction is normal ===
                    accountDAO.updateBalance(conn, fromAccountId, newFromBalance);
                    accountDAO.updateBalance(conn, toAccountId, newToBalance);

                    Transaction txn = new Transaction("TRANSFER", amount, fromAccountId,
                            toAccountId, "SUCCESS",
                            "Transfer to " + toAccount.getAccountNumber());
                    txn.setAnomalyScore(interceptResult.getAnomalyScore());
                    int txnId = transactionDAO.insertTransaction(conn, txn);

                    // Audit log
                    auditLogDAO.log(conn, userId, "TRANSFER_SUCCESS", "TRANSACTION", txnId,
                            "{\"amount\": " + amount +
                            ", \"from\": \"" + fromAccount.getAccountNumber() +
                            "\", \"to\": \"" + toAccount.getAccountNumber() +
                            "\", \"anomaly_score\": " + interceptResult.getAnomalyScore() + "}",
                            "INFO");

                    conn.commit();
                    System.out.println("[TXN] Transfer successful: $" + amount +
                            " from " + fromAccount.getAccountNumber() +
                            " to " + toAccount.getAccountNumber());

                    return new TransactionResult(true,
                            "Transfer of $" + amount + " successful.",
                            txnId, false, interceptResult.getAnomalyScore());
                }

            } catch (Exception e) {
                DatabaseManager.rollbackTransaction(conn);
                System.err.println("[TXN] Transfer failed: " + e.getMessage());
                e.printStackTrace();
                return new TransactionResult(false,
                        "Transfer failed: " + e.getMessage(), null);

            } finally {
                DatabaseManager.closeConnection(conn);
            }
        }
    }

    // =========================================================================
    // ADMIN: Approve quarantined transfer
    // =========================================================================

    /**
     * Approve a quarantined transfer — executes the originally blocked transfer.
     *
     * @param quarantineId  ID of the quarantine entry
     * @param adminUserId   Admin user performing the approval
     * @param notes         Admin notes
     * @return TransactionResult
     */
    public TransactionResult approveQuarantined(int quarantineId, int adminUserId, String notes) {
        Connection conn = null;
        synchronized (TRANSFER_LOCK) {
            try {
                conn = DatabaseManager.getInstance().getConnection();

                // Get quarantine entry
                QuarantineEntry entry = quarantineDAO.findById(conn, quarantineId);
                if (entry == null) {
                    return new TransactionResult(false, "Quarantine entry not found.", null);
                }
                if (!"PENDING".equals(entry.getResolution())) {
                    return new TransactionResult(false, "Entry already resolved.", null);
                }

                // Lock and validate accounts
                Account fromAccount = accountDAO.getForUpdate(conn, entry.getFromAccountId());
                Account toAccount = accountDAO.getForUpdate(conn, entry.getToAccountId());

                if (fromAccount == null || toAccount == null) {
                    return new TransactionResult(false, "Account(s) no longer exist.", null);
                }
                if (fromAccount.getBalance().compareTo(entry.getAmount()) < 0) {
                    // Reject if insufficient funds now
                    quarantineDAO.resolveEntry(conn, quarantineId, "REJECTED", adminUserId,
                            "Auto-rejected: insufficient funds");
                    conn.commit();
                    return new TransactionResult(false,
                            "Insufficient funds — transfer cannot be approved.", null);
                }

                // Execute the transfer
                BigDecimal newFromBalance = fromAccount.getBalance().subtract(entry.getAmount());
                BigDecimal newToBalance = toAccount.getBalance().add(entry.getAmount());
                accountDAO.updateBalance(conn, entry.getFromAccountId(), newFromBalance);
                accountDAO.updateBalance(conn, entry.getToAccountId(), newToBalance);

                // Update original transaction status
                transactionDAO.updateStatus(conn, entry.getTransactionId(), "SUCCESS");

                // Resolve quarantine entry
                quarantineDAO.resolveEntry(conn, quarantineId, "APPROVED", adminUserId, notes);

                // Audit log
                auditLogDAO.log(conn, adminUserId, "QUARANTINE_APPROVED", "TRANSACTION",
                        entry.getTransactionId(),
                        "{\"quarantine_id\": " + quarantineId +
                        ", \"amount\": " + entry.getAmount() + ", \"notes\": \"" + notes + "\"}",
                        "INFO");

                conn.commit();
                return new TransactionResult(true,
                        "Transfer approved and executed successfully.", entry.getTransactionId());

            } catch (Exception e) {
                DatabaseManager.rollbackTransaction(conn);
                return new TransactionResult(false, "Approval failed: " + e.getMessage(), null);
            } finally {
                DatabaseManager.closeConnection(conn);
            }
        }
    }

    /**
     * Reject a quarantined transfer — permanently blocks it.
     */
    public TransactionResult rejectQuarantined(int quarantineId, int adminUserId, String notes) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();

            QuarantineEntry entry = quarantineDAO.findById(conn, quarantineId);
            if (entry == null) {
                return new TransactionResult(false, "Quarantine entry not found.", null);
            }
            if (!"PENDING".equals(entry.getResolution())) {
                return new TransactionResult(false, "Entry already resolved.", null);
            }

            // Update transaction status to FAILED
            transactionDAO.updateStatus(conn, entry.getTransactionId(), "FAILED");

            // Resolve quarantine entry
            quarantineDAO.resolveEntry(conn, quarantineId, "REJECTED", adminUserId, notes);

            // Audit log
            auditLogDAO.log(conn, adminUserId, "QUARANTINE_REJECTED", "TRANSACTION",
                    entry.getTransactionId(),
                    "{\"quarantine_id\": " + quarantineId +
                    ", \"amount\": " + entry.getAmount() + ", \"notes\": \"" + notes + "\"}",
                    "WARNING");

            conn.commit();
            return new TransactionResult(true,
                    "Transfer rejected and blocked.", entry.getTransactionId());

        } catch (Exception e) {
            DatabaseManager.rollbackTransaction(conn);
            return new TransactionResult(false, "Rejection failed: " + e.getMessage(), null);
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    // =========================================================================
    // GET TRANSACTION HISTORY
    // =========================================================================

    /**
     * Get transaction history for an account.
     */
    public List<Transaction> getTransactionHistory(int accountId, int limit) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            List<Transaction> history = transactionDAO.getHistoryByAccountId(conn, accountId, limit);
            conn.commit();
            return history;
        } catch (Exception e) {
            DatabaseManager.rollbackTransaction(conn);
            System.err.println("[TXN] Failed to get history: " + e.getMessage());
            return List.of();
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    // =========================================================================
    // TransactionResult inner class
    // =========================================================================

    /**
     * Result wrapper for transaction operations.
     */
    public static class TransactionResult {
        private final boolean success;
        private final String message;
        private final Integer transactionId;
        private final boolean quarantined;
        private final double anomalyScore;

        public TransactionResult(boolean success, String message, Integer transactionId) {
            this(success, message, transactionId, false, 0.0);
        }

        public TransactionResult(boolean success, String message, Integer transactionId,
                                  boolean quarantined, double anomalyScore) {
            this.success = success;
            this.message = message;
            this.transactionId = transactionId;
            this.quarantined = quarantined;
            this.anomalyScore = anomalyScore;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Integer getTransactionId() { return transactionId; }
        public boolean isQuarantined() { return quarantined; }
        public double getAnomalyScore() { return anomalyScore; }
    }
}
