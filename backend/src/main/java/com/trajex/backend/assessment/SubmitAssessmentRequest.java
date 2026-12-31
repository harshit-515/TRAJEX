package com.trajex.backend.assessment;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record SubmitAssessmentRequest(

        @NotEmpty(message = "At least one answer is required")
        List<
                @NotNull(message = "Answer cannot be null")
                @Valid AssessmentAnswerRequest
        > answers

) {
}