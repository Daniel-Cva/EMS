package com.dj.ems.controller;

import java.net.URI;
import java.security.Principal;

import com.dj.ems.dto.EmployeeReference;
import com.dj.ems.dto.EmployeeRequest;
import com.dj.ems.dto.EmployeeResponse;
import com.dj.ems.dto.EmployeeSummary;
import com.dj.ems.dto.PageResponse;
import com.dj.ems.entity.EmployeeStatus;
import com.dj.ems.service.EmployeeService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
@SecurityRequirement(name = "bearerAuth")
class EmployeeController {
    private final EmployeeService employees;

    EmployeeController(EmployeeService employees) {
        this.employees = employees;
    }

    @GetMapping
    public PageResponse<EmployeeSummary> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search, @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "employeeCode,asc") String sort) {
        return employees.list(page, size, search, status, departmentId, sort);
    }

    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable long id) {
        return employees.get(id);
    }

    @PostMapping
    public ResponseEntity<EmployeeReference> create(@Valid @RequestBody EmployeeRequest body, Principal actor,
                                                     HttpServletRequest http) {
        EmployeeReference result = employees.create(body, actor.getName(), http.getRemoteAddr());
        return ResponseEntity.created(URI.create("/api/employees/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    public EmployeeReference update(@PathVariable long id, @Valid @RequestBody EmployeeRequest body, Principal actor,
                                    HttpServletRequest http) {
        return employees.update(id, body, actor.getName(), http.getRemoteAddr());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, Principal actor, HttpServletRequest http) {
        employees.delete(id, actor.getName(), http.getRemoteAddr());
    }
}
