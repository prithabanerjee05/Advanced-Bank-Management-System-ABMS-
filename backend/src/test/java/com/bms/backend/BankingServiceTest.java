package com.bms.backend;

import com.bms.backend.dto.AccountSummaryDto;
import com.bms.backend.dto.TransactionRequest;
import com.bms.backend.dto.TransactionResponse;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.Transaction;
import com.bms.backend.entity.User;
import com.bms.backend.exception.BankingException;
import com.bms.backend.model.AccountStatus;
import com.bms.backend.model.UserRole;
import com.bms.backend.model.UserStatus;
import com.bms.backend.repository.AccountRepository;
import com.bms.backend.repository.QuarantineEntryRepository;
import com.bms.backend.repository.TransactionRepository;
import com.bms.backend.service.AuditService;
import com.bms.backend.service.BankingService;
import com.bms.backend.service.FraudInterceptorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankingServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private QuarantineEntryRepository quarantineEntryRepository;

    @Mock
    private FraudInterceptorService fraudInterceptorService;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private BankingService bankingService;

    private User customer;
    private Account accountA;
    private Account accountB;

    @BeforeEach
    void setUp() {
        customer = new User("alice", "hash", "salt", UserRole.CUSTOMER, "Alice Smith", "alice@example.com");
        customer.setUserId(1);
        customer.setStatus(UserStatus.ACTIVE);

        accountA = new Account(customer, "ACC-100001", new BigDecimal("50000.00"), "INR", AccountStatus.ACTIVE);
        accountA.setAccountId(101);

        User customerB = new User("bob", "hash", "salt", UserRole.CUSTOMER, "Bob Jones", "bob@example.com");
        customerB.setUserId(2);
        accountB = new Account(customerB, "ACC-100002", new BigDecimal("10000.00"), "INR", AccountStatus.ACTIVE);
        accountB.setAccountId(102);
    }

    @Test
    void testDepositSuccess() {
        when(accountRepository.findByIdForUpdate(101)).thenReturn(Optional.of(accountA));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            t.setTransactionId(1);
            return t;
        });

        TransactionResponse response = bankingService.deposit(101, new BigDecimal("5000.00"), customer, "127.0.0.1");

        assertTrue(response.isSuccess());
        assertEquals(new BigDecimal("55000.00"), accountA.getBalance());
        verify(accountRepository).save(accountA);
        verify(auditService).log(eq(customer), eq("DEPOSIT"), eq("TRANSACTION"), eq(1), any(), eq("127.0.0.1"), any());
    }

    @Test
    void testWithdrawInsufficientBalance() {
        when(accountRepository.findByIdForUpdate(101)).thenReturn(Optional.of(accountA));

        BankingException ex = assertThrows(BankingException.class, () ->
                bankingService.withdraw(101, new BigDecimal("60000.00"), customer, "127.0.0.1"));

        assertTrue(ex.getMessage().contains("Insufficient funds"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void testWithdrawNegativeAmount() {
        BankingException ex = assertThrows(BankingException.class, () ->
                bankingService.withdraw(101, new BigDecimal("-500.00"), customer, "127.0.0.1"));

        assertTrue(ex.getMessage().contains("must be positive"));
    }

    @Test
    void testTransferNormalSuccess() {
        TransactionRequest req = new TransactionRequest();
        req.setFromAccountId(101);
        req.setToAccountId(102);
        req.setAmount(new BigDecimal("5000.00"));

        when(accountRepository.findById(101)).thenReturn(Optional.of(accountA));
        when(accountRepository.findById(102)).thenReturn(Optional.of(accountB));
        when(accountRepository.findByIdForUpdate(101)).thenReturn(Optional.of(accountA));
        when(accountRepository.findByIdForUpdate(102)).thenReturn(Optional.of(accountB));

        when(fraudInterceptorService.evaluate(any(), any(), any()))
                .thenReturn(new FraudInterceptorService.InterceptResult(false, 0.12, true, Map.of(), "Normal"));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            t.setTransactionId(99);
            return t;
        });

        TransactionResponse res = bankingService.transfer(req, customer, "127.0.0.1");

        assertTrue(res.isSuccess());
        assertFalse(res.isQuarantined());
        assertEquals(new BigDecimal("45000.00"), accountA.getBalance());
        assertEquals(new BigDecimal("15000.00"), accountB.getBalance());
    }

    @Test
    void testTransferQuarantinedWhenAnomalous() {
        TransactionRequest req = new TransactionRequest();
        req.setFromAccountId(101);
        req.setToAccountId(102);
        req.setAmount(new BigDecimal("45000.00"));

        when(accountRepository.findById(101)).thenReturn(Optional.of(accountA));
        when(accountRepository.findById(102)).thenReturn(Optional.of(accountB));
        when(accountRepository.findByIdForUpdate(101)).thenReturn(Optional.of(accountA));
        when(accountRepository.findByIdForUpdate(102)).thenReturn(Optional.of(accountB));

        // ML returns anomaly score 0.88 >= 0.70 threshold
        when(fraudInterceptorService.evaluate(any(), any(), any()))
                .thenReturn(new FraudInterceptorService.InterceptResult(true, 0.88, true, Map.of("amount_zscore", 3.2), "Flagged anomaly"));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            t.setTransactionId(105);
            return t;
        });

        TransactionResponse res = bankingService.transfer(req, customer, "127.0.0.1");

        assertFalse(res.isSuccess());
        assertTrue(res.isQuarantined());
        assertEquals(0.88, res.getAnomalyScore());
        // Balances MUST NOT be mutated
        assertEquals(new BigDecimal("50000.00"), accountA.getBalance());
        assertEquals(new BigDecimal("10000.00"), accountB.getBalance());
        verify(fraudInterceptorService).recordQuarantine(any(), eq(accountA), eq(accountB), any(), eq(0.88), any(), eq("127.0.0.1"));
    }
}
