package com.bms.backend.controller;

import com.bms.backend.dto.AdminDashboardDto;
import com.bms.backend.dto.TransactionResponse;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.AuditLog;
import com.bms.backend.entity.QuarantineEntry;
import com.bms.backend.entity.Transaction;
import com.bms.backend.entity.User;
import com.bms.backend.exception.ResourceNotFoundException;
import com.bms.backend.model.*;
import com.bms.backend.repository.*;
import com.bms.backend.service.AuditService;
import com.bms.backend.service.BankingService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final BankingService bankingService;
    private final QuarantineEntryRepository quarantineEntryRepository;
    private final AuditService auditService;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;

    public AdminController(
            BankingService bankingService,
            QuarantineEntryRepository quarantineEntryRepository,
            AuditService auditService,
            UserRepository userRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            AuditLogRepository auditLogRepository) {
        this.bankingService = bankingService;
        this.quarantineEntryRepository = quarantineEntryRepository;
        this.auditService = auditService;
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardDto> getDashboardSummary() {
        AdminDashboardDto dto = new AdminDashboardDto();

        List<User> allUsers = userRepository.findAll();
        dto.setTotalUsers(allUsers.size());
        dto.setActiveUsers(allUsers.stream().filter(u -> u.getStatus() == UserStatus.ACTIVE).count());
        dto.setSuspendedUsers(allUsers.stream().filter(u -> u.getStatus() == UserStatus.SUSPENDED).count());

        List<Account> allAccounts = accountRepository.findAll();
        dto.setTotalAccounts(allAccounts.size());
        BigDecimal totalDeposits = allAccounts.stream()
                .map(Account::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dto.setTotalDepositedFunds(totalDeposits);

        List<Transaction> allTxns = transactionRepository.findAll();
        dto.setTotalTransactions(allTxns.size());

        Map<String, Long> txnCounts = new HashMap<>();
        for (TransactionType type : TransactionType.values()) {
            txnCounts.put(type.name(), allTxns.stream().filter(t -> t.getType() == type).count());
        }
        dto.setTransactionsByType(txnCounts);

        dto.setPendingQuarantineCount(
                quarantineEntryRepository.findByResolutionOrderByCreatedAtDesc(QuarantineResolution.PENDING).size());

        dto.setCriticalAuditCount(
                auditLogRepository.findBySeverityOrderByCreatedAtDesc(AuditSeverity.CRITICAL, PageRequest.of(0, 1000)).size());

        return ResponseEntity.ok(dto);
    }

    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<Transaction>> getAllTransactions(
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(transactionRepository.findAll(PageRequest.of(0, limit)).getContent());
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLog>> getAuditLogs(
            @RequestParam(required = false) AuditSeverity severity,
            @RequestParam(defaultValue = "100") int limit) {
        List<AuditLog> logs = auditService.getRecentLogs(severity, limit);
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/quarantine")
    public ResponseEntity<List<QuarantineEntry>> getPendingQuarantine() {
        List<QuarantineEntry> pending = quarantineEntryRepository.findByResolutionOrderByCreatedAtDesc(QuarantineResolution.PENDING);
        return ResponseEntity.ok(pending);
    }

    @GetMapping("/quarantine/{quarantineId}")
    public ResponseEntity<QuarantineEntry> getQuarantineDetails(@PathVariable Integer quarantineId) {
        QuarantineEntry entry = quarantineEntryRepository.findById(quarantineId)
                .orElseThrow(() -> new ResourceNotFoundException("Quarantine entry not found with ID: " + quarantineId));
        return ResponseEntity.ok(entry);
    }

    @PostMapping("/quarantine/{quarantineId}/approve")
    public ResponseEntity<TransactionResponse> approveQuarantine(
            @PathVariable Integer quarantineId,
            @RequestBody(required = false) Map<String, String> payload,
            @AuthenticationPrincipal User adminUser) {
        String notes = (payload != null) ? payload.getOrDefault("notes", "Approved by administrator") : "Approved by administrator";
        TransactionResponse response = bankingService.approveQuarantine(quarantineId, adminUser, notes);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/quarantine/{quarantineId}/reject")
    public ResponseEntity<TransactionResponse> rejectQuarantine(
            @PathVariable Integer quarantineId,
            @RequestBody(required = false) Map<String, String> payload,
            @AuthenticationPrincipal User adminUser) {
        String notes = (payload != null) ? payload.getOrDefault("notes", "Rejected by administrator") : "Rejected by administrator";
        TransactionResponse response = bankingService.rejectQuarantine(quarantineId, adminUser, notes);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<User> updateUserStatus(
            @PathVariable Integer userId,
            @RequestParam UserStatus status,
            @AuthenticationPrincipal User adminUser) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        target.setStatus(status);
        User saved = userRepository.save(target);
        auditService.log(adminUser, "USER_STATUS_UPDATE", "USER", userId,
                "{\"new_status\": \"" + status + "\"}", "internal", AuditSeverity.WARNING);
        return ResponseEntity.ok(saved);
    }
}
