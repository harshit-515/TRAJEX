package com.trajex.backend.skillgap;

import java.math.BigDecimal;

public record SkillGapResponse(

        Long skillId,

        String skillCode,

        String skillName,

        Integer requiredScore,

        BigDecimal achievedScore,

        BigDecimal gapScore,

        String status,

        String priority

) {
}