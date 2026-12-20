package com.vipin.vidyavichar.controller;

import com.vipin.vidyavichar.dto.AnswerRequest;
import com.vipin.vidyavichar.dto.AnswerResponse;
import com.vipin.vidyavichar.dto.PageResponse;
import com.vipin.vidyavichar.dto.QuestionRequest;
import com.vipin.vidyavichar.dto.QuestionResponse;
import com.vipin.vidyavichar.dto.StatusChangeRequest;
import com.vipin.vidyavichar.entity.QuestionStatus;
import com.vipin.vidyavichar.security.CustomUserDetails;
import com.vipin.vidyavichar.service.QuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for classroom questions, teacher answers, and lifecycle transitions.
 */
@RestController
@RequestMapping("/api/questions")
@Tag(name = "Questions", description = "Classroom Q&A lifecycle and answers")
@SecurityRequirement(name = "bearerAuth")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Create a new question (STUDENT only)")
    public ResponseEntity<QuestionResponse> createQuestion(
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        QuestionResponse created = questionService.createQuestion(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List visible questions (students see their own; teachers see all)")
    public ResponseEntity<PageResponse<QuestionResponse>> listQuestions(
            @RequestParam(required = false) QuestionStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(questionService.listQuestions(status, pageable, currentUser));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single question with its answers")
    public ResponseEntity<QuestionResponse> getQuestion(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(questionService.getQuestionById(id, currentUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Edit an OPEN question (owner student only)")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(questionService.updateQuestion(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Delete an OPEN question (owner student only)")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        questionService.deleteQuestion(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/answers")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Add an answer to a question (TEACHER only; moves OPEN -> ANSWERED)")
    public ResponseEntity<AnswerResponse> addAnswer(
            @PathVariable Long id,
            @Valid @RequestBody AnswerRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        AnswerResponse created = questionService.addAnswer(id, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}/answers")
    @Operation(summary = "List answers for a question")
    public ResponseEntity<List<AnswerResponse>> getAnswers(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(questionService.getAnswers(id, currentUser));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Transition status to RESOLVED or OPEN (owner student only)")
    public ResponseEntity<QuestionResponse> changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusChangeRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(questionService.changeStatus(id, request, currentUser));
    }
}
