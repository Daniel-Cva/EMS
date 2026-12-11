package com.dj.ems.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "salary_history")
public class SalaryRevision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private long employeeId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "basic", nullable = false, precision = 12, scale = 2)
    private BigDecimal basic;

    @Column(name = "hra", nullable = false, precision = 12, scale = 2)
    private BigDecimal hra;

    @Column(name = "allowances", nullable = false, precision = 12, scale = 2)
    private BigDecimal allowances;

    @Column(name = "deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal deductions;

    @Column(name = "gross", nullable = false, precision = 12, scale = 2)
    private BigDecimal gross;

    @Column(name = "net", nullable = false, precision = 12, scale = 2)
    private BigDecimal net;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "reason", nullable = false, length = 30)
    private SalaryReason reason;

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Column(name = "changed_by", nullable = false, length = 50)
    private String changedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected SalaryRevision() {}

    public SalaryRevision(long employeeId, LocalDate effectiveFrom, BigDecimal basic, BigDecimal hra,
                          BigDecimal allowances, BigDecimal deductions, BigDecimal gross, BigDecimal net,
                          SalaryReason reason, String remarks, String changedBy, LocalDateTime createdAt) {
        this.employeeId = employeeId;
        this.effectiveFrom = effectiveFrom;
        this.basic = basic;
        this.hra = hra;
        this.allowances = allowances;
        this.deductions = deductions;
        this.gross = gross;
        this.net = net;
        this.currency = "INR";
        this.reason = reason;
        this.remarks = remarks;
        this.changedBy = changedBy;
        this.createdAt = createdAt;
    }

    public Long id() { return id; }
    public LocalDate effectiveFrom() { return effectiveFrom; }
    public BigDecimal basic() { return basic; }
    public BigDecimal hra() { return hra; }
    public BigDecimal allowances() { return allowances; }
    public BigDecimal deductions() { return deductions; }
    public BigDecimal gross() { return gross; }
    public BigDecimal net() { return net; }
    public String currency() { return currency; }
    public SalaryReason reason() { return reason; }
    public String remarks() { return remarks; }
    public String changedBy() { return changedBy; }
    public LocalDateTime createdAt() { return createdAt; }
}
