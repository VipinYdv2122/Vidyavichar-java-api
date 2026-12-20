package com.vipin.vidyavichar.repository;

import com.vipin.vidyavichar.entity.Question;
import com.vipin.vidyavichar.entity.QuestionStatus;
import com.vipin.vidyavichar.entity.Role;
import com.vipin.vidyavichar.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class QuestionRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private User studentA;
    private User studentB;

    @BeforeEach
    void setUp() {
        studentA = userRepository.save(new User("Asha", "asha@test.com", "hash", Role.STUDENT));
        studentB = userRepository.save(new User("Rohan", "rohan@test.com", "hash", Role.STUDENT));

        questionRepository.save(new Question("Q1", "Body 1", studentA));
        Question q2 = new Question("Q2", "Body 2", studentA);
        q2.setStatus(QuestionStatus.ANSWERED);
        questionRepository.save(q2);
        questionRepository.save(new Question("Q3", "Body 3", studentB));
    }

    @Test
    void findAllByAuthorId_returnsOnlyMatchingAuthorsQuestionsWithPaging() {
        Page<Question> page = questionRepository.findAllByAuthorId(
                studentA.getId(),
                PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "title"))
        );

        assertEquals(2, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertEquals("Q1", page.getContent().get(0).getTitle());
    }

    @Test
    void findAllByStatus_filtersCorrectly() {
        Page<Question> answered = questionRepository.findAllByStatus(
                QuestionStatus.ANSWERED,
                PageRequest.of(0, 10)
        );

        assertEquals(1, answered.getTotalElements());
        assertEquals("Q2", answered.getContent().get(0).getTitle());
    }

    @Test
    void findByIdWithAuthor_loadsAuthorEagerly() {
        Question saved = questionRepository.findAllByAuthorId(studentB.getId(), PageRequest.of(0, 1))
                .getContent().get(0);

        assertTrue(questionRepository.findByIdWithAuthor(saved.getId()).isPresent());
        assertEquals("Rohan", questionRepository.findByIdWithAuthor(saved.getId()).get().getAuthor().getName());
    }
}
