package com.trajex.backend.assessment;

import java.math.BigDecimal;

public record SkillResultResponse(

        Long skillId,

        String skillCode,

        String skillName,

        Integer totalQuestions,

        Integer correctAnswers,

        Integer incorrectAnswers,

        BigDecimal scorePercentage

) {
}