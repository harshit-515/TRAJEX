package com.trajex.backend.assessment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentResultRepository
        extends JpaRepository<AssessmentResult, Long> {

    // Retrieve all skill-wise results for an assessment
    @EntityGraph(attributePaths = {
            "skill"
    })
    List<AssessmentResult> findByAssessment_IdOrderBySkill_IdAsc(
            Long assessmentId
    );

    // Retrieve result for a specific skill
    @EntityGraph(attributePaths = {
            "skill",
            "assessment"
    })
    Optional<AssessmentResult> findByAssessment_IdAndSkill_Id(
            Long assessmentId,
            Long skillId
    );

    // Check whether results exist for an assessment
    boolean existsByAssessment_Id(
            Long assessmentId
    );

    // Check whether a specific skill result exists
    boolean existsByAssessment_IdAndSkill_Id(
            Long assessmentId,
            Long skillId
    );

    // Count skill-wise results for an assessment
    long countByAssessment_Id(
            Long assessmentId
    );

    // Retrieve results belonging to a specific user
    @Query("""
            SELECT ar
            FROM AssessmentResult ar
            JOIN FETCH ar.assessment a
            JOIN FETCH a.jobRole
            JOIN FETCH ar.skill s
            WHERE a.id = :assessmentId
              AND a.user.id = :userId
            ORDER BY s.name ASC
            """)
    List<AssessmentResult> findResultsByAssessmentAndUser(
            @Param("assessmentId") Long assessmentId,
            @Param("userId") Long userId
    );

    // Retrieve skill results from lowest to highest score
    @Query("""
            SELECT ar
            FROM AssessmentResult ar
            JOIN FETCH ar.skill s
            WHERE ar.assessment.id = :assessmentId
            ORDER BY ar.scorePercentage ASC, s.name ASC
            """)
    List<AssessmentResult> findResultsOrderByScoreAsc(
            @Param("assessmentId") Long assessmentId
    );

    // Retrieve performance history for a particular skill
    @Query("""
            SELECT ar
            FROM AssessmentResult ar
            JOIN FETCH ar.assessment a
            JOIN FETCH a.jobRole
            JOIN FETCH ar.skill s
            WHERE a.user.id = :userId
              AND s.id = :skillId
              AND a.submittedAt IS NOT NULL
            ORDER BY a.submittedAt DESC, a.id DESC
            """)
    List<AssessmentResult> findSkillPerformanceHistory(
            @Param("userId") Long userId,
            @Param("skillId") Long skillId
    );

    // Retrieve skill performance history for a specific job role
    @Query("""
            SELECT ar
            FROM AssessmentResult ar
            JOIN FETCH ar.assessment a
            JOIN FETCH a.jobRole j
            JOIN FETCH ar.skill s
            WHERE a.user.id = :userId
              AND j.id = :jobRoleId
              AND s.id = :skillId
              AND a.submittedAt IS NOT NULL
            ORDER BY a.submittedAt DESC, a.id DESC
            """)
    List<AssessmentResult> findSkillHistoryByJobRole(
            @Param("userId") Long userId,
            @Param("jobRoleId") Long jobRoleId,
            @Param("skillId") Long skillId
    );
}