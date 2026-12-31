package com.trajex.backend.assessment;

import java.math.BigDecimal;
import java.time.Instant;

public record AssessmentHistoryResponse(

        Long assessmentId,

        Long jobRoleId,

        String jobRoleCode,

        String jobRoleName,

        Assessment.AssessmentStatus status,

        Integer totalQuestions,

        Integer correctAnswers,

        Integer incorrectAnswers,

        BigDecimal scorePercentage,

        Instant startedAt,

        Instant submittedAt

) {
}