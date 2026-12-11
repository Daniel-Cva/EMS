package com.dj.ems.controller;

import java.net.URI;
import java.security.Principal;

import com.dj.ems.dto.AuditLogResponse;
import com.dj.ems.dto.CreateUserRequest;
import com.dj.ems.dto.LoginLogResponse;
import com.dj.ems.dto.PageResponse;
import com.dj.ems.dto.ResetPasswordRequest;
import com.dj.ems.dto.SetUserEnabledRequest;
import com.dj.ems.dto.UserResponse;
import com.dj.ems.service.AdminService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
class AdminController {
    private final AdminService admin;

    AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/users")
    public PageResponse<UserResponse> users(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return admin.users(page, size);
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest body, Principal actor,
                                                HttpServletRequest http) {
        UserResponse result = admin.create(body, actor.getName(), http.getRemoteAddr());
        return ResponseEntity.created(URI.create("/api/admin/users/" + result.id())).body(result);
    }

    @PatchMapping("/users/{id}/enabled")
    public UserResponse setEnabled(@PathVariable long id, @Valid @RequestBody SetUserEnabledRequest body,
                                   Principal actor, HttpServletRequest http) {
        return admin.setEnabled(id, body.enabled(), actor.getName(), http.getRemoteAddr());
    }

    @PatchMapping("/users/{id}/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable long id, @Valid @RequestBody ResetPasswordRequest body, Principal actor,
                              HttpServletRequest http) {
        admin.resetPassword(id, body.password(), actor.getName(), http.getRemoteAddr());
    }

    @GetMapping("/audit-logs")
    public PageResponse<AuditLogResponse> auditLogs(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) String entityType,
                                                    @RequestParam(required = false) String performedBy) {
        return admin.auditLogs(page, size, entityType, performedBy);
    }

    @GetMapping("/login-logs")
    public PageResponse<LoginLogResponse> loginLogs(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) String username,
                                                    @RequestParam(required = false) Boolean success) {
        return admin.loginLogs(page, size, username, success);
    }
}
