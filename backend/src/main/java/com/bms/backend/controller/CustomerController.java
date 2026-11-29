package com.bms.backend.controller;

import com.bms.backend.dto.AccountSummaryDto;
import com.bms.backend.dto.CurrencyUtils;
import com.bms.backend.dto.UserProfileDto;
import com.bms.backend.entity.Transaction;
import com.bms.backend.entity.User;
import com.bms.backend.exception.ResourceNotFoundException;
import com.bms.backend.service.BankingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final BankingService bankingService;

    public CustomerController(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    @GetMapping("/account")
    public ResponseEntity<AccountSummaryDto> getPrimaryAccount(@AuthenticationPrincipal User user) {
        List<AccountSummaryDto> accounts = bankingService.getAccountsByUser(user.getUserId());
        if (accounts.isEmpty()) {
            throw new ResourceNotFoundException("No bank account found for customer " + user.getUsername());
        }
        return ResponseEntity.ok(accounts.get(0));
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<AccountSummaryDto>> getAllAccounts(@AuthenticationPrincipal User user) {
        List<AccountSummaryDto> accounts = bankingService.getAccountsByUser(user.getUserId());
        return ResponseEntity.ok(accounts);
    }

    @GetMapping("/balance")
    public ResponseEntity<Map<String, Object>> getBalance(@AuthenticationPrincipal User user) {
        List<AccountSummaryDto> accounts = bankingService.getAccountsByUser(user.getUserId());
        if (accounts.isEmpty()) {
            throw new ResourceNotFoundException("No bank account found for customer " + user.getUsername());
        }
        AccountSummaryDto primary = accounts.get(0);
        return ResponseEntity.ok(Map.of(
                "accountId", primary.getAccountId(),
                "accountNumber", primary.getAccountNumber(),
                "balance", primary.getBalance(),
                "formattedBalance", primary.getFormattedBalance(),
                "currency", primary.getCurrency(),
                "status", primary.getStatus()
        ));
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<Transaction>> getRecentTransactions(
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal User user) {
        List<AccountSummaryDto> accounts = bankingService.getAccountsByUser(user.getUserId());
        if (accounts.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        List<Transaction> transactions = bankingService.getTransactionHistory(accounts.get(0).getAccountId(), limit);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/profile")
    public ResponseEntity<UserProfileDto> getProfile(@AuthenticationPrincipal User user) {
        UserProfileDto profile = new UserProfileDto(
                user.getUserId(),
                user.getUsername(),
                user.getRole().name(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getGovernmentId(),
                user.getAddress(),
                user.getStatus().name(),
                user.getCreatedAt()
        );
        return ResponseEntity.ok(profile);
    }
}
