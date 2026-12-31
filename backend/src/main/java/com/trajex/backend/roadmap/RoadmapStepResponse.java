package com.trajex.backend.roadmap;

import java.time.Instant;
import java.util.List;

import com.trajex.backend.skill.Skill;

public record RoadmapStepResponse(

        Long stepId,

        Long roadmapId,

        Long skillId,

        String skillCode,

        String skillName,

        Integer stepOrder,

        String title,

        String description,

        String priority,

        String status,

        Integer estimatedDays,

        Instant startedAt,

        Instant completedAt,

        List<LearningResourceResponse> resources

) {

    // Ensure resources are never null
    // and prevent external modification
    public RoadmapStepResponse {

        resources = resources == null
                ? List.of()
                : List.copyOf(resources);
    }

    // Convert RoadmapStep entity into response DTO
    public static RoadmapStepResponse fromEntity(
            RoadmapStep step,
            List<LearningResourceResponse> resources) {

        Skill skill = step.getSkill();

        return new RoadmapStepResponse(
                step.getId(),
                step.getRoadmap().getId(),

                skill != null
                        ? skill.getId()
                        : null,

                skill != null
                        ? skill.getCode()
                        : null,

                skill != null
                        ? skill.getName()
                        : null,

                step.getStepOrder(),

                step.getTitle(),

                step.getDescription(),

                step.getPriority().name(),

                step.getStatus().name(),

                step.getEstimatedDays(),

                step.getStartedAt(),

                step.getCompletedAt(),

                resources
        );
    }
}