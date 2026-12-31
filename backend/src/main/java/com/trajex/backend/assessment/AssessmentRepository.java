package com.trajex.backend.assessment;

import java.util.List;
import java.util.Optional;

import com.trajex.backend.assessment.Assessment.AssessmentStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentRepository
        extends JpaRepository<Assessment, Long> {

    // Find an assessment belonging to a specific user
    @EntityGraph(attributePaths = {"jobRole"})
    Optional<Assessment> findByIdAndUser_Id(
            Long assessmentId,
            Long userId
    );

    // Find assessment history of a user
    @EntityGraph(attributePaths = {"jobRole"})
    List<Assessment> findByUser_IdOrderByStartedAtDescIdDesc(
            Long userId
    );

    // Find assessments by user and status
    @EntityGraph(attributePaths = {"jobRole"})
    List<Assessment> findByUser_IdAndStatusOrderByStartedAtDescIdDesc(
            Long userId,
            AssessmentStatus status
    );

    // Find the latest assessment for a specific job role and status
    @EntityGraph(attributePaths = {"jobRole"})
    Optional<Assessment>
            findFirstByUser_IdAndJobRole_IdAndStatusOrderByStartedAtDescIdDesc(
                    Long userId,
                    Long jobRoleId,
                    AssessmentStatus status
            );

    // Find the latest submitted assessment for a job role
    @EntityGraph(attributePaths = {"jobRole"})
    Optional<Assessment>
            findFirstByUser_IdAndJobRole_IdAndStatusOrderBySubmittedAtDescIdDesc(
                    Long userId,
                    Long jobRoleId,
                    AssessmentStatus status
            );

    // Check whether an assessment exists for a user and job role
    boolean existsByUser_IdAndJobRole_IdAndStatus(
            Long userId,
            Long jobRoleId,
            AssessmentStatus status
    );

    // Count all assessments taken by a user
    long countByUser_Id(Long userId);

    // Count assessments by status
    long countByUser_IdAndStatus(
            Long userId,
            AssessmentStatus status
    );

    // Find assessments for a specific user and job role
    @Query("""
            SELECT a
            FROM Assessment a
            JOIN FETCH a.jobRole
            WHERE a.user.id = :userId
              AND a.jobRole.id = :jobRoleId
            ORDER BY a.startedAt DESC, a.id DESC
            """)
    List<Assessment> findAssessmentHistoryByJobRole(
            @Param("userId") Long userId,
            @Param("jobRoleId") Long jobRoleId
    );
}