package com.dj.ems.service;

import java.util.List;

import com.dj.ems.dto.DepartmentResponse;
import com.dj.ems.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {
    private final DepartmentRepository departments;

    public DepartmentService(DepartmentRepository departments) {
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> list() {
        return departments.listDepartments();
    }
}
