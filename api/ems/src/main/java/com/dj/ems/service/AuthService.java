package com.dj.ems.service;

import com.dj.ems.dto.LoginRequest;
import com.dj.ems.dto.LoginResponse;
import com.dj.ems.entity.AppUser;
import com.dj.ems.entity.LoginLog.FailureReason;
import com.dj.ems.entity.LoginLog;
import com.dj.ems.repository.AppUserRepository;
import com.dj.ems.repository.LoginLogRepository;
import com.dj.ems.security.JwtService;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class AuthService {
    private final AppUserRepository users;
    private final LoginLogRepository loginLogs;
    private final PasswordEncoder passwords;
    private final JwtService tokens;
    private final Clock clock;
    private final String dummyHash;

    AuthService(AppUserRepository users, LoginLogRepository loginLogs,
                PasswordEncoder passwords, JwtService tokens, Clock clock) {
        this.users = users;
        this.loginLogs = loginLogs;
        this.passwords = passwords;
        this.tokens = tokens;
        this.clock = clock;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Optional<LoginResponse> login(LoginRequest request, String ipAddress, String userAgent) {
        AppUser user = users.findForLogin(request.username()).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        FailureReason failure = authenticate(user, request.password(), now);

        loginLogs.save(new LoginLog(user == null ? null : user.id(), request.username(), failure,
                truncate(ipAddress, 45), truncate(userAgent, 255), now));

        // Returning an empty result lets the transaction commit before the controller sends 401.
        return failure == null ? Optional.of(tokens.issue(user.username(), user.role(), user.tokenVersion()))
                : Optional.empty();
    }

    private FailureReason authenticate(AppUser user, String password, LocalDateTime now) {
        boolean passwordFits = password.getBytes(StandardCharsets.UTF_8).length <= 72;
        String hash = user == null ? dummyHash : user.passwordHash();
        boolean matches = passwords.matches(passwordFits ? password : "", hash) && passwordFits;

        if (user == null) {
            return FailureReason.UNKNOWN_USER;
        }
        if (!user.enabled()) {
            return FailureReason.ACCOUNT_DISABLED;
        }
        if (user.isLocked(now)) {
            return FailureReason.ACCOUNT_LOCKED;
        }
        if (!matches) {
            user.recordFailure(now);
            return FailureReason.BAD_PASSWORD;
        }
        user.recordSuccess(now);
        return null;
    }

    private String truncate(String value, int maxCodePoints) {
        if (value == null || value.codePointCount(0, value.length()) <= maxCodePoints) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, maxCodePoints));
    }
}
