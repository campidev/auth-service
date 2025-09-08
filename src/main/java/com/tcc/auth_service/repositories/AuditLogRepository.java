package com.tcc.auth_service.repositories;

import com.tcc.auth_service.models.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    // Custom methods for filtering logs can be added
}
