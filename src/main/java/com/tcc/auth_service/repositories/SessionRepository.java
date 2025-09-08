package com.tcc.auth_service.repositories;

import com.tcc.auth_service.models.Session;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionRepository extends JpaRepository<Session, String> {
    // Find sessions by user, status, etc.
}
