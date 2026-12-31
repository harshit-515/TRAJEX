package com.trajex.backend.assessment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssessmentAnswerRequest(

        @NotNull(message = "Assessment question ID is required")
        @Positive(message = "Assessment question ID must be positive")
        Long assessmentQuestionId,

        @NotNull(message = "Selected option ID is required")
        @Positive(message = "Selected option ID must be positive")
        Long selectedOptionId

) {
}