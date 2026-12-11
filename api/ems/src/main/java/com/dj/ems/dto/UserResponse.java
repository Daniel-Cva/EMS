package com.dj.ems.dto;

import java.time.LocalDateTime;
import com.dj.ems.entity.Role;

public record UserResponse(Long id, String username, String fullName, String email, Role role,
                           boolean enabled, LocalDateTime lastLoginAt) {}
