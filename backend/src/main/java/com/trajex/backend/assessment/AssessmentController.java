package com.trajex.backend.assessment;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(
            AssessmentService assessmentService) {

        this.assessmentService = assessmentService;
    }

    // ==========================================
    // 1. START OR RESUME ASSESSMENT
    // ==========================================

    @PostMapping("/start")
    public ResponseEntity<StartAssessmentResponse> startAssessment(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        StartAssessmentResponse response =
                assessmentService.startAssessment(userId);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 2. GET ASSESSMENT DETAILS
    // ==========================================

    @GetMapping("/{assessmentId}")
    public ResponseEntity<StartAssessmentResponse> getAssessmentById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("assessmentId") Long assessmentId) {

        Long userId = getAuthenticatedUserId(jwt);

        StartAssessmentResponse response =
                assessmentService.getAssessmentById(
                        userId,
                        assessmentId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 3. GET ASSESSMENT QUESTIONS
    // ==========================================

    @GetMapping("/{assessmentId}/questions")
    public ResponseEntity<List<AssessmentQuestionResponse>>
            getAssessmentQuestions(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("assessmentId") Long assessmentId) {

        Long userId = getAuthenticatedUserId(jwt);

        List<AssessmentQuestionResponse> response =
                assessmentService.getAssessmentQuestions(
                        userId,
                        assessmentId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 4. SUBMIT ASSESSMENT
    // ==========================================

    @PostMapping("/{assessmentId}/submit")
    public ResponseEntity<AssessmentResultResponse> submitAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("assessmentId") Long assessmentId,
            @Valid @RequestBody SubmitAssessmentRequest request) {

        Long userId = getAuthenticatedUserId(jwt);

        AssessmentResultResponse response =
                assessmentService.submitAssessment(
                        userId,
                        assessmentId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 5. GET ASSESSMENT RESULTS
    // ==========================================

    @GetMapping("/{assessmentId}/results")
    public ResponseEntity<AssessmentResultResponse>
            getAssessmentResults(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("assessmentId") Long assessmentId) {

        Long userId = getAuthenticatedUserId(jwt);

        AssessmentResultResponse response =
                assessmentService.getAssessmentResults(
                        userId,
                        assessmentId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 6. GET ASSESSMENT HISTORY
    // ==========================================

    @GetMapping("/history")
    public ResponseEntity<List<AssessmentHistoryResponse>>
            getAssessmentHistory(
                    @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        List<AssessmentHistoryResponse> response =
                assessmentService.getAssessmentHistory(userId);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 7. ABANDON ASSESSMENT
    // ==========================================

    @PostMapping("/{assessmentId}/abandon")
    public ResponseEntity<StartAssessmentResponse>
            abandonAssessment(
                    @AuthenticationPrincipal Jwt jwt,
                    @PathVariable("assessmentId") Long assessmentId) {

        Long userId = getAuthenticatedUserId(jwt);

        StartAssessmentResponse response =
                assessmentService.abandonAssessment(
                        userId,
                        assessmentId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 8. EXTRACT AUTHENTICATED USER ID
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