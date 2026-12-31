package com.trajex.backend.assessment;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionOptionRepository
        extends JpaRepository<QuestionOption, Long> {

    List<QuestionOption> findByQuestion_IdOrderByOptionOrderAsc(
            Long questionId
    );

    Optional<QuestionOption> findByQuestion_IdAndCorrectTrue(
            Long questionId
    );

    Optional<QuestionOption> findByIdAndQuestion_Id(
            Long optionId,
            Long questionId
    );

    boolean existsByIdAndQuestion_Id(
            Long optionId,
            Long questionId
    );

    long countByQuestion_Id(Long questionId);

    long countByQuestion_IdAndCorrectTrue(Long questionId);

    @Query("""
            SELECT o
            FROM QuestionOption o
            JOIN FETCH o.question q
            WHERE q.id IN :questionIds
            ORDER BY q.id ASC, o.optionOrder ASC
            """)
    List<QuestionOption> findAllByQuestionIds(
            @Param("questionIds") Collection<Long> questionIds
    );

    @Query("""
            SELECT o
            FROM QuestionOption o
            JOIN FETCH o.question q
            WHERE q.id IN :questionIds
              AND o.correct = true
            ORDER BY q.id ASC
            """)
    List<QuestionOption> findCorrectOptionsByQuestionIds(
            @Param("questionIds") Collection<Long> questionIds
    );
}