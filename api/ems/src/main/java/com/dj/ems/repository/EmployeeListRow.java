package com.dj.ems.repository;

import java.time.LocalDate;

import com.dj.ems.entity.EmployeeStatus;

public interface EmployeeListRow {
    Long getId();
    String getEmployeeCode();
    String getFirstName();
    String getLastName();
    Long getDepartmentId();
    String getDepartmentName();
    String getDesignation();
    String getWorkEmail();
    EmployeeStatus getStatus();
    LocalDate getDateOfJoining();
    String getBankAccountNumber();
    String getPanNumber();
    String getUanNumber();
}
