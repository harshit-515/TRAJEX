package com.trajex.backend.progress;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.trajex.backend.roadmap.Roadmap;
import com.trajex.backend.roadmap.RoadmapStep;

public interface ProgressRepository
        extends Repository<Roadmap, Long> {

    // ==================================================
    // 1. Retrieve roadmap with ownership verification
    // ==================================================

    @Query("""
            SELECT r
            FROM Roadmap r
            JOIN FETCH r.assessment a
            JOIN FETCH a.jobRole
            WHERE r.id = :roadmapId
            AND a.user.id = :userId
            """)
    Optional<Roadmap> findOwnedRoadmap(
            @Param("roadmapId") Long roadmapId,
            @Param("userId") Long userId
    );

    // ==================================================
    // 2. Lock roadmap during progress updates
    // ==================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM Roadmap r
            WHERE r.id = :roadmapId
            AND r.assessment.user.id = :userId
            """)
    Optional<Roadmap> findRoadmapForUpdate(
            @Param("roadmapId") Long roadmapId,
            @Param("userId") Long userId
    );

    // ==================================================
    // 3. Retrieve roadmap step with ownership verification
    // ==================================================

    @Query("""
            SELECT rs
            FROM RoadmapStep rs
            JOIN FETCH rs.roadmap r
            JOIN FETCH r.assessment a
            LEFT JOIN FETCH rs.skill
            WHERE rs.id = :stepId
            AND a.user.id = :userId
            """)
    Optional<RoadmapStep> findOwnedStep(
            @Param("stepId") Long stepId,
            @Param("userId") Long userId
    );

    // ==================================================
    // 4. Retrieve roadmap ID using step ID
    // ==================================================

    @Query("""
            SELECT rs.roadmap.id
            FROM RoadmapStep rs
            WHERE rs.id = :stepId
            AND rs.roadmap.assessment.user.id = :userId
            """)
    Optional<Long> findOwnedRoadmapIdByStepId(
            @Param("stepId") Long stepId,
            @Param("userId") Long userId
    );

    // ==================================================
    // 5. Retrieve all roadmap steps in sequence
    // ==================================================

    @Query("""
            SELECT rs
            FROM RoadmapStep rs
            JOIN FETCH rs.roadmap r
            LEFT JOIN FETCH rs.skill
            WHERE r.id = :roadmapId
            AND r.assessment.user.id = :userId
            ORDER BY rs.stepOrder ASC
            """)
    List<RoadmapStep> findAllStepsByRoadmapAndUser(
            @Param("roadmapId") Long roadmapId,
            @Param("userId") Long userId
    );

    // ==================================================
    // 6. Count steps by status
    // ==================================================

    @Query("""
            SELECT COUNT(rs)
            FROM RoadmapStep rs
            WHERE rs.roadmap.id = :roadmapId
            AND rs.status = :status
            """)
    long countStepsByStatus(
            @Param("roadmapId") Long roadmapId,
            @Param("status") RoadmapStep.StepStatus status
    );

    // ==================================================
    // 7. Count total roadmap steps
    // ==================================================

    @Query("""
            SELECT COUNT(rs)
            FROM RoadmapStep rs
            WHERE rs.roadmap.id = :roadmapId
            """)
    long countTotalSteps(
            @Param("roadmapId") Long roadmapId
    );

    // ==================================================
    // 8. Count incomplete previous steps
    // ==================================================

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
            @Param("completedStatus")
            RoadmapStep.StepStatus completedStatus
    );

    // ==================================================
    // 9. Retrieve steps by status
    // ==================================================

    @Query("""
            SELECT rs
            FROM RoadmapStep rs
            JOIN FETCH rs.roadmap r
            LEFT JOIN FETCH rs.skill
            WHERE r.id = :roadmapId
            AND rs.status = :status
            ORDER BY rs.stepOrder ASC
            """)
    List<RoadmapStep> findStepsByStatus(
            @Param("roadmapId") Long roadmapId,
            @Param("status") RoadmapStep.StepStatus status
    );

    // ==================================================
    // 10. Calculate remaining estimated learning days
    // ==================================================

    @Query("""
            SELECT COALESCE(SUM(rs.estimatedDays), 0L)
            FROM RoadmapStep rs
            WHERE rs.roadmap.id = :roadmapId
            AND rs.status <> :completedStatus
            """)
    Long calculateRemainingEstimatedDays(
            @Param("roadmapId") Long roadmapId,
            @Param("completedStatus")
            RoadmapStep.StepStatus completedStatus
    );

    // ==================================================
    // 11. Retrieve latest learning activity
    // ==================================================

    @Query("""
            SELECT MAX(rs.updatedAt)
            FROM RoadmapStep rs
            WHERE rs.roadmap.id = :roadmapId
            AND rs.startedAt IS NOT NULL
            """)
    Optional<Instant> findLastActivityAt(
            @Param("roadmapId") Long roadmapId
    );

    // ==================================================
    // 12. Count all user roadmaps
    // ==================================================

    @Query("""
            SELECT COUNT(r)
            FROM Roadmap r
            WHERE r.assessment.user.id = :userId
            """)
    long countUserRoadmaps(
            @Param("userId") Long userId
    );

    // ==================================================
    // 13. Count user roadmaps by status
    // ==================================================

    @Query("""
            SELECT COUNT(r)
            FROM Roadmap r
            WHERE r.assessment.user.id = :userId
            AND r.status = :status
            """)
    long countUserRoadmapsByStatus(
            @Param("userId") Long userId,
            @Param("status") Roadmap.RoadmapStatus status
    );
}