package com.vipin.vidyavichar.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.vipin.vidyavichar.entity.Question;
import com.vipin.vidyavichar.entity.QuestionStatus;

import java.time.Instant;
import java.util.List;

/**
 * DTO for question responses.
 *
 * <p>List endpoints omit {@code answers} ({@code null}, excluded via {@link JsonInclude})
 * to keep paginated responses compact, while {@code GET /api/questions/{id}} includes it.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record QuestionResponse(
        Long id,
        String title,
        String body,
        QuestionStatus status,
        Long authorId,
        String authorName,
        long answerCount,
        Instant createdAt,
        Instant updatedAt,
        List<AnswerResponse> answers
) {
    public static QuestionResponse summary(Question question, long answerCount) {
        return new QuestionResponse(
                question.getId(),
                question.getTitle(),
                question.getBody(),
                question.getStatus(),
                question.getAuthor().getId(),
                question.getAuthor().getName(),
                answerCount,
                question.getCreatedAt(),
                question.getUpdatedAt(),
                null
        );
    }

    public static QuestionResponse detail(Question question, List<AnswerResponse> answers) {
        return new QuestionResponse(
                question.getId(),
                question.getTitle(),
                question.getBody(),
                question.getStatus(),
                question.getAuthor().getId(),
                question.getAuthor().getName(),
                answers.size(),
                question.getCreatedAt(),
                question.getUpdatedAt(),
                answers
        );
    }
}
