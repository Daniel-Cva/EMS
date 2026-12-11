package com.dj.ems.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.dj.ems.entity.SalaryReason;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record SalaryRevisionRequest(
        @NotNull LocalDate effectiveFrom,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal basic,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal hra,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal allowances,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal deductions,
        @NotNull SalaryReason reason,
        @Size(max = 255) String remarks
) {}
