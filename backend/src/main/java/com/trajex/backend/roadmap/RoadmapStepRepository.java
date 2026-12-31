package com.trajex.backend.roadmap;

import java.util.List;
import java.util.Optional;

import com.trajex.backend.roadmap.RoadmapStep.StepStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapStepRepository
        extends JpaRepository<RoadmapStep, Long> {

    // Retrieve all steps in their correct learning order
    @EntityGraph(attributePaths = {
            "skill"
    })
    List<RoadmapStep> findByRoadmap_IdOrderByStepOrderAsc(
            Long roadmapId
    );

    // Retrieve a specific step belonging to a roadmap
    @EntityGraph(attributePaths = {
            "roadmap",
            "skill"
    })
    Optional<RoadmapStep> findByIdAndRoadmap_Id(
            Long stepId,
            Long roadmapId
    );

    // Retrieve a step by its position
    @EntityGraph(attributePaths = {
            "skill"
    })
    Optional<RoadmapStep> findByRoadmap_IdAndStepOrder(
            Long roadmapId,
            Integer stepOrder
    );

    // Retrieve steps by completion status
    @EntityGraph(attributePaths = {
            "skill"
    })
    List<RoadmapStep>
            findByRoadmap_IdAndStatusOrderByStepOrderAsc(
                    Long roadmapId,
                    StepStatus status
            );

    // Retrieve the first step with a specific status
    @EntityGraph(attributePaths = {
            "skill"
    })
    Optional<RoadmapStep>
            findFirstByRoadmap_IdAndStatusOrderByStepOrderAsc(
                    Long roadmapId,
                    StepStatus status
            );

    // Find a roadmap step by skill
    @EntityGraph(attributePaths = {
            "skill"
    })
    Optional<RoadmapStep> findByRoadmap_IdAndSkill_Id(
            Long roadmapId,
            Long skillId
    );

    // Check whether a skill already exists in a roadmap
    boolean existsByRoadmap_IdAndSkill_Id(
            Long roadmapId,
            Long skillId
    );

    // Count all steps in a roadmap
    long countByRoadmap_Id(
            Long roadmapId
    );

    // Count steps by completion status
    long countByRoadmap_IdAndStatus(
            Long roadmapId,
            StepStatus status
    );

    // Retrieve a step belonging to an authenticated user
    @Query("""
            SELECT rs
            FROM RoadmapStep rs
            JOIN FETCH rs.roadmap r
            JOIN FETCH r.assessment a
            JOIN FETCH a.jobRole
            LEFT JOIN FETCH rs.skill
            WHERE rs.id = :stepId
              AND a.user.id = :userId
            """)
    Optional<RoadmapStep> findStepByIdAndUserId(
            @Param("stepId") Long stepId,
            @Param("userId") Long userId
    );

    // Retrieve all roadmap steps belonging to a user
    @Query("""
            SELECT rs
            FROM RoadmapStep rs
            JOIN FETCH rs.roadmap r
            JOIN FETCH r.assessment a
            LEFT JOIN FETCH rs.skill
            WHERE r.id = :roadmapId
              AND a.user.id = :userId
            ORDER BY rs.stepOrder ASC
            """)
    List<RoadmapStep> findStepsByRoadmapAndUser(
            @Param("roadmapId") Long roadmapId,
            @Param("userId") Long userId
    );

    // Calculate total estimated learning days
    @Query("""
            SELECT COALESCE(SUM(rs.estimatedDays), 0)
            FROM RoadmapStep rs
            WHERE rs.roadmap.id = :roadmapId
            """)
    Long calculateTotalEstimatedDays(
            @Param("roadmapId") Long roadmapId
    );

    // Check for unfinished previous learning steps
    @Query("""
            SELECT COUNT(rs)
            FROM RoadmapStep rs
            WHERE rs.roadmap.id = :roadmapId
              AND rs.stepOrder < :stepOrder
              AND rs.status <> :completedStatus
            """)
    long countIncompletePreviousSteps(
            @Param("roadmapId") Long roadmapId,
            @Param("stepOrder") Integer stepOrder,
            @Param("completedStatus") StepStatus completedStatus
    );
}