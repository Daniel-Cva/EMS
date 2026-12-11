package com.dj.ems.controller;

import java.util.List;

import com.dj.ems.dto.DepartmentResponse;
import com.dj.ems.service.DepartmentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearerAuth")
class DepartmentController {
    private final DepartmentService departments;

    DepartmentController(DepartmentService departments) {
        this.departments = departments;
    }

    @GetMapping("/api/departments")
    public List<DepartmentResponse> list() {
        return departments.list();
    }
}
