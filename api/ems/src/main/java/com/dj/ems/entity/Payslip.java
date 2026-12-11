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
@Table(name = "payslips")
public class Payslip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private long employeeId;

    @Column(name = "pay_year", nullable = false)
    private short payYear;

    @Column(name = "pay_month", nullable = false)
    private byte payMonth;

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

    @Column(name = "net_pay", nullable = false, precision = 12, scale = 2)
    private BigDecimal netPay;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private PayslipStatus status;

    @Column(name = "paid_on")
    private LocalDate paidOn;

    @Column(name = "generated_by", nullable = false, length = 50)
    private String generatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Payslip() {}

    public Payslip(long employeeId, short payYear, byte payMonth, SalaryRevision salary,
                   String generatedBy, LocalDateTime createdAt) {
        this.employeeId = employeeId;
        this.payYear = payYear;
        this.payMonth = payMonth;
        this.basic = salary.basic();
        this.hra = salary.hra();
        this.allowances = salary.allowances();
        this.deductions = salary.deductions();
        this.gross = salary.gross();
        this.netPay = salary.net();
        this.status = PayslipStatus.PENDING;
        this.generatedBy = generatedBy;
        this.createdAt = createdAt;
    }

    public void changeStatus(PayslipStatus newStatus, LocalDate newPaidOn) {
        status = newStatus;
        paidOn = newPaidOn;
    }

    public Long id() { return id; }
    public short payYear() { return payYear; }
    public byte payMonth() { return payMonth; }
    public BigDecimal basic() { return basic; }
    public BigDecimal hra() { return hra; }
    public BigDecimal allowances() { return allowances; }
    public BigDecimal deductions() { return deductions; }
    public BigDecimal gross() { return gross; }
    public BigDecimal netPay() { return netPay; }
    public PayslipStatus status() { return status; }
    public LocalDate paidOn() { return paidOn; }
    public String generatedBy() { return generatedBy; }
    public LocalDateTime createdAt() { return createdAt; }
}
