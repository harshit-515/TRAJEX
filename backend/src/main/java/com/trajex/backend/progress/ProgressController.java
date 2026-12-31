package com.trajex.backend.progress;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(
            ProgressService progressService) {

        this.progressService = progressService;
    }

    // ==================================================
    // 1. Start a roadmap step
    // PUT /api/progress/steps/{stepId}/start
    // ==================================================

    @PutMapping("/steps/{stepId}/start")
    public ResponseEntity<StepProgressResponse> startStep(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("stepId") Long stepId) {

        Long userId = extractUserId(jwt);

        StepProgressResponse response =
                progressService.startStep(
                        userId,
                        stepId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 2. Complete a roadmap step
    // PUT /api/progress/steps/{stepId}/complete
    // ==================================================

    @PutMapping("/steps/{stepId}/complete")
    public ResponseEntity<StepProgressResponse> completeStep(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("stepId") Long stepId) {

        Long userId = extractUserId(jwt);

        StepProgressResponse response =
                progressService.completeStep(
                        userId,
                        stepId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 3. Retrieve individual step progress
    // GET /api/progress/steps/{stepId}
    // ==================================================

    @GetMapping("/steps/{stepId}")
    public ResponseEntity<StepProgressResponse> getStepProgress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("stepId") Long stepId) {

        Long userId = extractUserId(jwt);

        StepProgressResponse response =
                progressService.getStepProgress(
                        userId,
                        stepId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 4. Retrieve roadmap progress by ID
    // GET /api/progress/roadmaps/{roadmapId}
    // ==================================================

    @GetMapping("/roadmaps/{roadmapId}")
    public ResponseEntity<RoadmapProgressResponse>
            getRoadmapProgress(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("roadmapId") Long roadmapId) {

        Long userId = extractUserId(jwt);

        RoadmapProgressResponse response =
                progressService.getRoadmapProgress(
                        userId,
                        roadmapId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 5. Retrieve current roadmap progress
    // GET /api/progress/current
    // ==================================================

    @GetMapping("/current")
    public ResponseEntity<RoadmapProgressResponse>
            getCurrentProgress(
                    @AuthenticationPrincipal Jwt jwt) {

        Long userId = extractUserId(jwt);

        RoadmapProgressResponse response =
                progressService.getCurrentProgress(
                        userId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 6. Retrieve all roadmap step progress
    // GET /api/progress/roadmaps/{roadmapId}/steps
    // ==================================================

    @GetMapping("/roadmaps/{roadmapId}/steps")
    public ResponseEntity<List<StepProgressResponse>>
            getAllStepProgress(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("roadmapId") Long roadmapId) {

        Long userId = extractUserId(jwt);

        List<StepProgressResponse> response =
                progressService.getAllStepProgress(
                        userId,
                        roadmapId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 7. Retrieve personalized progress dashboard
    // GET /api/progress/dashboard
    // ==================================================

    @GetMapping("/dashboard")
    public ResponseEntity<ProgressDashboardResponse>
            getProgressDashboard(
                    @AuthenticationPrincipal Jwt jwt) {

        Long userId = extractUserId(jwt);

        ProgressDashboardResponse response =
                progressService.getProgressDashboard(
                        userId
                );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 8. Retrieve next recommended learning step
    // GET /api/progress/roadmaps/{roadmapId}/next-step
    // ==================================================

    @GetMapping("/roadmaps/{roadmapId}/next-step")
    public ResponseEntity<StepProgressResponse> getNextStep(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("roadmapId") Long roadmapId) {

        Long userId = extractUserId(jwt);

        StepProgressResponse response =
                progressService.getNextStep(
                        userId,
                        roadmapId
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