package com.amit.supportagent.rag.dto;

import jakarta.validation.constraints.NotBlank;

public record DocumentSearchRequest(
        @NotBlank(message = "Search query cannot be empty")
        String query
) {
}