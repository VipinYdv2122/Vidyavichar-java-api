package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.AnswerRequest;
import com.vipin.vidyavichar.dto.AnswerResponse;
import com.vipin.vidyavichar.dto.PageResponse;
import com.vipin.vidyavichar.dto.QuestionRequest;
import com.vipin.vidyavichar.dto.QuestionResponse;
import com.vipin.vidyavichar.dto.StatusChangeRequest;
import com.vipin.vidyavichar.entity.QuestionStatus;
import com.vipin.vidyavichar.security.CustomUserDetails;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Core business service for the classroom question lifecycle, ownership checks,
 * and teacher answers.
 */
public interface QuestionService {

    /**
     * Creates a new question in {@code OPEN} status. Only students may call this.
     */
    QuestionResponse createQuestion(QuestionRequest request, CustomUserDetails currentUser);

    /**
     * Lists questions visible to the caller: students see only their own, teachers see all.
     */
    PageResponse<QuestionResponse> listQuestions(QuestionStatus status,
                                                 Pageable pageable,
                                                 CustomUserDetails currentUser);

    /**
     * Returns a single question along with its ordered answers.
     * Accessible only to the owning student or any teacher.
     */
    QuestionResponse getQuestionById(Long questionId, CustomUserDetails currentUser);

    /**
     * Updates title and body of a question. Allowed only for the owner while {@code OPEN}.
     */
    QuestionResponse updateQuestion(Long questionId,
                                    QuestionRequest request,
                                    CustomUserDetails currentUser);

    /**
     * Deletes a question. Allowed only for the owner while {@code OPEN}.
     */
    void deleteQuestion(Long questionId, CustomUserDetails currentUser);

    /**
     * Adds a teacher answer to a question. Transitions {@code OPEN -> ANSWERED};
     * keeps {@code ANSWERED -> ANSWERED}; rejects {@code RESOLVED} with 409.
     */
    AnswerResponse addAnswer(Long questionId,
                             AnswerRequest request,
                             CustomUserDetails currentUser);

    /**
     * Lists answers for a question. Accessible only to the owning student or any teacher.
     */
    List<AnswerResponse> getAnswers(Long questionId, CustomUserDetails currentUser);

    /**
     * Changes a question's status to {@code RESOLVED} or {@code OPEN} following the enum transition rules.
     * Only the owning student may call this.
     */
    QuestionResponse changeStatus(Long questionId,
                                  StatusChangeRequest request,
                                  CustomUserDetails currentUser);
}
