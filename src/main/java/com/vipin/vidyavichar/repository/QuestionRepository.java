package com.vipin.vidyavichar.repository;

import com.vipin.vidyavichar.entity.Question;
import com.vipin.vidyavichar.entity.QuestionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    // EntityGraph fetches the ManyToOne author in the same SQL join, avoiding N+1 queries
    // while keeping database-level pagination safe (unlike joining a OneToMany collection).
    @EntityGraph(attributePaths = "author")
    Page<Question> findAllByAuthorId(Long authorId, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Question> findAllByAuthorIdAndStatus(Long authorId, QuestionStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Question> findAllByStatus(QuestionStatus status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "author")
    Page<Question> findAll(Pageable pageable);

    @Query("SELECT q FROM Question q JOIN FETCH q.author WHERE q.id = :id")
    Optional<Question> findByIdWithAuthor(@Param("id") Long id);
}
