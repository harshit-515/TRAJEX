package com.trajex.backend.roadmap;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import com.trajex.backend.assessment.Assessment;
import com.trajex.backend.jobrole.JobRole;

public record RoadmapResponse(

        Long roadmapId,

        Long assessmentId,

        Long jobRoleId,

        String jobRoleCode,

        String jobRoleName,

        String title,

        String description,

        String status,

        Integer totalSteps,

        Integer completedSteps,

        Integer remainingSteps,

        BigDecimal progressPercentage,

        Integer estimatedDays,

        BigDecimal initialReadiness,

        Instant createdAt,

        Instant updatedAt,

        Instant completedAt,

        List<RoadmapStepResponse> steps,

        String message

) {

    // Ensure steps are never null
    // and prevent external modification
    public RoadmapResponse {

        steps = steps == null
                ? List.of()
                : List.copyOf(steps);
    }

    // Convert Roadmap entity into response DTO
    public static RoadmapResponse fromEntity(
            Roadmap roadmap,
            List<RoadmapStepResponse> steps,
            String message) {

        Assessment assessment = roadmap.getAssessment();

        JobRole jobRole = assessment.getJobRole();

        List<RoadmapStepResponse> roadmapSteps =
                steps == null ? List.of() : List.copyOf(steps);

        int totalSteps = roadmap.getTotalSteps();

        // Verify that all roadmap steps are supplied
        if (roadmapSteps.size() != totalSteps) {
            throw new IllegalStateException(
                    "Roadmap step count does not match total steps"
            );
        }

        // Calculate completed steps
        int completedSteps = Math.toIntExact(
                roadmapSteps.stream()
                        .filter(step ->
                                RoadmapStep.StepStatus.COMPLETED
                                        .name()
                                        .equals(step.status()))
                        .count()
        );

        // Calculate remaining steps
        int remainingSteps = totalSteps - completedSteps;

        // Calculate overall roadmap progress
        BigDecimal progressPercentage =
                calculateProgressPercentage(
                        completedSteps,
                        totalSteps
                );

        return new RoadmapResponse(
                roadmap.getId(),

                assessment.getId(),

                jobRole.getId(),

                jobRole.getCode(),

                jobRole.getName(),

                roadmap.getTitle(),

                roadmap.getDescription(),

                roadmap.getStatus().name(),

                totalSteps,

                completedSteps,

                remainingSteps,

                progressPercentage,

                roadmap.getEstimatedDays(),

                roadmap.getInitialReadiness(),

                roadmap.getCreatedAt(),

                roadmap.getUpdatedAt(),

                roadmap.getCompletedAt(),

                roadmapSteps,

                message
        );
    }

    // Calculate progress percentage
    // rounded to two decimal places
    private static BigDecimal calculateProgressPercentage(
            int completedSteps,
            int totalSteps) {

        if (totalSteps <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        return BigDecimal.valueOf(completedSteps)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(totalSteps),
                        2,
                        RoundingMode.HALF_UP
                );
    }
}