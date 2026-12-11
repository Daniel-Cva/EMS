package com.dj.ems.dto;

import java.util.List;

public record SalaryHistoryResponse(SalaryRevisionResponse current, List<SalaryRevisionResponse> history) {}
