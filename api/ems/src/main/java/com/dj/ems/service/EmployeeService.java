package com.dj.ems.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.dj.ems.dto.EmployeeReference;
import com.dj.ems.dto.EmployeeRequest;
import com.dj.ems.dto.EmployeeResponse;
import com.dj.ems.dto.EmployeeSummary;
import com.dj.ems.dto.PageResponse;
import com.dj.ems.entity.Employee;
import com.dj.ems.entity.EmployeeStatus;
import com.dj.ems.entity.EmploymentType;
import com.dj.ems.repository.CodeSequenceRepository;
import com.dj.ems.repository.DepartmentRepository;
import com.dj.ems.repository.EmployeeListRow;
import com.dj.ems.repository.EmployeeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmployeeService {
    private static final String ENTITY_TYPE = "EMPLOYEE";
    private static final Set<String> SORT_FIELDS = Set.of("employeeCode", "firstName", "lastName",
            "designation", "status", "dateOfJoining", "departmentId", "workEmail");

    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final CodeSequenceRepository sequences;
    private final AuditService audit;
    private final PayrollService payroll;
    private final Clock clock;

    public EmployeeService(EmployeeRepository employees, DepartmentRepository departments,
                           CodeSequenceRepository sequences, AuditService audit, PayrollService payroll, Clock clock) {
        this.employees = employees;
        this.departments = departments;
        this.sequences = sequences;
        this.audit = audit;
        this.payroll = payroll;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeSummary> list(int page, int size, String search, EmployeeStatus status,
                                              Long departmentId, String sort) {
        if (search != null && search.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search may contain at most 120 characters");
        }
        if (departmentId != null && departmentId < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Department ID must be positive");
        }
        String term = search == null || search.isBlank() ? null
                : "%" + search.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        var request = Pages.create(page, size, employeeSort(sort));
        return PageResponse.from(employees.search(status, departmentId, term, request).map(this::summarize));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(long id) {
        Employee e = employees.findByIdAndDeletedFalse(id).orElseThrow(this::notFound);
        return new EmployeeResponse(
                e.id(), e.employeeCode(), e.status(), e.departmentId(),
                e.designation(), e.employmentType(), e.dateOfJoining(), e.dateOfExit(),
                e.workLocation(), e.workEmail(), e.reportingManagerId(), e.firstName(),
                e.lastName(), e.dateOfBirth(), e.gender(), e.maritalStatus(),
                e.phone(), e.personalEmail(), e.currentAddress(), e.permanentAddress(),
                e.emergencyContactName(), e.emergencyContactPhone(), e.emergencyContactRelation(), e.bankName(),
                e.bankAccountNumber(), e.bankIfsc(), e.panNumber(), e.uanNumber(),
                e.createdBy(), e.createdAt(), e.updatedBy(), e.updatedAt());
    }

    @Transactional
    public EmployeeReference create(EmployeeRequest request, String actor, String ipAddress) {
        validateRelationships(null, request);
        var sequence = sequences.findForUpdate(ENTITY_TYPE)
                .orElseThrow(() -> new IllegalStateException("Employee sequence is missing"));
        String code = String.format(Locale.ROOT, "EMP-%04d", sequence.takeNextValue());
        Employee employee = new Employee(code, actor, LocalDateTime.now(clock));
        List<String> changes = apply(employee, request);
        changes.add(0, "employeeCode");
        employees.save(employee);
        if (request.initialSalary() != null) {
            payroll.addInitialSalary(employee.id(), request.initialSalary(), actor, ipAddress);
        }
        audit.record("CREATE", ENTITY_TYPE, employee.id(), actor, ipAddress, changes);
        return reference(employee);
    }

    @Transactional
    public EmployeeReference update(long id, EmployeeRequest request, String actor, String ipAddress) {
        if (request.initialSalary() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use the salary history endpoint to add a revision");
        }
        Employee employee = employees.findActiveForUpdate(id).orElseThrow(this::notFound);
        validateRelationships(id, request);
        List<String> changes = apply(employee, request);
        if (!changes.isEmpty()) {
            employee.markUpdated(actor, LocalDateTime.now(clock));
        }
        audit.record("UPDATE", ENTITY_TYPE, id, actor, ipAddress, changes);
        return reference(employee);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(long id, String actor, String ipAddress) {
        Employee employee = employees.findActiveForUpdate(id).orElseThrow(this::notFound);
        employee.softDelete(actor, LocalDateTime.now(clock));
        audit.record("DELETE", ENTITY_TYPE, id, actor, ipAddress, List.of("deleted", "deletedAt", "deletedBy"));
    }

    private List<String> apply(Employee employee, EmployeeRequest request) {
        List<String> changes = new ArrayList<>();
        EmployeeStatus status = request.status();
        if (status == null) {
            status = employee.status() == null ? EmployeeStatus.ACTIVE : employee.status();
        }
        EmploymentType employmentType = request.employmentType();
        if (employmentType == null) {
            employmentType = employee.employmentType() == null ? EmploymentType.FULL_TIME : employee.employmentType();
        }
        employee.updateJob(
                changes, status, request.departmentId(), request.designation(),
                employmentType, request.dateOfJoining(), request.dateOfExit(), request.workLocation(),
                request.workEmail(), request.reportingManagerId());
        employee.updatePersonal(
                changes, request.firstName(), request.lastName(), request.dateOfBirth(),
                request.gender(), request.maritalStatus(), request.phone(), request.personalEmail(),
                request.currentAddress(), request.permanentAddress(), request.emergencyContactName(), request.emergencyContactPhone(),
                request.emergencyContactRelation());
        employee.updatePayroll(
                changes, request.bankName(), request.bankAccountNumber(), request.bankIfsc(),
                request.panNumber(), request.uanNumber());
        return changes;
    }

    private void validateRelationships(Long employeeId, EmployeeRequest request) {
        if (request.dateOfExit() != null && request.dateOfExit().isBefore(request.dateOfJoining())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Exit date cannot precede joining date");
        }
        if (request.departmentId() != null && !departments.existsById(request.departmentId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Department does not exist");
        }
        Long managerId = request.reportingManagerId();
        if (managerId != null && (managerId.equals(employeeId) || !employees.existsByIdAndDeletedFalse(managerId))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select another active employee as reporting manager");
        }
    }

    private Sort employeeSort(String value) {
        String[] parts = value.split(",", -1);
        if (parts.length > 2 || !SORT_FIELDS.contains(parts[0])) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported employee sort");
        }
        Sort.Direction direction = parts.length == 1 ? Sort.Direction.ASC
                : Sort.Direction.fromOptionalString(parts[1])
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort direction must be asc or desc"));
        return Sort.by(direction, parts[0]).and(Sort.by("id"));
    }

    private EmployeeSummary summarize(EmployeeListRow row) {
        return new EmployeeSummary(row.getId(), row.getEmployeeCode(), row.getFirstName(), row.getLastName(),
                row.getDepartmentId(), row.getDepartmentName(), row.getDesignation(), row.getWorkEmail(),
                row.getStatus(), row.getDateOfJoining(), mask(row.getBankAccountNumber()), mask(row.getPanNumber()),
                mask(row.getUanNumber()));
    }

    private String mask(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 4 ? "****" : "****" + value.substring(value.length() - 4);
    }

    private EmployeeReference reference(Employee employee) {
        return new EmployeeReference(employee.id(), employee.employeeCode());
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found");
    }
}
