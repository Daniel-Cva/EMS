package com.dj.ems.config;

import com.dj.ems.entity.AppUser;
import com.dj.ems.entity.Role;
import com.dj.ems.repository.AppUserRepository;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class InitialAdminSeeder implements CommandLineRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final String username;
    private final String password;

    InitialAdminSeeder(AppUserRepository users, PasswordEncoder passwords,
                   @Value("${ems.auth.admin-username}") String username,
                   @Value("${ems.auth.admin-password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!username.matches("[A-Za-z0-9._-]{1,50}") || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "Set ADMIN_USERNAME (1–50 letters, numbers, dots, underscores or hyphens) "
                    + "and ADMIN_PASSWORD (nonblank, at most 72 UTF-8 bytes) to create the first admin.");
        }
        users.save(new AppUser(username, passwords.encode(password), "Administrator",
                username + "@example.invalid", Role.ADMIN));
    }
}
