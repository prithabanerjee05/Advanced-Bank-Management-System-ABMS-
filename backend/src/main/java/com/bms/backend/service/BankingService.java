package com.bms.backend.service;

import com.bms.backend.dto.AccountSummaryDto;
import com.bms.backend.dto.TransactionRequest;
import com.bms.backend.dto.TransactionResponse;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.QuarantineEntry;
import com.bms.backend.entity.Transaction;
import com.bms.backend.entity.User;
import com.bms.backend.exception.BankingException;
import com.bms.backend.exception.ResourceNotFoundException;
import com.bms.backend.model.*;
import com.bms.backend.repository.AccountRepository;
import com.bms.backend.repository.QuarantineEntryRepository;
import com.bms.backend.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BankingService {

    private static final Logger log = LoggerFactory.getLogger(BankingService.class);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final QuarantineEntryRepository quarantineEntryRepository;
    private final FraudInterceptorService fraudInterceptorService;
    private final AuditService auditService;

    public BankingService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            QuarantineEntryRepository quarantineEntryRepository,
            FraudInterceptorService fraudInterceptorService,
            AuditService auditService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.quarantineEntryRepository = quarantineEntryRepository;
        this.fraudInterceptorService = fraudInterceptorService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<AccountSummaryDto> getAccountsByUser(Integer userId) {
        return accountRepository.findByUserUserId(userId).stream()
                .map(a -> new AccountSummaryDto(
                        a.getAccountId(),
                        a.getAccountNumber(),
                        a.getBalance(),
                        a.getCurrency(),
                        a.getStatus().name(),
                        a.getUser().getFullName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountSummaryDto getAccountById(Integer accountId, Integer userId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with ID: " + accountId));

        if (!account.getUser().getUserId().equals(userId)) {
            throw new BankingException("Access denied: You do not own this account.");
        }

        return new AccountSummaryDto(
                account.getAccountId(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus().name(),
                account.getUser().getFullName()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse deposit(Integer accountId, BigDecimal amount, User actor, String clientIp) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("Deposit amount must be positive.");
        }

        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with ID: " + accountId));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BankingException("Account is not active (Status: " + account.getStatus() + ")");
        }

        BigDecimal newBalance = account.getBalance().add(amount);
        account.setBalance(newBalance);
        accountRepository.save(account);

        Transaction txn = new Transaction(
                TransactionType.DEPOSIT, amount, null, account, TransactionStatus.SUCCESS,
                0.0, "Deposit of " + amount + " " + account.getCurrency());
        Transaction savedTxn = transactionRepository.save(txn);

        auditService.log(actor, "DEPOSIT", "TRANSACTION", savedTxn.getTransactionId(),
                "{\"amount\": " + amount + ", \"new_balance\": " + newBalance + "}", clientIp, AuditSeverity.INFO);

        return new TransactionResponse(true, "Deposit successful.", savedTxn.getTransactionId(),
                false, 0.0, newBalance);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse withdraw(Integer accountId, BigDecimal amount, User actor, String clientIp) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("Withdrawal amount must be positive.");
        }

        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with ID: " + accountId));

        if (!account.getUser().getUserId().equals(actor.getUserId()) && actor.getRole() != UserRole.ADMIN) {
            throw new BankingException("Unauthorized: Cannot withdraw from an account you do not own.");
        }

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BankingException("Account is not active (Status: " + account.getStatus() + ")");
        }

        if (account.getBalance().compareTo(amount) < 0) {
            throw new BankingException("Insufficient funds. Available: " + account.getBalance() + ", Requested: " + amount);
        }

        BigDecimal newBalance = account.getBalance().subtract(amount);
        account.setBalance(newBalance);
        accountRepository.save(account);

        Transaction txn = new Transaction(
                TransactionType.WITHDRAWAL, amount, account, null, TransactionStatus.SUCCESS,
                0.0, "Withdrawal of " + amount + " " + account.getCurrency());
        Transaction savedTxn = transactionRepository.save(txn);

        auditService.log(actor, "WITHDRAWAL", "TRANSACTION", savedTxn.getTransactionId(),
                "{\"amount\": " + amount + ", \"new_balance\": " + newBalance + "}", clientIp, AuditSeverity.INFO);

        return new TransactionResponse(true, "Withdrawal successful.", savedTxn.getTransactionId(),
                false, 0.0, newBalance);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse transfer(TransactionRequest request, User actor, String clientIp) {
        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("Transfer amount must be positive.");
        }

        Integer fromAccountId = request.getFromAccountId();
        Account fromAccount = accountRepository.findById(fromAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Sender account not found."));

        if (!fromAccount.getUser().getUserId().equals(actor.getUserId()) && actor.getRole() != UserRole.ADMIN) {
            throw new BankingException("Unauthorized: Cannot transfer from an account you do not own.");
        }

        Account toAccount;
        if (request.getToAccountId() != null) {
            toAccount = accountRepository.findById(request.getToAccountId())
                    .orElseThrow(() -> new ResourceNotFoundException("Destination account not found."));
        } else if (request.getTargetAccountNumber() != null) {
            toAccount = accountRepository.findByAccountNumber(request.getTargetAccountNumber())
                    .orElseThrow(() -> new ResourceNotFoundException("Destination account not found: " + request.getTargetAccountNumber()));
        } else {
            throw new BankingException("Destination account ID or account number is required.");
        }

        if (fromAccount.getAccountId().equals(toAccount.getAccountId())) {
            throw new BankingException("Cannot transfer funds to the same account.");
        }

        // Deadlock Prevention: Ordered row-level locking
        int firstLockId = Math.min(fromAccount.getAccountId(), toAccount.getAccountId());
        int secondLockId = Math.max(fromAccount.getAccountId(), toAccount.getAccountId());

        Account lockedFirst = accountRepository.findByIdForUpdate(firstLockId).orElseThrow();
        Account lockedSecond = accountRepository.findByIdForUpdate(secondLockId).orElseThrow();

        Account lockedFrom = (fromAccount.getAccountId().equals(firstLockId)) ? lockedFirst : lockedSecond;
        Account lockedTo = (toAccount.getAccountId().equals(firstLockId)) ? lockedFirst : lockedSecond;

        if (lockedFrom.getStatus() != AccountStatus.ACTIVE) {
            throw new BankingException("Sender account is " + lockedFrom.getStatus());
        }
        if (lockedTo.getStatus() != AccountStatus.ACTIVE) {
            throw new BankingException("Receiver account is " + lockedTo.getStatus());
        }
        if (lockedFrom.getBalance().compareTo(amount) < 0) {
            throw new BankingException("Insufficient funds. Available balance: " + lockedFrom.getBalance());
        }

        // Fraud Interception Point
        FraudInterceptorService.InterceptResult interceptResult =
                fraudInterceptorService.evaluate(lockedFrom, amount, clientIp);

        if (interceptResult.isFlagged()) {
            // Anomaly detected: Do NOT mutate balances. Record quarantined transaction.
            Transaction quarantinedTxn = new Transaction(
                    TransactionType.TRANSFER, amount, lockedFrom, lockedTo,
                    TransactionStatus.QUARANTINED, interceptResult.getAnomalyScore(),
                    "Quarantined by ML Interceptor: " + interceptResult.getMessage());
            Transaction savedQuarantineTxn = transactionRepository.save(quarantinedTxn);

            fraudInterceptorService.recordQuarantine(
                    savedQuarantineTxn, lockedFrom, lockedTo, amount,
                    interceptResult.getAnomalyScore(), interceptResult.getFeatures(), clientIp);

            return new TransactionResponse(
                    false,
                    "Transfer paused and quarantined for security verification.",
                    savedQuarantineTxn.getTransactionId(),
                    true,
                    interceptResult.getAnomalyScore(),
                    lockedFrom.getBalance()
            );
        }

        // Normal transaction: Mutate balances and commit
        BigDecimal senderNewBalance = lockedFrom.getBalance().subtract(amount);
        BigDecimal receiverNewBalance = lockedTo.getBalance().add(amount);

        lockedFrom.setBalance(senderNewBalance);
        lockedTo.setBalance(receiverNewBalance);

        accountRepository.save(lockedFrom);
        accountRepository.save(lockedTo);

        Transaction successTxn = new Transaction(
                TransactionType.TRANSFER, amount, lockedFrom, lockedTo,
                TransactionStatus.SUCCESS, interceptResult.getAnomalyScore(),
                request.getDescription() != null ? request.getDescription() : "Transfer to " + lockedTo.getAccountNumber());
        Transaction savedTxn = transactionRepository.save(successTxn);

        auditService.log(actor, "TRANSFER_SUCCESS", "TRANSACTION", savedTxn.getTransactionId(),
                "{\"amount\": " + amount + ", \"from\": \"" + lockedFrom.getAccountNumber() +
                "\", \"to\": \"" + lockedTo.getAccountNumber() + "\"}", clientIp, AuditSeverity.INFO);

        return new TransactionResponse(true, "Transfer completed successfully.", savedTxn.getTransactionId(),
                false, interceptResult.getAnomalyScore(), senderNewBalance);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionHistory(Integer accountId, int limit) {
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId, PageRequest.of(0, limit));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse approveQuarantine(Integer quarantineId, User adminUser, String notes) {
        QuarantineEntry entry = quarantineEntryRepository.findById(quarantineId)
                .orElseThrow(() -> new ResourceNotFoundException("Quarantine entry not found with ID: " + quarantineId));

        if (entry.getResolution() != QuarantineResolution.PENDING) {
            throw new BankingException("Entry has already been resolved: " + entry.getResolution());
        }

        Account fromAccount = accountRepository.findByIdForUpdate(entry.getFromAccount().getAccountId()).orElseThrow();
        Account toAccount = accountRepository.findByIdForUpdate(entry.getToAccount().getAccountId()).orElseThrow();

        if (fromAccount.getBalance().compareTo(entry.getAmount()) < 0) {
            throw new BankingException("Cannot approve: Sender account now has insufficient funds.");
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(entry.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(entry.getAmount()));
        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        Transaction txn = entry.getTransaction();
        txn.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(txn);

        entry.setResolution(QuarantineResolution.APPROVED);
        entry.setResolvedBy(adminUser);
        entry.setResolvedAt(LocalDateTime.now());
        entry.setNotes(notes);
        quarantineEntryRepository.save(entry);

        auditService.log(adminUser, "QUARANTINE_APPROVED", "TRANSACTION", txn.getTransactionId(),
                "{\"notes\": \"" + notes + "\"}", "internal", AuditSeverity.INFO);

        return new TransactionResponse(true, "Quarantined transfer approved and executed.", txn.getTransactionId());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse rejectQuarantine(Integer quarantineId, User adminUser, String notes) {
        QuarantineEntry entry = quarantineEntryRepository.findById(quarantineId)
                .orElseThrow(() -> new ResourceNotFoundException("Quarantine entry not found with ID: " + quarantineId));

        if (entry.getResolution() != QuarantineResolution.PENDING) {
            throw new BankingException("Entry has already been resolved: " + entry.getResolution());
        }

        Transaction txn = entry.getTransaction();
        txn.setStatus(TransactionStatus.FAILED);
        transactionRepository.save(txn);

        entry.setResolution(QuarantineResolution.REJECTED);
        entry.setResolvedBy(adminUser);
        entry.setResolvedAt(LocalDateTime.now());
        entry.setNotes(notes);
        quarantineEntryRepository.save(entry);

        auditService.log(adminUser, "QUARANTINE_REJECTED", "TRANSACTION", txn.getTransactionId(),
                "{\"notes\": \"" + notes + "\"}", "internal", AuditSeverity.WARNING);

        return new TransactionResponse(true, "Quarantined transfer rejected and cancelled.", txn.getTransactionId());
    }
}
