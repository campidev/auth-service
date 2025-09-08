package com.tcc.auth_service.models;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "AUDIT_LOGS")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_LOG")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "ID_USER")
    private User user;

    @Column(name = "EVENT_TYPE", nullable = false, length = 50)
    private String eventType;

    @Column(name = "EVENT_DESC", length = 500)
    private String eventDesc;

    @Column(name = "EVENT_TIMESTAMP")
    private LocalDateTime eventTimestamp;

    @Column(name = "IP_ADDRESS", length = 45)
    private String ipAddress;

    @Column(name = "STATUS", length = 20)
    private String status;

    // Getters and setters
}
