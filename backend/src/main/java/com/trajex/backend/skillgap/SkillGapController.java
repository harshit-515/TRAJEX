package com.trajex.backend.skillgap;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/skill-gaps")
public class SkillGapController {

    private final SkillGapService skillGapService;

    public SkillGapController(
            SkillGapService skillGapService) {

        this.skillGapService = skillGapService;
    }

    // ==========================================
    // 1. GET LATEST SKILL GAP ANALYSIS
    // ==========================================

    @GetMapping("/latest")
    public ResponseEntity<SkillGapAnalysisResponse>
            getLatestSkillGapAnalysis(
                    @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        SkillGapAnalysisResponse response =
                skillGapService.getLatestSkillGapAnalysis(
                        userId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 2. GET SKILL GAP ANALYSIS BY ASSESSMENT ID
    // ==========================================

    @GetMapping("/assessment/{assessmentId}")
    public ResponseEntity<SkillGapAnalysisResponse>
            getSkillGapAnalysis(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("assessmentId") Long assessmentId) {

        Long userId = getAuthenticatedUserId(jwt);

        if (assessmentId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Assessment ID must be positive"
            );
        }

        SkillGapAnalysisResponse response =
                skillGapService.getSkillGapAnalysis(
                        userId,
                        assessmentId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 3. EXTRACT AUTHENTICATED USER ID
    // ==========================================

    private Long getAuthenticatedUserId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        try {

            Long userId = Long.valueOf(jwt.getSubject());

            if (userId <= 0) {
                throw new NumberFormatException();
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