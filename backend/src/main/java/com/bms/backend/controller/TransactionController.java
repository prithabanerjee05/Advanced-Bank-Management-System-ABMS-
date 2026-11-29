package com.bms.backend.controller;

import com.bms.backend.dto.TransactionRequest;
import com.bms.backend.dto.TransactionResponse;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.Transaction;
import com.bms.backend.entity.User;
import com.bms.backend.exception.BankingException;
import com.bms.backend.repository.AccountRepository;
import com.bms.backend.service.BankingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final BankingService bankingService;
    private final AccountRepository accountRepository;

    public TransactionController(BankingService bankingService, AccountRepository accountRepository) {
        this.bankingService = bankingService;
        this.accountRepository = accountRepository;
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @Valid @RequestBody TransactionRequest request,
            @AuthenticationPrincipal User user,
            HttpServletRequest httpRequest) {
        Integer accountId = resolveAccountId(request, user);
        String clientIp = extractClientIp(httpRequest);
        TransactionResponse response = bankingService.deposit(accountId, request.getAmount(), user, clientIp);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @Valid @RequestBody TransactionRequest request,
            @AuthenticationPrincipal User user,
            HttpServletRequest httpRequest) {
        Integer accountId = resolveAccountId(request, user);
        String clientIp = extractClientIp(httpRequest);
        TransactionResponse response = bankingService.withdraw(accountId, request.getAmount(), user, clientIp);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransactionRequest request,
            @AuthenticationPrincipal User user,
            HttpServletRequest httpRequest) {
        if (request.getFromAccountId() == null) {
            request.setFromAccountId(resolveAccountId(request, user));
        }
        String clientIp = extractClientIp(httpRequest);
        TransactionResponse response = bankingService.transfer(request, user, clientIp);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<Transaction>> getHistory(
            @RequestParam(required = false) Integer accountId,
            @RequestParam(defaultValue = "50") int limit,
            @AuthenticationPrincipal User user) {
        Integer targetId = (accountId != null) ? accountId : resolveAccountId(new TransactionRequest(), user);
        // Validates account ownership
        bankingService.getAccountById(targetId, user.getUserId());
        List<Transaction> history = bankingService.getTransactionHistory(targetId, limit);
        return ResponseEntity.ok(history);
    }

    private Integer resolveAccountId(TransactionRequest request, User user) {
        if (request.getFromAccountId() != null) {
            return request.getFromAccountId();
        }
        List<Account> accounts = accountRepository.findByUserUserId(user.getUserId());
        if (accounts.isEmpty()) {
            throw new BankingException("No bank account found for current user.");
        }
        return accounts.get(0).getAccountId();
    }

    private String extractClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        return (xf != null && !xf.isEmpty()) ? xf.split(",")[0].trim() : request.getRemoteAddr();
    }
}
