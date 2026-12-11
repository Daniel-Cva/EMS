package com.dj.ems.dto;

import java.time.LocalDate;

import com.dj.ems.entity.PayslipStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

public record PayslipStatusRequest(@NotNull PayslipStatus status, @PastOrPresent LocalDate paidOn) {}
