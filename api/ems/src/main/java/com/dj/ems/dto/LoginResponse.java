package com.dj.ems.dto;

import com.dj.ems.entity.Role;

import java.time.Instant;

public record LoginResponse(String token, String username, Role role, Instant expiresAt) {}
