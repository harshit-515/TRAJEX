package com.trajex.backend.assessment;

import java.time.Instant;

public record StartAssessmentResponse(

        Long assessmentId,

        Long jobRoleId,

        String jobRoleCode,

        String jobRoleName,

        Assessment.AssessmentStatus status,

        Integer totalQuestions,

        Instant startedAt,

        String message

) {
}