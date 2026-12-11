package com.dj.ems.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GeneratePayslipRequest(@NotNull @Min(1000) @Max(9999) Integer year,
                                    @NotNull @Min(1) @Max(12) Integer month) {}
