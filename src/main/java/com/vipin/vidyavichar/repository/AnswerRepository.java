package com.vipin.vidyavichar.repository;

import com.vipin.vidyavichar.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AnswerRepository extends JpaRepository<Answer, Long> {

    // JOIN FETCH loads each teacher in a single query instead of issuing one SELECT per answer.
    @Query("SELECT a FROM Answer a JOIN FETCH a.teacher WHERE a.question.id = :questionId ORDER BY a.createdAt ASC")
    List<Answer> findAllByQuestionIdWithTeacher(@Param("questionId") Long questionId);

    long countByQuestionId(Long questionId);

    @Query("SELECT a.question.id, COUNT(a) FROM Answer a WHERE a.question.id IN :questionIds GROUP BY a.question.id")
    List<Object[]> countByQuestionIds(@Param("questionIds") Collection<Long> questionIds);
}
