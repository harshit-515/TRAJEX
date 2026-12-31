package com.trajex.backend.progress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

import com.trajex.backend.roadmap.Roadmap;

public record RoadmapProgressResponse(

        Long roadmapId,

        Long jobRoleId,

        String jobRoleName,

        String roadmapTitle,

        String status,

        Integer totalSteps,

        Integer completedSteps,

        Integer inProgressSteps,

        Integer notStartedSteps,

        Integer remainingSteps,

        BigDecimal progressPercentage,

        BigDecimal initialReadiness,

        Integer estimatedDays,

        Instant createdAt,

        Instant updatedAt,

        Instant completedAt,

        String message

) {

    // Convert roadmap progress into response DTO
    public static RoadmapProgressResponse fromEntity(
            Roadmap roadmap,
            long completedStepCount,
            long inProgressStepCount,
            String message) {

        int totalSteps = roadmap.getTotalSteps();

        // Validate step counts
        if (totalSteps <= 0
                || completedStepCount < 0
                || inProgressStepCount < 0
                || completedStepCount > totalSteps
                || inProgressStepCount
                        > totalSteps - completedStepCount) {

            throw new IllegalStateException(
                    "Invalid roadmap progress counts"
            );
        }

        int completedSteps = Math.toIntExact(
                completedStepCount
        );

        int inProgressSteps = Math.toIntExact(
                inProgressStepCount
        );

        int remainingSteps =
                totalSteps - completedSteps;

        int notStartedSteps =
                remainingSteps - inProgressSteps;

        BigDecimal progressPercentage =
                calculateProgressPercentage(
                        completedSteps,
                        totalSteps
                );

        return new RoadmapProgressResponse(
                roadmap.getId(),

                roadmap.getAssessment()
                        .getJobRole()
                        .getId(),

                roadmap.getAssessment()
                        .getJobRole()
                        .getName(),

                roadmap.getTitle(),

                roadmap.getStatus().name(),

                totalSteps,

                completedSteps,

                inProgressSteps,

                notStartedSteps,

                remainingSteps,

                progressPercentage,

                roadmap.getInitialReadiness(),

                roadmap.getEstimatedDays(),

                roadmap.getCreatedAt(),

                roadmap.getUpdatedAt(),

                roadmap.getCompletedAt(),

                message
        );
    }

    // Calculate progress percentage
    private static BigDecimal calculateProgressPercentage(
            int completedSteps,
            int totalSteps) {

        return BigDecimal.valueOf(completedSteps)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(totalSteps),
                        2,
                        RoundingMode.HALF_UP
                );
    }
}