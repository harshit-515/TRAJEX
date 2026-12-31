package com.trajex.backend.ai;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ai")
public class AiCoachController {

    // ==================================================
    // Dependencies
    // ==================================================

    private final AiCoachService aiCoachService;

    private final AiRateLimitService aiRateLimitService;

    // ==================================================
    // Constructor injection
    // ==================================================

    public AiCoachController(
            AiCoachService aiCoachService,
            AiRateLimitService aiRateLimitService) {

        this.aiCoachService = aiCoachService;

        this.aiRateLimitService = aiRateLimitService;
    }

    // ==================================================
    // 1. Ask personalized AI coach
    // POST /api/ai/coach
    // ==================================================

    @PostMapping("/coach")
    public ResponseEntity<AiCoachResponse> askCoach(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AiCoachRequest request) {

        // Extract authenticated user ID

        Long userId = extractUserId(jwt);

        // Check and consume request allowance

        aiRateLimitService.checkRateLimit(
                userId
        );

        // Generate personalized AI response

        AiCoachResponse response =
                aiCoachService.askCoach(
                        userId,
                        request
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ==================================================
    // 2. Extract authenticated user ID from JWT
    // ==================================================

    private Long extractUserId(Jwt jwt) {

        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        try {

            Long userId = Long.valueOf(
                    jwt.getSubject()
            );

            if (userId <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid authentication token"
                );
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authentication token"
            );
        }
    }
}