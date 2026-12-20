package com.vipin.vidyavichar.dto;

import com.vipin.vidyavichar.entity.Answer;

import java.time.Instant;

/**
 * DTO representing a single teacher answer.
 */
public record AnswerResponse(
        Long id,
        Long teacherId,
        String teacherName,
        String body,
        Instant createdAt
) {
    public static AnswerResponse from(Answer answer) {
        return new AnswerResponse(
                answer.getId(),
                answer.getTeacher().getId(),
                answer.getTeacher().getName(),
                answer.getBody(),
                answer.getCreatedAt()
        );
    }
}
