package com.trajex.backend.assessment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AssessmentResultResponse(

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

        Instant submittedAt,

        List<SkillResultResponse> skillResults,

        String message

) {

    public AssessmentResultResponse {
        skillResults = List.copyOf(skillResults);
    }
}