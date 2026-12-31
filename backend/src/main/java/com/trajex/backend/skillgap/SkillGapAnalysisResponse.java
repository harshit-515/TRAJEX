package com.trajex.backend.skillgap;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SkillGapAnalysisResponse(

        Long assessmentId,

        Long jobRoleId,

        String jobRoleCode,

        String jobRoleName,

        Integer totalSkills,

        Integer strongSkills,

        Integer improvementNeededSkills,

        Integer weakSkills,

        BigDecimal overallAssessmentScore,

        BigDecimal jobReadinessPercentage,

        String readinessLevel,

        List<SkillGapResponse> skillGaps,

        Instant assessedAt,

        String message

) {

    public SkillGapAnalysisResponse {
        skillGaps = List.copyOf(skillGaps);
    }
}