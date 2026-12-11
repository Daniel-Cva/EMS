package com.dj.ems.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.dj.ems.dto.GeneratePayslipRequest;
import com.dj.ems.dto.PayslipResponse;
import com.dj.ems.dto.PayslipStatusRequest;
import com.dj.ems.dto.SalaryHistoryResponse;
import com.dj.ems.dto.SalaryRevisionRequest;
import com.dj.ems.dto.SalaryRevisionResponse;
import com.dj.ems.entity.Payslip;
import com.dj.ems.entity.PayslipStatus;
import com.dj.ems.entity.SalaryReason;
import com.dj.ems.entity.SalaryRevision;
import com.dj.ems.repository.EmployeeRepository;
import com.dj.ems.repository.PayslipRepository;
import com.dj.ems.repository.SalaryRevisionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PayrollService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    private final EmployeeRepository employees;
    private final SalaryRevisionRepository salaries;
    private final PayslipRepository payslips;
    private final AuditService audit;
    private final Clock clock;

    public PayrollService(EmployeeRepository employees, SalaryRevisionRepository salaries,
                          PayslipRepository payslips, AuditService audit, Clock clock) {
        this.employees = employees;
        this.salaries = salaries;
        this.payslips = payslips;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SalaryHistoryResponse history(long employeeId) {
        requireEmployee(employeeId);
        List<SalaryRevisionResponse> history = salaries.findByEmployeeIdOrderByEffectiveFromDesc(employeeId)
                .stream().map(this::salaryResponse).toList();
        LocalDate today = LocalDate.now(clock);
        SalaryRevisionResponse current = history.stream()
                .filter(revision -> !revision.effectiveFrom().isAfter(today))
                .findFirst().orElse(null);
        return new SalaryHistoryResponse(current, history);
    }

    @Transactional
    public SalaryRevisionResponse revise(long employeeId, SalaryRevisionRequest request, String actor, String ip) {
        employees.findActiveForUpdate(employeeId).orElseThrow(this::employeeNotFound);
        return salaryResponse(append(employeeId, request, actor, ip));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void addInitialSalary(long employeeId, SalaryRevisionRequest request, String actor, String ip) {
        if (request.reason() != SalaryReason.JOINING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Initial salary reason must be JOINING");
        }
        append(employeeId, request, actor, ip);
    }

    @Transactional(readOnly = true)
    public List<PayslipResponse> payslips(long employeeId) {
        requireEmployee(employeeId);
        return payslips.findByEmployeeIdOrderByPayYearDescPayMonthDesc(employeeId)
                .stream().map(this::payslipResponse).toList();
    }

    @Transactional
    public PayslipResponse generate(long employeeId, GeneratePayslipRequest request, String actor, String ip) {
        employees.findActiveForUpdate(employeeId).orElseThrow(this::employeeNotFound);
        YearMonth period = YearMonth.of(request.year(), request.month());
        SalaryRevision salary = salaries.findFirstByEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                        employeeId, period.atEndOfMonth())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "No salary revision applies to that month"));
        Payslip payslip = payslips.save(new Payslip(employeeId, (short) period.getYear(), (byte) period.getMonthValue(),
                salary, actor, LocalDateTime.now(clock)));
        audit.record("PAYSLIP_GENERATE", "PAYSLIP", payslip.id(), actor, ip, List.of("payYear", "payMonth"));
        return payslipResponse(payslip);
    }

    @Transactional
    public PayslipResponse setStatus(long id, PayslipStatusRequest request, String actor, String ip) {
        if (request.paidOn() != null && request.status() != PayslipStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid date requires PAID status");
        }
        Payslip payslip = payslips.findActiveForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found"));
        LocalDate paidOn = request.paidOn();
        if (request.status() == PayslipStatus.PAID && paidOn == null) {
            paidOn = payslip.paidOn() == null ? LocalDate.now(clock) : payslip.paidOn();
        }
        List<String> changes = new ArrayList<>(2);
        if (payslip.status() != request.status()) {
            changes.add("status");
        }
        if (!Objects.equals(payslip.paidOn(), paidOn)) {
            changes.add("paidOn");
        }
        if (!changes.isEmpty()) {
            payslip.changeStatus(request.status(), paidOn);
            audit.record("PAYSLIP_STATUS", "PAYSLIP", id, actor, ip, changes);
        }
        return payslipResponse(payslip);
    }

    private SalaryRevision append(long employeeId, SalaryRevisionRequest request, String actor, String ip) {
        int effectiveYear = request.effectiveFrom().getYear();
        if (effectiveYear < 1000 || effectiveYear > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Effective date must have a year from 1000 to 9999");
        }
        BigDecimal basic = amount(request.basic());
        BigDecimal hra = amount(request.hra());
        BigDecimal allowances = amount(request.allowances());
        BigDecimal deductions = amount(request.deductions());
        BigDecimal gross = basic.add(hra).add(allowances);
        BigDecimal net = gross.subtract(deductions);
        if (gross.compareTo(MAX_AMOUNT) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gross salary exceeds the supported amount");
        }
        if (net.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Deductions cannot exceed gross salary");
        }
        SalaryRevision revision = salaries.save(new SalaryRevision(employeeId, request.effectiveFrom(), basic, hra,
                allowances, deductions, gross, net, request.reason(), request.remarks(), actor, LocalDateTime.now(clock)));
        audit.record("SALARY_REVISION", "SALARY", revision.id(), actor, ip, List.of("effectiveFrom", "reason"));
        return revision;
    }

    private BigDecimal amount(BigDecimal input) {
        return (input == null ? BigDecimal.ZERO : input).setScale(2);
    }

    private void requireEmployee(long employeeId) {
        if (!employees.existsByIdAndDeletedFalse(employeeId)) {
            throw employeeNotFound();
        }
    }

    private ResponseStatusException employeeNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found");
    }

    private SalaryRevisionResponse salaryResponse(SalaryRevision revision) {
        return new SalaryRevisionResponse(revision.id(), revision.effectiveFrom(), revision.basic(), revision.hra(),
                revision.allowances(), revision.deductions(), revision.gross(), revision.net(), revision.currency(),
                revision.reason(), revision.remarks(), revision.changedBy(), revision.createdAt());
    }

    private PayslipResponse payslipResponse(Payslip payslip) {
        return new PayslipResponse(payslip.id(), payslip.payYear(), payslip.payMonth(), payslip.basic(), payslip.hra(),
                payslip.allowances(), payslip.deductions(), payslip.gross(), payslip.netPay(), payslip.status(),
                payslip.paidOn(), payslip.generatedBy(), payslip.createdAt());
    }
}
