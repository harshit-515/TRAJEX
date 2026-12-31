package com.trajex.backend.roadmap;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LearningResourceRepository
        extends JpaRepository<LearningResource, Long> {

    // ==================================================
    // Fetch all active learning resources
    // ==================================================

    List<LearningResource>
        findByActiveTrueOrderByDisplayOrderAscIdAsc();

    // ==================================================
    // Fetch active resources for a specific skill
    // ==================================================

    List<LearningResource>
        findBySkill_IdAndActiveTrueOrderByDisplayOrderAscIdAsc(
                Long skillId
        );

    // ==================================================
    // Fetch active and free resources for a skill
    // ==================================================

    List<LearningResource>
        findBySkill_IdAndActiveTrueAndFreeTrueOrderByDisplayOrderAscIdAsc(
                Long skillId
        );

    // ==================================================
    // Fetch resources by difficulty
    // ==================================================

    List<LearningResource>
        findBySkill_IdAndDifficultyAndActiveTrueOrderByDisplayOrderAscIdAsc(
                Long skillId,
                LearningResource.Difficulty difficulty
        );

    // ==================================================
    // Fetch resources by resource type
    // ==================================================

    List<LearningResource>
        findBySkill_IdAndResourceTypeAndActiveTrueOrderByDisplayOrderAscIdAsc(
                Long skillId,
                LearningResource.ResourceType resourceType
        );

    // ==================================================
    // Find an active resource by ID
    // ==================================================

    Optional<LearningResource> findByIdAndActiveTrue(
            Long resourceId
    );

    // ==================================================
    // Check whether a resource already exists
    // ==================================================

    boolean existsBySkill_IdAndUrl(
            Long skillId,
            String url
    );

    // ==================================================
    // Check whether a skill has active resources
    // ==================================================

    boolean existsBySkill_IdAndActiveTrue(
            Long skillId
    );

    // ==================================================
    // Count active resources for a skill
    // ==================================================

    long countBySkill_IdAndActiveTrue(
            Long skillId
    );

    // ==================================================
    // Count all active learning resources
    // ==================================================

    long countByActiveTrue();

    // ==================================================
    // Fetch active resources for multiple skills
    // in a single database query
    // ==================================================

    @Query("""
            SELECT lr
            FROM LearningResource lr
            JOIN FETCH lr.skill s
            WHERE s.id IN :skillIds
              AND lr.active = true
            ORDER BY s.id ASC,
                     lr.displayOrder ASC,
                     lr.id ASC
            """)
    List<LearningResource> findActiveResourcesBySkillIds(
            @Param("skillIds") Collection<Long> skillIds
    );

    // ==================================================
    // Fetch free and active resources for multiple skills
    // ==================================================

    @Query("""
            SELECT lr
            FROM LearningResource lr
            JOIN FETCH lr.skill s
            WHERE s.id IN :skillIds
              AND lr.active = true
              AND lr.free = true
            ORDER BY s.id ASC,
                     lr.displayOrder ASC,
                     lr.id ASC
            """)
    List<LearningResource> findFreeResourcesBySkillIds(
            @Param("skillIds") Collection<Long> skillIds
    );
}