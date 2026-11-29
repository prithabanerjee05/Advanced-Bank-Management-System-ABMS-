package com.bms.backend.service;

import com.bms.backend.entity.AuditLog;
import com.bms.backend.entity.User;
import com.bms.backend.model.AuditSeverity;
import com.bms.backend.repository.AuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(User user, String action, String entityType, Integer entityId,
                    String details, String ipAddress, AuditSeverity severity) {
        AuditLog auditLog = new AuditLog(user, action, entityType, entityId, details, ipAddress, severity);
        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getRecentLogs(AuditSeverity severity, int limit) {
        PageRequest pageRequest = PageRequest.of(0, limit);
        if (severity != null) {
            return auditLogRepository.findBySeverityOrderByCreatedAtDesc(severity, pageRequest);
        }
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageRequest);
    }
}
