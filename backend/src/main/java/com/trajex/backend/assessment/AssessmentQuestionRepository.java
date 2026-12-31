package com.trajex.backend.assessment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentQuestionRepository
        extends JpaRepository<AssessmentQuestion, Long> {

    // Retrieve all assigned questions in display order
    @EntityGraph(attributePaths = {
            "question",
            "question.skill"
    })
    List<AssessmentQuestion>
            findByAssessment_IdOrderByQuestionOrderAsc(
                    Long assessmentId
            );

    // Find a specific question assigned to an assessment
    @EntityGraph(attributePaths = {
            "question",
            "question.skill",
            "assessment"
    })
    Optional<AssessmentQuestion>
            findByAssessment_IdAndQuestion_Id(
                    Long assessmentId,
                    Long questionId
            );

    // Find an assigned question using its assignment ID
    @EntityGraph(attributePaths = {
            "question",
            "question.skill",
            "assessment"
    })
    Optional<AssessmentQuestion>
            findByIdAndAssessment_Id(
                    Long assessmentQuestionId,
                    Long assessmentId
            );

    // Check whether a question belongs to an assessment
    boolean existsByAssessment_IdAndQuestion_Id(
            Long assessmentId,
            Long questionId
    );

    // Count questions assigned to an assessment
    long countByAssessment_Id(Long assessmentId);

    // Count assigned questions for a particular skill
    long countByAssessment_IdAndQuestion_Skill_Id(
            Long assessmentId,
            Long skillId
    );

    // Retrieve question IDs in display order
    @Query("""
            SELECT aq.question.id
            FROM AssessmentQuestion aq
            WHERE aq.assessment.id = :assessmentId
            ORDER BY aq.questionOrder ASC
            """)
    List<Long> findQuestionIdsByAssessmentId(
            @Param("assessmentId") Long assessmentId
    );

    // Retrieve assigned questions belonging to a specific user
    @Query("""
            SELECT aq
            FROM AssessmentQuestion aq
            JOIN FETCH aq.assessment a
            JOIN FETCH aq.question q
            JOIN FETCH q.skill
            WHERE a.id = :assessmentId
              AND a.user.id = :userId
            ORDER BY aq.questionOrder ASC
            """)
    List<AssessmentQuestion> findQuestionsByAssessmentAndUser(
            @Param("assessmentId") Long assessmentId,
            @Param("userId") Long userId
    );
}