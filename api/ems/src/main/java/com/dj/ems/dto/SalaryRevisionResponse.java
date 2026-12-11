package com.dj.ems.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.dj.ems.entity.SalaryReason;

public record SalaryRevisionResponse(Long id, LocalDate effectiveFrom, BigDecimal basic, BigDecimal hra,
                                     BigDecimal allowances, BigDecimal deductions, BigDecimal gross,
                                     BigDecimal net, String currency, SalaryReason reason, String remarks,
                                     String changedBy, LocalDateTime createdAt) {}
