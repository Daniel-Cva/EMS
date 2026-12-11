package com.dj.ems.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "login_logs")
public class LoginLog {
    public enum FailureReason {
        BAD_PASSWORD, UNKNOWN_USER, ACCOUNT_LOCKED, ACCOUNT_DISABLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false)
    private boolean success;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "failure_reason", length = 30)
    private FailureReason failureReason;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "logged_at", nullable = false)
    private LocalDateTime loggedAt;

    protected LoginLog() {}

    public LoginLog(Long userId, String username, FailureReason failureReason,
             String ipAddress, String userAgent, LocalDateTime loggedAt) {
        this.userId = userId;
        this.username = username;
        this.success = failureReason == null;
        this.failureReason = failureReason;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.loggedAt = loggedAt;
    }
}
