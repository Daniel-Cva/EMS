package com.dj.ems.repository;

import java.util.List;
import java.util.Optional;

import com.dj.ems.entity.Payslip;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    List<Payslip> findByEmployeeIdOrderByPayYearDescPayMonthDesc(long employeeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from Payslip p join Employee e on e.id = p.employeeId
            where p.id = :id and e.deleted = false
            """)
    Optional<Payslip> findActiveForUpdate(long id);
}
