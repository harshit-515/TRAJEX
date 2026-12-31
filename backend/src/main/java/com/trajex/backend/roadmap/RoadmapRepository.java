package com.trajex.backend.roadmap;

import java.util.List;
import java.util.Optional;

import com.trajex.backend.roadmap.Roadmap.RoadmapStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapRepository
        extends JpaRepository<Roadmap, Long> {

    // Find roadmap by assessment ID
    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.jobRole"
    })
    Optional<Roadmap> findByAssessment_Id(
            Long assessmentId
    );

    // Check whether roadmap already exists
    boolean existsByAssessment_Id(
            Long assessmentId
    );

    // Find roadmap belonging to a specific user
    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.jobRole"
    })
    Optional<Roadmap> findByIdAndAssessment_User_Id(
            Long roadmapId,
            Long userId
    );

    // Find latest roadmap by user and status
    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.jobRole"
    })
    Optional<Roadmap>
            findFirstByAssessment_User_IdAndStatusOrderByCreatedAtDescIdDesc(
                    Long userId,
                    RoadmapStatus status
            );

    // Find latest roadmap for a specific job role
    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.jobRole"
    })
    Optional<Roadmap>
            findFirstByAssessment_User_IdAndAssessment_JobRole_IdAndStatusOrderByCreatedAtDescIdDesc(
                    Long userId,
                    Long jobRoleId,
                    RoadmapStatus status
            );

    // Retrieve complete roadmap history
    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.jobRole"
    })
    List<Roadmap>
            findByAssessment_User_IdOrderByCreatedAtDescIdDesc(
                    Long userId
            );

    // Retrieve roadmaps by user and status
    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.jobRole"
    })
    List<Roadmap>
            findByAssessment_User_IdAndStatusOrderByCreatedAtDescIdDesc(
                    Long userId,
                    RoadmapStatus status
            );

    // Count total roadmaps for a user
    long countByAssessment_User_Id(
            Long userId
    );

    // Count roadmaps by status
    long countByAssessment_User_IdAndStatus(
            Long userId,
            RoadmapStatus status
    );

    // Retrieve roadmap by assessment and user
    @Query("""
            SELECT r
            FROM Roadmap r
            JOIN FETCH r.assessment a
            JOIN FETCH a.jobRole
            WHERE a.id = :assessmentId
              AND a.user.id = :userId
            """)
    Optional<Roadmap> findByAssessmentAndUser(
            @Param("assessmentId") Long assessmentId,
            @Param("userId") Long userId
    );
}