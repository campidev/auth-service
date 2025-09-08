package com.tcc.auth_service.repositories;

import com.tcc.auth_service.models.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    // Custom queries can be added if needed
}
