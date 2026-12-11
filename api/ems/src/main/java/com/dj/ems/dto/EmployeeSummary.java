package com.dj.ems.dto;

import java.time.LocalDate;

import com.dj.ems.entity.EmployeeStatus;

public record EmployeeSummary(
        Long id, String employeeCode, String firstName, String lastName,
        Long departmentId, String departmentName, String designation, String workEmail,
        EmployeeStatus status, LocalDate dateOfJoining,
        String bankAccountNumber, String panNumber, String uanNumber
) {}
