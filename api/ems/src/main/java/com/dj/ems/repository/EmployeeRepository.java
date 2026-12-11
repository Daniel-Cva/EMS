package com.dj.ems.repository;

import java.util.Optional;

import com.dj.ems.entity.Employee;
import com.dj.ems.entity.EmployeeStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    String FILTERS = """
            where e.deleted = false
                and (:status is null or e.status = :status)
                and (:departmentId is null or e.departmentId = :departmentId)
                and (:search is null or e.employeeCode like :search escape '!'
                    or e.workEmail like :search escape '!'
                    or concat(e.firstName, ' ', e.lastName) like :search escape '!')
            """;

    @Query(value = """
            select e.id as id, e.employeeCode as employeeCode, e.firstName as firstName, e.lastName as lastName,
                e.departmentId as departmentId, d.name as departmentName, e.designation as designation,
                e.workEmail as workEmail, e.status as status, e.dateOfJoining as dateOfJoining,
                e.bankAccountNumber as bankAccountNumber, e.panNumber as panNumber, e.uanNumber as uanNumber
            from Employee e left join Department d on d.id = e.departmentId
            """ + FILTERS,
            countQuery = "select count(e) from Employee e " + FILTERS)
    Page<EmployeeListRow> search(EmployeeStatus status, Long departmentId, String search, Pageable page);

    Optional<Employee> findByIdAndDeletedFalse(long id);

    boolean existsByIdAndDeletedFalse(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id and e.deleted = false")
    Optional<Employee> findActiveForUpdate(long id);
}
