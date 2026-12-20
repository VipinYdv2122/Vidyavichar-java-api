package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.AnswerRequest;
import com.vipin.vidyavichar.dto.AnswerResponse;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private AnswerRepository answerRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private QuestionServiceImpl questionService;

    private User ownerStudent;
    private User otherStudent;
    private User teacher;

    @BeforeEach
    void setUp() {
        ownerStudent = user(1L, "Asha", "asha@example.com", Role.STUDENT);
        otherStudent = user(2L, "Rohan", "rohan@example.com", Role.STUDENT);
        teacher = user(3L, "Dr. Mehta", "mehta@example.com", Role.TEACHER);
    }

    @Test
    void studentCreatesQuestion_startsOpen() {
        QuestionRequest request = new QuestionRequest("What is deadlock?", "Explain Coffman conditions.");
        when(userRepository.findById(1L)).thenReturn(Optional.of(ownerStudent));
        when(questionRepository.save(any(Question.class))).thenAnswer(inv -> {
            Question saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        QuestionResponse response = questionService.createQuestion(request, new CustomUserDetails(ownerStudent));

        assertEquals(10L, response.id());
        assertEquals(QuestionStatus.OPEN, response.status());
        assertEquals(1L, response.authorId());
    }

    @Test
    void teacherCannotCreateQuestion_throwsForbidden() {
        QuestionRequest request = new QuestionRequest("Title", "Body");

        assertThrows(ForbiddenOperationException.class,
                () -> questionService.createQuestion(request, new CustomUserDetails(teacher)));
    }

    @Test
    void nonOwnerStudentGetsForbidden_whenReadingAnotherStudentsQuestion() {
        Question question = question(10L, ownerStudent, QuestionStatus.OPEN);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));

        assertThrows(ForbiddenOperationException.class,
                () -> questionService.getQuestionById(10L, new CustomUserDetails(otherStudent)));
    }

    @Test
    void answeringOpenQuestion_movesStatusToAnswered() {
        Question question = question(10L, ownerStudent, QuestionStatus.OPEN);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));
        when(userRepository.findById(3L)).thenReturn(Optional.of(teacher));
        when(answerRepository.save(any(Answer.class))).thenAnswer(inv -> {
            Answer saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });

        AnswerResponse response = questionService.addAnswer(
                10L,
                new AnswerRequest("All four conditions must hold simultaneously."),
                new CustomUserDetails(teacher)
        );

        assertEquals(100L, response.id());
        assertEquals(QuestionStatus.ANSWERED, question.getStatus());
        verify(questionRepository).save(question);
    }

    @Test
    void answeringResolvedQuestion_throwsConflict() {
        Question question = question(10L, ownerStudent, QuestionStatus.RESOLVED);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));

        assertThrows(InvalidStatusTransitionException.class,
                () -> questionService.addAnswer(10L, new AnswerRequest("Too late"), new CustomUserDetails(teacher)));
    }

    @Test
    void illegalStatusTransition_openToResolved_throwsConflict() {
        Question question = question(10L, ownerStudent, QuestionStatus.OPEN);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));

        assertThrows(InvalidStatusTransitionException.class,
                () -> questionService.changeStatus(
                        10L,
                        new StatusChangeRequest(QuestionStatus.RESOLVED),
                        new CustomUserDetails(ownerStudent)
                ));
    }

    @Test
    void settingStatusToAnsweredDirectly_throwsConflict() {
        Question question = question(10L, ownerStudent, QuestionStatus.OPEN);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));

        assertThrows(InvalidStatusTransitionException.class,
                () -> questionService.changeStatus(
                        10L,
                        new StatusChangeRequest(QuestionStatus.ANSWERED),
                        new CustomUserDetails(ownerStudent)
                ));
    }

    @Test
    void editBlockedWhenNotOpen_throwsConflict() {
        Question question = question(10L, ownerStudent, QuestionStatus.ANSWERED);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));

        assertThrows(InvalidStatusTransitionException.class,
                () -> questionService.updateQuestion(
                        10L,
                        new QuestionRequest("Updated", "Body"),
                        new CustomUserDetails(ownerStudent)
                ));
    }

    @Test
    void deleteBlockedWhenNotOpen_throwsConflict() {
        Question question = question(10L, ownerStudent, QuestionStatus.ANSWERED);
        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));

        assertThrows(InvalidStatusTransitionException.class,
                () -> questionService.deleteQuestion(10L, new CustomUserDetails(ownerStudent)));
    }

    @Test
    void unknownQuestionId_throwsNotFound() {
        when(questionRepository.findByIdWithAuthor(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> questionService.getAnswers(999L, new CustomUserDetails(teacher)));
    }

    @Test
    void ownerCanReadQuestionWithAnswers() {
        Question question = question(10L, ownerStudent, QuestionStatus.ANSWERED);
        Answer answer = new Answer(question, teacher, "Here is the explanation.");
        ReflectionTestUtils.setField(answer, "id", 50L);

        when(questionRepository.findByIdWithAuthor(10L)).thenReturn(Optional.of(question));
        when(answerRepository.findAllByQuestionIdWithTeacher(10L)).thenReturn(List.of(answer));

        QuestionResponse response = questionService.getQuestionById(10L, new CustomUserDetails(ownerStudent));

        assertEquals(1, response.answerCount());
        assertEquals(1, response.answers().size());
        assertEquals("Dr. Mehta", response.answers().get(0).teacherName());
    }

    private User user(Long id, String name, String email, Role role) {
        User u = new User(name, email, "hash", role);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Question question(Long id, User author, QuestionStatus status) {
        Question q = new Question("Title", "Body", author);
        q.setStatus(status);
        ReflectionTestUtils.setField(q, "id", id);
        return q;
    }
}
