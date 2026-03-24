package com.example.task1.auth.security;

import com.example.task1.ticket.model.UserRole;

public record AppUserPrincipal(
        Long id,
        String email,
        UserRole role
) {
}
