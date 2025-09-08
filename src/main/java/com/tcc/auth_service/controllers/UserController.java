package com.tcc.auth_service.controllers;

import com.tcc.auth_service.dto.CreateUserRequestDTO;
import com.tcc.auth_service.models.User;
import com.tcc.auth_service.services.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/create")
    public ResponseEntity<String> createUser(@RequestBody CreateUserRequestDTO request) {
        if (request.username == null || request.email == null || request.password == null) {
            return ResponseEntity.badRequest().body("Username, email, and password are required.");
        }
        User createdUser = userService.createUser(request.username, request.email, passwordEncoder.encode(request.password));
        return new ResponseEntity<>("User created with ID: " + createdUser.getId(), HttpStatus.CREATED);
    }
}

