package com.trajex.backend.assessment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentAnswerRepository
        extends JpaRepository<AssessmentAnswer, Long> {

    // Find an answer for a specific assigned question
    @EntityGraph(attributePaths = {
            "assessmentQuestion",
            "assessmentQuestion.question",
            "selectedOption"
    })
    Optional<AssessmentAnswer> findByAssessmentQuestion_Id(
            Long assessmentQuestionId
    );

    // Check whether a question has already been answered
    boolean existsByAssessmentQuestion_Id(
            Long assessmentQuestionId
    );

    // Count submitted answers for an assessment
    long countByAssessmentQuestion_Assessment_Id(
            Long assessmentId
    );

    // Count correct answers for an assessment
    long countByAssessmentQuestion_Assessment_IdAndCorrectTrue(
            Long assessmentId
    );

    // Retrieve all submitted answers in question order
    @Query("""
            SELECT aa
            FROM AssessmentAnswer aa
            JOIN FETCH aa.assessmentQuestion aq
            JOIN FETCH aq.question q
            JOIN FETCH q.skill
            JOIN FETCH aa.selectedOption
            WHERE aq.assessment.id = :assessmentId
            ORDER BY aq.questionOrder ASC
            """)
    List<AssessmentAnswer> findAnswersByAssessmentId(
            @Param("assessmentId") Long assessmentId
    );

    // Retrieve answers belonging to a specific user
    @Query("""
            SELECT aa
            FROM AssessmentAnswer aa
            JOIN FETCH aa.assessmentQuestion aq
            JOIN FETCH aq.assessment a
            JOIN FETCH aq.question q
            JOIN FETCH q.skill
            JOIN FETCH aa.selectedOption
            WHERE a.id = :assessmentId
              AND a.user.id = :userId
            ORDER BY aq.questionOrder ASC
            """)
    List<AssessmentAnswer> findAnswersByAssessmentAndUser(
            @Param("assessmentId") Long assessmentId,
            @Param("userId") Long userId
    );

    // Count submitted answers for a specific skill
    @Query("""
            SELECT COUNT(aa)
            FROM AssessmentAnswer aa
            JOIN aa.assessmentQuestion aq
            JOIN aq.question q
            WHERE aq.assessment.id = :assessmentId
              AND q.skill.id = :skillId
            """)
    long countAnswersByAssessmentAndSkill(
            @Param("assessmentId") Long assessmentId,
            @Param("skillId") Long skillId
    );

    // Count correct answers for a specific skill
    @Query("""
            SELECT COUNT(aa)
            FROM AssessmentAnswer aa
            JOIN aa.assessmentQuestion aq
            JOIN aq.question q
            WHERE aq.assessment.id = :assessmentId
              AND q.skill.id = :skillId
              AND aa.correct = true
            """)
    long countCorrectAnswersByAssessmentAndSkill(
            @Param("assessmentId") Long assessmentId,
            @Param("skillId") Long skillId
    );
}