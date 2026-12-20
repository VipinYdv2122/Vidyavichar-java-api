package com.vipin.vidyavichar.dto;

import com.vipin.vidyavichar.entity.QuestionStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for {@code PATCH /api/questions/{id}/status}.
 * Only {@code RESOLVED} or {@code OPEN} are allowed by the service; {@code ANSWERED}
 * can only be set by posting an answer.
 */
public record StatusChangeRequest(
        @NotNull(message = "Status is required")
        QuestionStatus status
) {
}
