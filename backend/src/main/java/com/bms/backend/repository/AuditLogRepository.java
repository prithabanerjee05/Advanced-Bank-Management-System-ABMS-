package com.bms.backend.repository;

import com.bms.backend.entity.AuditLog;
import com.bms.backend.model.AuditSeverity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    List<AuditLog> findBySeverityOrderByCreatedAtDesc(AuditSeverity severity, Pageable pageable);
    List<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
