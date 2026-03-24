package com.example.task1.auth.dto;

import com.example.task1.ticket.model.UserRole;

public record AuthResponse(
        String token,
        Long userId,
        String name,
        String email,
        UserRole role
) {
}
