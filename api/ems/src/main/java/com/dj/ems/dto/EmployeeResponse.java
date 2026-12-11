package com.dj.ems.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.dj.ems.entity.EmployeeStatus;
import com.dj.ems.entity.EmploymentType;

public record EmployeeResponse(
        Long id,
        String employeeCode,
        EmployeeStatus status,
        Long departmentId,
        String designation,
        EmploymentType employmentType,
        LocalDate dateOfJoining,
        LocalDate dateOfExit,
        String workLocation,
        String workEmail,
        Long reportingManagerId,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String gender,
        String maritalStatus,
        String phone,
        String personalEmail,
        String currentAddress,
        String permanentAddress,
        String emergencyContactName,
        String emergencyContactPhone,
        String emergencyContactRelation,
        String bankName,
        String bankAccountNumber,
        String bankIfsc,
        String panNumber,
        String uanNumber,
        String createdBy,
        LocalDateTime createdAt,
        String updatedBy,
        LocalDateTime updatedAt
) {}
