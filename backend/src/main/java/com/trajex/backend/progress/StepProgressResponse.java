package com.trajex.backend.progress;

import java.time.Instant;

import com.trajex.backend.roadmap.RoadmapStep;
import com.trajex.backend.skill.Skill;

public record StepProgressResponse(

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

        boolean completed,

        boolean inProgress,

        Instant startedAt,

        Instant completedAt,

        Instant updatedAt,

        String message

) {

    // Convert RoadmapStep entity into response DTO
    public static StepProgressResponse fromEntity(
            RoadmapStep step,
            String message) {

        Skill skill = step.getSkill();

        return new StepProgressResponse(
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

                step.isCompleted(),

                step.isInProgress(),

                step.getStartedAt(),

                step.getCompletedAt(),

                step.getUpdatedAt(),

                message
        );
    }
}