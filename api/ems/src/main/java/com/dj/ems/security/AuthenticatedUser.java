package com.dj.ems.security;

import com.dj.ems.entity.Role;

import java.security.Principal;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record AuthenticatedUser(String username, Role role, @JsonIgnore long tokenVersion) implements Principal {
    @Override
    @JsonIgnore
    public String getName() {
        return username;
    }
}
