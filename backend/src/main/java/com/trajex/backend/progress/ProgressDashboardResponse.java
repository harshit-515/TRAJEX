package com.trajex.backend.progress;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProgressDashboardResponse(

        Long userId,

        String fullName,

        Long jobRoleId,

        String jobRoleName,

        Long totalRoadmaps,

        Long activeRoadmaps,

        Long completedRoadmaps,

        Long archivedRoadmaps,

        Integer totalSteps,

        Integer completedSteps,

        Integer inProgressSteps,

        Integer notStartedSteps,

        Integer remainingSteps,

        BigDecimal progressPercentage,

        BigDecimal initialReadiness,

        Integer totalEstimatedDays,

        Integer remainingEstimatedDays,

        RoadmapProgressResponse currentRoadmap,

        StepProgressResponse currentStep,

        StepProgressResponse nextStep,

        List<StepProgressResponse> steps,

        Instant lastActivityAt,

        String message

) {

    // Ensure steps are never null
    // and prevent external modification
    public ProgressDashboardResponse {

        steps = steps == null
                ? List.of()
                : List.copyOf(steps);
    }
}