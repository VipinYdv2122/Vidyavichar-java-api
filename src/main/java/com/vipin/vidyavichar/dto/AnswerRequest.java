package com.vipin.vidyavichar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for {@code POST /api/questions/{id}/answers}.
 */
public record AnswerRequest(
        @NotBlank(message = "Answer body is required")
        @Size(max = 5000, message = "Answer body must be at most 5000 characters")
        String body
) {
}
