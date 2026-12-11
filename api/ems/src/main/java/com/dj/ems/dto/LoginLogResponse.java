package com.dj.ems.dto;

import java.time.LocalDateTime;
import com.dj.ems.entity.LoginLog.FailureReason;

public record LoginLogResponse(Long id, Long userId, String username, boolean success,
                               FailureReason failureReason, String ipAddress, String userAgent, LocalDateTime loggedAt) {}
