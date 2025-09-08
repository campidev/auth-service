package com.tcc.auth_service.models;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "SESSIONS")
public class Session {

    @Id
    @Column(name = "SESSION_ID", length = 100)
    private String sessionId;

    @ManyToOne
    @JoinColumn(name = "ID_USER", nullable = false)
    private User user;

    @Column(name = "LOGIN_TIMESTAMP")
    private LocalDateTime loginTimestamp;

    @Column(name = "LOGOUT_TIMESTAMP")
    private LocalDateTime logoutTimestamp;

    @Column(name = "IP_ADDRESS", length = 45)
    private String ipAddress;

    @Column(name = "USER_AGENT", length = 255)
    private String userAgent;

    @Column(name = "SESSION_STATUS", length = 20)
    private String sessionStatus;

    // Getters and setters
}
