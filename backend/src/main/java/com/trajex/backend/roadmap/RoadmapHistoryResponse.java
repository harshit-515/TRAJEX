package com.trajex.backend.roadmap;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

import com.trajex.backend.assessment.Assessment;
import com.trajex.backend.jobrole.JobRole;

public record RoadmapHistoryResponse(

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

        Instant completedAt

) {

    // Convert Roadmap entity into history response DTO
    public static RoadmapHistoryResponse fromEntity(
            Roadmap roadmap,
            long completedStepCount) {

        Assessment assessment = roadmap.getAssessment();

        JobRole jobRole = assessment.getJobRole();

        int totalSteps = roadmap.getTotalSteps();

        // Validate completed step count
        if (completedStepCount < 0
                || completedStepCount > totalSteps) {

            throw new IllegalStateException(
                    "Invalid completed roadmap step count"
            );
        }

        int completedSteps = Math.toIntExact(
                completedStepCount
        );

        // Calculate remaining steps
        int remainingSteps = totalSteps - completedSteps;

        // Calculate overall progress
        BigDecimal progressPercentage =
                calculateProgressPercentage(
                        completedSteps,
                        totalSteps
                );

        return new RoadmapHistoryResponse(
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

                roadmap.getCompletedAt()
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