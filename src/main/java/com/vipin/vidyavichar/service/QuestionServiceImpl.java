package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.AnswerRequest;
import com.vipin.vidyavichar.dto.AnswerResponse;
import com.vipin.vidyavichar.dto.PageResponse;
import com.vipin.vidyavichar.dto.QuestionRequest;
import com.vipin.vidyavichar.dto.QuestionResponse;
import com.vipin.vidyavichar.dto.StatusChangeRequest;
import com.vipin.vidyavichar.entity.Answer;
import com.vipin.vidyavichar.entity.Question;
import com.vipin.vidyavichar.entity.QuestionStatus;
import com.vipin.vidyavichar.entity.Role;
import com.vipin.vidyavichar.entity.User;
import com.vipin.vidyavichar.exception.ForbiddenOperationException;
import com.vipin.vidyavichar.exception.InvalidStatusTransitionException;
import com.vipin.vidyavichar.exception.ResourceNotFoundException;
import com.vipin.vidyavichar.repository.AnswerRepository;
import com.vipin.vidyavichar.repository.QuestionRepository;
import com.vipin.vidyavichar.repository.UserRepository;
import com.vipin.vidyavichar.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QuestionServiceImpl implements QuestionService {

    private static final int MAX_PAGE_SIZE = 50;

    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final UserRepository userRepository;

    public QuestionServiceImpl(QuestionRepository questionRepository,
                               AnswerRepository answerRepository,
                               UserRepository userRepository) {
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public QuestionResponse createQuestion(QuestionRequest request, CustomUserDetails currentUser) {
        if (currentUser.getRole() != Role.STUDENT) {
            throw new ForbiddenOperationException("Only students can create questions");
        }

        User author = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));

        Question question = new Question(request.title().trim(), request.body().trim(), author);
        Question saved = questionRepository.save(question);
        return QuestionResponse.summary(saved, 0L);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuestionResponse> listQuestions(QuestionStatus status,
                                                        Pageable pageable,
                                                        CustomUserDetails currentUser) {
        Pageable safePageable = enforceMaxPageSize(pageable);
        Page<Question> page = fetchVisiblePage(status, safePageable, currentUser);

        // Fetch all answer counts in a single grouped query to avoid N+1 SELECTs.
        Map<Long, Long> answerCounts = fetchAnswerCounts(page.getContent());
        Page<QuestionResponse> mapped = page.map(
                q -> QuestionResponse.summary(q, answerCounts.getOrDefault(q.getId(), 0L))
        );
        return PageResponse.from(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionResponse getQuestionById(Long questionId, CustomUserDetails currentUser) {
        Question question = findQuestionWithAuthorOrThrow(questionId);
        verifyCanRead(question, currentUser);

        List<AnswerResponse> answers = answerRepository.findAllByQuestionIdWithTeacher(questionId)
                .stream()
                .map(AnswerResponse::from)
                .toList();
        return QuestionResponse.detail(question, answers);
    }

    @Override
    @Transactional
    public QuestionResponse updateQuestion(Long questionId,
                                           QuestionRequest request,
                                           CustomUserDetails currentUser) {
        Question question = findQuestionWithAuthorOrThrow(questionId);
        verifyIsOwner(question, currentUser);

        if (question.getStatus() != QuestionStatus.OPEN) {
            throw new InvalidStatusTransitionException(
                    "Only OPEN questions can be edited; current status is " + question.getStatus());
        }

        question.setTitle(request.title().trim());
        question.setBody(request.body().trim());
        Question saved = questionRepository.save(question);
        long count = answerRepository.countByQuestionId(saved.getId());
        return QuestionResponse.summary(saved, count);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long questionId, CustomUserDetails currentUser) {
        Question question = findQuestionWithAuthorOrThrow(questionId);
        verifyIsOwner(question, currentUser);

        if (question.getStatus() != QuestionStatus.OPEN) {
            throw new InvalidStatusTransitionException(
                    "Only OPEN questions can be deleted; current status is " + question.getStatus());
        }

        questionRepository.delete(question);
    }

    @Override
    @Transactional
    public AnswerResponse addAnswer(Long questionId,
                                    AnswerRequest request,
                                    CustomUserDetails currentUser) {
        if (currentUser.getRole() != Role.TEACHER) {
            throw new ForbiddenOperationException("Only teachers can answer questions");
        }

        Question question = findQuestionWithAuthorOrThrow(questionId);
        if (question.getStatus() == QuestionStatus.RESOLVED) {
            throw new InvalidStatusTransitionException("Cannot answer a RESOLVED question");
        }

        User teacher = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));

        Answer answer = new Answer(question, teacher, request.body().trim());
        Answer saved = answerRepository.save(answer);

        if (question.getStatus() == QuestionStatus.OPEN) {
            transitionStatus(question, QuestionStatus.ANSWERED);
            questionRepository.save(question);
        }

        return AnswerResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnswerResponse> getAnswers(Long questionId, CustomUserDetails currentUser) {
        Question question = findQuestionWithAuthorOrThrow(questionId);
        verifyCanRead(question, currentUser);

        return answerRepository.findAllByQuestionIdWithTeacher(questionId)
                .stream()
                .map(AnswerResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public QuestionResponse changeStatus(Long questionId,
                                         StatusChangeRequest request,
                                         CustomUserDetails currentUser) {
        Question question = findQuestionWithAuthorOrThrow(questionId);
        verifyIsOwner(question, currentUser);

        QuestionStatus target = request.status();
        // ANSWERED can only be entered by a teacher posting an answer.
        if (target == QuestionStatus.ANSWERED) {
            throw new InvalidStatusTransitionException(
                    "Status ANSWERED can only be set by posting an answer");
        }

        transitionStatus(question, target);
        Question saved = questionRepository.save(question);
        long count = answerRepository.countByQuestionId(saved.getId());
        return QuestionResponse.summary(saved, count);
    }

    private Question findQuestionWithAuthorOrThrow(Long questionId) {
        return questionRepository.findByIdWithAuthor(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + questionId));
    }

    private void verifyCanRead(Question question, CustomUserDetails currentUser) {
        if (currentUser.getRole() == Role.TEACHER) {
            return;
        }
        verifyIsOwner(question, currentUser);
    }

    private void verifyIsOwner(Question question, CustomUserDetails currentUser) {
        if (!question.getAuthor().getId().equals(currentUser.getId())) {
            throw new ForbiddenOperationException("You do not have permission to access this question");
        }
    }

    private void transitionStatus(Question question, QuestionStatus next) {
        QuestionStatus current = question.getStatus();
        if (!current.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException(
                    "Cannot transition question status from " + current + " to " + next);
        }
        question.setStatus(next);
    }

    private Page<Question> fetchVisiblePage(QuestionStatus status,
                                            Pageable pageable,
                                            CustomUserDetails currentUser) {
        boolean isTeacher = currentUser.getRole() == Role.TEACHER;
        if (isTeacher) {
            return status != null
                    ? questionRepository.findAllByStatus(status, pageable)
                    : questionRepository.findAll(pageable);
        }
        return status != null
                ? questionRepository.findAllByAuthorIdAndStatus(currentUser.getId(), status, pageable)
                : questionRepository.findAllByAuthorId(currentUser.getId(), pageable);
    }

    private Map<Long, Long> fetchAnswerCounts(List<Question> questions) {
        Map<Long, Long> counts = new HashMap<>();
        if (questions.isEmpty()) {
            return counts;
        }
        List<Long> ids = questions.stream().map(Question::getId).toList();
        for (Object[] row : answerRepository.countByQuestionIds(ids)) {
            Long questionId = (Long) row[0];
            Long count = (Long) row[1];
            counts.put(questionId, count);
        }
        return counts;
    }

    private Pageable enforceMaxPageSize(Pageable pageable) {
        int clampedSize = Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        if (clampedSize == pageable.getPageSize()) {
            return pageable;
        }
        return PageRequest.of(pageable.getPageNumber(), clampedSize, pageable.getSort());
    }
}
