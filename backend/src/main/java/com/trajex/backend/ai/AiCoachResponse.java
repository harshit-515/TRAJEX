package com.trajex.backend.ai;

import java.time.Instant;
import java.util.List;

public record AiCoachResponse(

        String reply,

        String jobRoleName,

        List<String> recommendations,

        List<String> suggestedQuestions,

        boolean personalized,

        Instant generatedAt

) {

    // Validate and normalize response fields
    public AiCoachResponse {

        if (reply == null || reply.isBlank()) {

            throw new IllegalArgumentException(
                    "AI response cannot be empty"
            );
        }

        reply = reply.strip();

        recommendations = recommendations == null
                ? List.of()
                : List.copyOf(recommendations);

        suggestedQuestions = suggestedQuestions == null
                ? List.of()
                : List.copyOf(suggestedQuestions);

        if (generatedAt == null) {
            generatedAt = Instant.now();
        }
    }

    // Prevent AI-generated content from appearing
    // in the default string representation
    @Override
    public String toString() {

        return "AiCoachResponse["
                + "reply=REDACTED, "
                + "recommendations=REDACTED, "
                + "suggestedQuestions=REDACTED, "
                + "personalized=" + personalized
                + ", generatedAt=" + generatedAt
                + "]";
    }
}