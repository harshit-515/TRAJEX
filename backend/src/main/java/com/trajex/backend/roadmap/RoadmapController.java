package com.trajex.backend.roadmap;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/roadmaps")
public class RoadmapController {

    private final RoadmapService roadmapService;

    public RoadmapController(RoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    // ==================================================
    // 1. Generate personalized roadmap
    // POST /api/roadmaps/generate
    // ==================================================

    @PostMapping("/generate")
    public ResponseEntity<RoadmapResponse> generateRoadmap(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = extractUserId(jwt);

        RoadmapResponse response =
                roadmapService.generateRoadmap(userId);

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 2. Retrieve current active roadmap
    // GET /api/roadmaps/current
    // ==================================================

    @GetMapping("/current")
    public ResponseEntity<RoadmapResponse> getCurrentRoadmap(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = extractUserId(jwt);

        RoadmapResponse response =
                roadmapService.getCurrentRoadmap(userId);

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 3. Retrieve roadmap by ID
    // GET /api/roadmaps/{roadmapId}
    // ==================================================

    @GetMapping("/{roadmapId}")
    public ResponseEntity<RoadmapResponse> getRoadmapById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("roadmapId") Long roadmapId) {

        Long userId = extractUserId(jwt);

        RoadmapResponse response =
                roadmapService.getRoadmapById(
                        userId,
                        roadmapId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 4. Retrieve all roadmap steps
    // GET /api/roadmaps/{roadmapId}/steps
    // ==================================================

    @GetMapping("/{roadmapId}/steps")
    public ResponseEntity<List<RoadmapStepResponse>>
            getRoadmapSteps(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("roadmapId") Long roadmapId) {

        Long userId = extractUserId(jwt);

        List<RoadmapStepResponse> response =
                roadmapService.getRoadmapSteps(
                        userId,
                        roadmapId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 5. Retrieve roadmap history
    // GET /api/roadmaps/history
    // ==================================================

    @GetMapping("/history")
    public ResponseEntity<List<RoadmapHistoryResponse>>
            getRoadmapHistory(
                    @AuthenticationPrincipal Jwt jwt) {

        Long userId = extractUserId(jwt);

        List<RoadmapHistoryResponse> response =
                roadmapService.getRoadmapHistory(
                        userId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 6. Retrieve learning resources for a step
    // GET /api/roadmaps/steps/{stepId}/resources
    // ==================================================

    @GetMapping("/steps/{stepId}/resources")
    public ResponseEntity<List<LearningResourceResponse>>
            getStepResources(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("stepId") Long stepId) {

        Long userId = extractUserId(jwt);

        List<LearningResourceResponse> response =
                roadmapService.getStepResources(
                        userId,
                        stepId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // Extract authenticated user ID from JWT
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