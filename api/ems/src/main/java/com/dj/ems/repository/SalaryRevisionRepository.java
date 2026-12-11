package com.dj.ems.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.dj.ems.entity.SalaryRevision;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaryRevisionRepository extends JpaRepository<SalaryRevision, Long> {
    List<SalaryRevision> findByEmployeeIdOrderByEffectiveFromDesc(long employeeId);

    Optional<SalaryRevision> findFirstByEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            long employeeId, LocalDate endOfMonth);
}
