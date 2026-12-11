package com.dj.ems.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.dj.ems.entity.PayslipStatus;

public record PayslipResponse(Long id, int payYear, int payMonth, BigDecimal basic, BigDecimal hra,
                              BigDecimal allowances, BigDecimal deductions, BigDecimal gross, BigDecimal netPay,
                              PayslipStatus status, LocalDate paidOn, String generatedBy, LocalDateTime createdAt) {}
