package com.dj.ems.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, length = 20)
    private String employeeCode;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private EmployeeStatus status;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "designation", nullable = false, length = 100)
    private String designation;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Column(name = "date_of_joining", nullable = false)
    private LocalDate dateOfJoining;

    @Column(name = "date_of_exit")
    private LocalDate dateOfExit;

    @Column(name = "work_location", length = 100)
    private String workLocation;

    @Column(name = "work_email", nullable = false, length = 120)
    private String workEmail;

    @Column(name = "reporting_manager_id")
    private Long reportingManagerId;

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "gender", length = 20)
    private String gender;

    @Column(name = "marital_status", length = 20)
    private String maritalStatus;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "personal_email", length = 120)
    private String personalEmail;

    @Column(name = "current_address", length = 500)
    private String currentAddress;

    @Column(name = "permanent_address", length = 500)
    private String permanentAddress;

    @Column(name = "emergency_contact_name", length = 100)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 20)
    private String emergencyContactPhone;

    @Column(name = "emergency_contact_relation", length = 50)
    private String emergencyContactRelation;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "bank_account_number", length = 64)
    private String bankAccountNumber;

    @Column(name = "bank_ifsc", length = 20)
    private String bankIfsc;

    @Column(name = "pan_number", length = 64)
    private String panNumber;

    @Column(name = "uan_number", length = 64)
    private String uanNumber;

    @Column(name = "deleted", nullable = false)
    private boolean deleted;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 50)
    private String deletedBy;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by", length = 50)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Employee() {}

    public Employee(String employeeCode, String createdBy, LocalDateTime now) {
        this.employeeCode = employeeCode;
        this.createdBy = createdBy;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long id() { return id; }
    public String employeeCode() { return employeeCode; }
    public EmployeeStatus status() { return status; }
    public Long departmentId() { return departmentId; }
    public String designation() { return designation; }
    public EmploymentType employmentType() { return employmentType; }
    public LocalDate dateOfJoining() { return dateOfJoining; }
    public LocalDate dateOfExit() { return dateOfExit; }
    public String workLocation() { return workLocation; }
    public String workEmail() { return workEmail; }
    public Long reportingManagerId() { return reportingManagerId; }
    public String firstName() { return firstName; }
    public String lastName() { return lastName; }
    public LocalDate dateOfBirth() { return dateOfBirth; }
    public String gender() { return gender; }
    public String maritalStatus() { return maritalStatus; }
    public String phone() { return phone; }
    public String personalEmail() { return personalEmail; }
    public String currentAddress() { return currentAddress; }
    public String permanentAddress() { return permanentAddress; }
    public String emergencyContactName() { return emergencyContactName; }
    public String emergencyContactPhone() { return emergencyContactPhone; }
    public String emergencyContactRelation() { return emergencyContactRelation; }
    public String bankName() { return bankName; }
    public String bankAccountNumber() { return bankAccountNumber; }
    public String bankIfsc() { return bankIfsc; }
    public String panNumber() { return panNumber; }
    public String uanNumber() { return uanNumber; }
    public String createdBy() { return createdBy; }
    public LocalDateTime createdAt() { return createdAt; }
    public String updatedBy() { return updatedBy; }
    public LocalDateTime updatedAt() { return updatedAt; }

    public void updateJob(List<String> changes,
            EmployeeStatus status,
            Long departmentId,
            String designation,
            EmploymentType employmentType,
            LocalDate dateOfJoining,
            LocalDate dateOfExit,
            String workLocation,
            String workEmail,
            Long reportingManagerId) {
        if (!Objects.equals(this.status, status)) {
            changes.add("status");
            this.status = status;
        }
        if (!Objects.equals(this.departmentId, departmentId)) {
            changes.add("departmentId");
            this.departmentId = departmentId;
        }
        if (!Objects.equals(this.designation, designation)) {
            changes.add("designation");
            this.designation = designation;
        }
        if (!Objects.equals(this.employmentType, employmentType)) {
            changes.add("employmentType");
            this.employmentType = employmentType;
        }
        if (!Objects.equals(this.dateOfJoining, dateOfJoining)) {
            changes.add("dateOfJoining");
            this.dateOfJoining = dateOfJoining;
        }
        if (!Objects.equals(this.dateOfExit, dateOfExit)) {
            changes.add("dateOfExit");
            this.dateOfExit = dateOfExit;
        }
        if (!Objects.equals(this.workLocation, workLocation)) {
            changes.add("workLocation");
            this.workLocation = workLocation;
        }
        if (!Objects.equals(this.workEmail, workEmail)) {
            changes.add("workEmail");
            this.workEmail = workEmail;
        }
        if (!Objects.equals(this.reportingManagerId, reportingManagerId)) {
            changes.add("reportingManagerId");
            this.reportingManagerId = reportingManagerId;
        }
    }

    public void updatePersonal(List<String> changes,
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
            String emergencyContactRelation) {
        if (!Objects.equals(this.firstName, firstName)) {
            changes.add("firstName");
            this.firstName = firstName;
        }
        if (!Objects.equals(this.lastName, lastName)) {
            changes.add("lastName");
            this.lastName = lastName;
        }
        if (!Objects.equals(this.dateOfBirth, dateOfBirth)) {
            changes.add("dateOfBirth");
            this.dateOfBirth = dateOfBirth;
        }
        if (!Objects.equals(this.gender, gender)) {
            changes.add("gender");
            this.gender = gender;
        }
        if (!Objects.equals(this.maritalStatus, maritalStatus)) {
            changes.add("maritalStatus");
            this.maritalStatus = maritalStatus;
        }
        if (!Objects.equals(this.phone, phone)) {
            changes.add("phone");
            this.phone = phone;
        }
        if (!Objects.equals(this.personalEmail, personalEmail)) {
            changes.add("personalEmail");
            this.personalEmail = personalEmail;
        }
        if (!Objects.equals(this.currentAddress, currentAddress)) {
            changes.add("currentAddress");
            this.currentAddress = currentAddress;
        }
        if (!Objects.equals(this.permanentAddress, permanentAddress)) {
            changes.add("permanentAddress");
            this.permanentAddress = permanentAddress;
        }
        if (!Objects.equals(this.emergencyContactName, emergencyContactName)) {
            changes.add("emergencyContactName");
            this.emergencyContactName = emergencyContactName;
        }
        if (!Objects.equals(this.emergencyContactPhone, emergencyContactPhone)) {
            changes.add("emergencyContactPhone");
            this.emergencyContactPhone = emergencyContactPhone;
        }
        if (!Objects.equals(this.emergencyContactRelation, emergencyContactRelation)) {
            changes.add("emergencyContactRelation");
            this.emergencyContactRelation = emergencyContactRelation;
        }
    }

    public void updatePayroll(List<String> changes,
            String bankName,
            String bankAccountNumber,
            String bankIfsc,
            String panNumber,
            String uanNumber) {
        if (!Objects.equals(this.bankName, bankName)) {
            changes.add("bankName");
            this.bankName = bankName;
        }
        if (!Objects.equals(this.bankAccountNumber, bankAccountNumber)) {
            changes.add("bankAccountNumber");
            this.bankAccountNumber = bankAccountNumber;
        }
        if (!Objects.equals(this.bankIfsc, bankIfsc)) {
            changes.add("bankIfsc");
            this.bankIfsc = bankIfsc;
        }
        if (!Objects.equals(this.panNumber, panNumber)) {
            changes.add("panNumber");
            this.panNumber = panNumber;
        }
        if (!Objects.equals(this.uanNumber, uanNumber)) {
            changes.add("uanNumber");
            this.uanNumber = uanNumber;
        }
    }

    public void markUpdated(String actor, LocalDateTime now) {
        updatedBy = actor;
        updatedAt = now;
    }

    public void softDelete(String actor, LocalDateTime now) {
        deleted = true;
        deletedBy = actor;
        deletedAt = now;
        markUpdated(actor, now);
    }
}
