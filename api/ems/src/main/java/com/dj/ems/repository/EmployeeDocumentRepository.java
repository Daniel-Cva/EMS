package com.dj.ems.repository;

import java.util.List;
import java.util.Optional;

import com.dj.ems.entity.EmployeeDocument;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {
    String ACTIVE_DOCUMENT = """
            select d from EmployeeDocument d join Employee e on e.id = d.employeeId
            where d.id = :id and e.deleted = false
            """;

    List<EmployeeDocument> findByEmployeeIdOrderByUploadedAtDescIdDesc(long employeeId);

    @Query(ACTIVE_DOCUMENT)
    Optional<EmployeeDocument> findActiveById(long id);

    @Query(ACTIVE_DOCUMENT)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmployeeDocument> findActiveForUpdate(long id);
}
