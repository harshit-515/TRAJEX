package com.trajex.backend.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiCoachRequest(

        @NotBlank(message = "Message is required")
        @Size(
                max = 2000,
                message = "Message must not exceed 2000 characters"
        )
        String message

) {

    // Remove unnecessary leading and trailing whitespace
    public AiCoachRequest {

        if (message != null) {
            message = message.strip();
        }
    }

    // Prevent user messages from appearing in logs
    @Override
    public String toString() {

        return "AiCoachRequest[message=REDACTED]";
    }
}