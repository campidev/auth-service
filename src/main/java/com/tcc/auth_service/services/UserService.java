package com.tcc.auth_service.services;

import com.tcc.auth_service.models.Role;
import com.tcc.auth_service.models.User;
import com.tcc.auth_service.models.UserRole;
import com.tcc.auth_service.repositories.RoleRepository;
import com.tcc.auth_service.repositories.UserRepository;
import com.tcc.auth_service.repositories.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;


@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, UserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
    }

    public User createUser(String username, String email, String rawPassword) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        // TODO: encode password securely with bcrypt or similar
        user.setPassword(rawPassword);
        user.setCreatedAt(LocalDateTime.now());
        user.setStatus("ACTIVE");

        return userRepository.save(user);
    }

    public void assignRoleToUser(Long userId, String roleName) {
        Optional<User> userOpt = userRepository.findById(userId);
        Optional<Role> roleOpt = roleRepository.findByRoleName(roleName);
        if (userOpt.isPresent() && roleOpt.isPresent()) {
            UserRole userRole = new UserRole();
            userRole.setUsuario(userOpt.get());
            userRole.setRol(roleOpt.get());
            userRole.setAssignedAt(LocalDateTime.now());
            userRoleRepository.save(userRole);
        }
    }

    // Additional methods: findByUsername, deactivate user, etc.
}

