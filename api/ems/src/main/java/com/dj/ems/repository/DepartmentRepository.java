package com.dj.ems.repository;

import java.util.List;

import com.dj.ems.dto.DepartmentResponse;
import com.dj.ems.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    @Query("select new com.dj.ems.dto.DepartmentResponse(d.id, d.name, d.description) from Department d order by d.name")
    List<DepartmentResponse> listDepartments();
}
