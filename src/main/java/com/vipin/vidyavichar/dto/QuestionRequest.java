package com.vipin.vidyavichar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or editing a question.
 */
public record QuestionRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Body is required")
        @Size(max = 5000, message = "Body must be at most 5000 characters")
        String body
) {
}
