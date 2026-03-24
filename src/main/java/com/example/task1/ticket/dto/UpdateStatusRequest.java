package com.example.task1.ticket.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateStatusRequest(
        @NotBlank String status,
        String resolutionNote
) {
}
