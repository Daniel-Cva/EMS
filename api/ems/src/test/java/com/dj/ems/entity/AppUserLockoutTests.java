package com.dj.ems.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class AppUserLockoutTests {
    @Test
    void lockStartsOnTheFifthFailureAndEndsAtTheFifteenMinuteBoundary() {
        LocalDateTime now = LocalDateTime.of(2025, 1, 1, 12, 0);
        var user = new AppUser("manager", "test-hash", "Test Manager", "manager@example.invalid", Role.MANAGER);
        for (int attempt = 0; attempt < 4; attempt++) {
            user.recordFailure(now);
        }
        assertThat(user.isLocked(now)).isFalse();

        user.recordFailure(now);
        assertThat(user.isLocked(now.plusMinutes(15).minusNanos(1))).isTrue();
        assertThat(user.isLocked(now.plusMinutes(15))).isFalse();

        user.recordFailure(now.plusMinutes(15));
        assertThat(user.isLocked(now.plusMinutes(15))).isFalse();
        for (int attempt = 0; attempt < 3; attempt++) {
            user.recordFailure(now.plusMinutes(15));
        }
        user.recordSuccess(now.plusMinutes(15));
        user.recordFailure(now.plusMinutes(15));
        assertThat(user.isLocked(now.plusMinutes(15))).isFalse();
    }
}
