package com.dj.ems.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import com.dj.ems.dto.EmployeeRequest;
import com.dj.ems.entity.CodeSequence;
import com.dj.ems.repository.CodeSequenceRepository;
import com.dj.ems.repository.DepartmentRepository;
import com.dj.ems.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;

class EmployeeServiceTests {
    @Test
    void formatsSequenceValuesAsEmployeeCodesWithoutTruncatingLongerNumbers() {
        var sequence = mock(CodeSequence.class);
        var sequences = mock(CodeSequenceRepository.class);
        when(sequences.findForUpdate("EMPLOYEE")).thenReturn(Optional.of(sequence));
        when(sequence.takeNextValue()).thenReturn(1L, 2L, 10000L);

        var service = new EmployeeService(mock(EmployeeRepository.class), mock(DepartmentRepository.class),
                sequences, mock(AuditService.class), mock(PayrollService.class), Clock.systemUTC());
        var request = new EmployeeRequest(null, null, "Engineer", null, LocalDate.of(2025, 1, 1), null,
                null, "asha@example.invalid", null, "Asha", "Patil", LocalDate.of(1995, 1, 1),
                null, null, "+919876543210", null, null, null, null, null, null, null, null, null, null, null, null);

        assertThat(service.create(request, "manager", null).employeeCode()).isEqualTo("EMP-0001");
        assertThat(service.create(request, "manager", null).employeeCode()).isEqualTo("EMP-0002");
        assertThat(service.create(request, "manager", null).employeeCode()).isEqualTo("EMP-10000");
    }
}
