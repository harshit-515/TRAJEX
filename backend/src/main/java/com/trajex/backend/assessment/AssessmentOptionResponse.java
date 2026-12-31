package com.trajex.backend.assessment;

public record AssessmentOptionResponse(

        Long optionId,

        String optionText,

        Integer optionOrder

) {
}