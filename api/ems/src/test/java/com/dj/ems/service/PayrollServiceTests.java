package com.dj.ems.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import com.dj.ems.dto.SalaryRevisionRequest;
import com.dj.ems.entity.Employee;
import com.dj.ems.entity.SalaryReason;
import com.dj.ems.repository.EmployeeRepository;
import com.dj.ems.repository.PayslipRepository;
import com.dj.ems.repository.SalaryRevisionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PayrollServiceTests {
    private final LocalDate effectiveDate = LocalDate.of(2025, 1, 1);
    private final SalaryRevisionRepository salaries = mock(SalaryRevisionRepository.class);
    private final PayrollService payroll = payrollService();

    @Test
    void calculatesExactGrossAndNetWithMissingAllowances() {
        when(salaries.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var request = new SalaryRevisionRequest(effectiveDate, new BigDecimal("0.10"), new BigDecimal("0.20"),
                null, new BigDecimal("0.05"), SalaryReason.JOINING, null);

        var saved = payroll.revise(1L, request, "manager", null);

        assertThat(saved.gross()).isEqualByComparingTo("0.30");
        assertThat(saved.net()).isEqualByComparingTo("0.25");
        assertThat(saved.allowances()).isEqualByComparingTo("0.00");
    }

    @Test
    void rejectsGrossAboveTheDatabaseLimitBeforeWriting() {
        var request = new SalaryRevisionRequest(effectiveDate, new BigDecimal("9999999999.99"),
                new BigDecimal("0.01"), null, null, SalaryReason.JOINING, null);

        assertThatThrownBy(() -> payroll.revise(1L, request, "manager", null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(salaries);
    }

    private PayrollService payrollService() {
        var employees = mock(EmployeeRepository.class);
        when(employees.findActiveForUpdate(1L))
                .thenReturn(Optional.of(new Employee("EMP-0001", "manager", LocalDateTime.of(2025, 1, 1, 0, 0))));
        return new PayrollService(employees, salaries, mock(PayslipRepository.class), mock(AuditService.class),
                Clock.systemUTC());
    }
}
