package com.dj.ems.dto;

import java.time.LocalDate;

import com.dj.ems.entity.EmployeeStatus;
import com.dj.ems.entity.EmploymentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EmployeeRequest(
        EmployeeStatus status,
        @Positive Long departmentId,
        @NotBlank @Size(max = 100) String designation,
        EmploymentType employmentType,
        @NotNull LocalDate dateOfJoining,
        LocalDate dateOfExit,
        @Size(max = 100) String workLocation,
        @NotBlank @Email @Size(max = 120) String workEmail,
        @Positive Long reportingManagerId,
        @NotBlank @Size(max = 60) String firstName,
        @NotBlank @Size(max = 60) String lastName,
        @NotNull @Past LocalDate dateOfBirth,
        @Size(max = 20) String gender,
        @Size(max = 20) String maritalStatus,
        @NotBlank @Pattern(regexp = "\\+?[0-9][0-9 ()-]{6,18}") String phone,
        @Email @Size(max = 120) String personalEmail,
        @Size(max = 500) String currentAddress,
        @Size(max = 500) String permanentAddress,
        @Size(max = 100) String emergencyContactName,
        @Pattern(regexp = "\\+?[0-9][0-9 ()-]{6,18}") String emergencyContactPhone,
        @Size(max = 50) String emergencyContactRelation,
        @Size(max = 100) String bankName,
        @Pattern(regexp = "[0-9]{4,64}") String bankAccountNumber,
        @Pattern(regexp = "[A-Z]{4}0[A-Z0-9]{6}") String bankIfsc,
        @Pattern(regexp = "[A-Z]{5}[0-9]{4}[A-Z]") String panNumber,
        @Pattern(regexp = "[0-9]{12}") String uanNumber,
        @Valid SalaryRevisionRequest initialSalary
) {}
