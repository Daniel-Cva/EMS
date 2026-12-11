package com.dj.ems.service;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.dj.ems.dto.AuditLogResponse;
import com.dj.ems.dto.CreateUserRequest;
import com.dj.ems.dto.LoginLogResponse;
import com.dj.ems.dto.PageResponse;
import com.dj.ems.dto.UserResponse;
import com.dj.ems.entity.AppUser;
import com.dj.ems.entity.Role;
import com.dj.ems.repository.AppUserRepository;
import com.dj.ems.repository.AuditLogRepository;
import com.dj.ems.repository.LoginLogRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class AdminService {
    private static final String USER = "APP_USER";

    private final AppUserRepository users;
    private final AuditLogRepository auditLogs;
    private final LoginLogRepository loginLogs;
    private final AuditService audit;
    private final PasswordEncoder passwords;

    public AdminService(AppUserRepository users, AuditLogRepository auditLogs, LoginLogRepository loginLogs,
                        AuditService audit, PasswordEncoder passwords) {
        this.users = users;
        this.auditLogs = auditLogs;
        this.loginLogs = loginLogs;
        this.audit = audit;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> users(int page, int size) {
        return PageResponse.from(users.listUsers(Pages.create(page, size, Sort.by("username"))));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request, String actor, String ipAddress) {
        if (request.role() != null && request.role() != Role.MANAGER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This endpoint creates manager accounts");
        }
        AppUser user = users.save(new AppUser(request.username(), encode(request.password()),
                request.fullName().strip(), request.email(), Role.MANAGER));
        audit.record("USER_CREATE", USER, user.id(), actor, ipAddress,
                List.of("username", "fullName", "email", "role", "enabled"));
        return response(user);
    }

    @Transactional
    public UserResponse setEnabled(long id, boolean enabled, String actor, String ipAddress) {
        AppUser user = managerForUpdate(id);
        if (user.enabled() != enabled) {
            user.setEnabled(enabled);
            audit.record(enabled ? "USER_ENABLE" : "USER_DISABLE", USER, id, actor, ipAddress, List.of("enabled"));
        }
        return response(user);
    }

    @Transactional
    public void resetPassword(long id, String password, String actor, String ipAddress) {
        String hash = encode(password);
        managerForUpdate(id).resetPassword(hash);
        audit.record("PASSWORD_RESET", USER, id, actor, ipAddress, List.of());
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> auditLogs(int page, int size, String entityType, String performedBy) {
        var paging = Pages.create(page, size, Sort.by(Sort.Direction.DESC, "performedAt", "id"));
        return PageResponse.from(auditLogs.search(entityType, performedBy, paging));
    }

    @Transactional(readOnly = true)
    public PageResponse<LoginLogResponse> loginLogs(int page, int size, String username, Boolean success) {
        var paging = Pages.create(page, size, Sort.by(Sort.Direction.DESC, "loggedAt", "id"));
        return PageResponse.from(loginLogs.search(username, success, paging));
    }

    private AppUser managerForUpdate(long id) {
        return users.findByIdAndRoleForUpdate(id, Role.MANAGER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manager account not found"));
    }

    private String encode(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password may contain at most 72 UTF-8 bytes");
        }
        return passwords.encode(password);
    }

    private UserResponse response(AppUser user) {
        return new UserResponse(user.id(), user.username(), user.fullName(), user.email(), user.role(),
                user.enabled(), user.lastLoginAt());
    }
}
