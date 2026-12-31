package com.trajex.backend.assessment;

import java.util.List;

public record AssessmentQuestionResponse(

        Long assessmentQuestionId,

        Long questionId,

        Integer questionOrder,

        Long skillId,

        String skillName,

        String questionText,

        Question.Difficulty difficulty,

        List<AssessmentOptionResponse> options

) {

    public AssessmentQuestionResponse {
        options = List.copyOf(options);
    }
}