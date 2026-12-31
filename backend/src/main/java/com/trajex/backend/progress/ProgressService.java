package com.trajex.backend.progress;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.trajex.backend.roadmap.Roadmap;
import com.trajex.backend.roadmap.RoadmapRepository;
import com.trajex.backend.roadmap.RoadmapStep;
import com.trajex.backend.roadmap.RoadmapStepRepository;
import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;

@Service
@Transactional(readOnly = true)
public class ProgressService {

    // ==================================================
    // Dependencies
    // ==================================================

    private final ProgressRepository progressRepository;

    private final RoadmapRepository roadmapRepository;

    private final RoadmapStepRepository roadmapStepRepository;

    private final UserRepository userRepository;

    private final EntityManager entityManager;

    // ==================================================
    // Constructor injection
    // ==================================================

    public ProgressService(
            ProgressRepository progressRepository,
            RoadmapRepository roadmapRepository,
            RoadmapStepRepository roadmapStepRepository,
            UserRepository userRepository,
            EntityManager entityManager) {

        this.progressRepository = progressRepository;

        this.roadmapRepository = roadmapRepository;

        this.roadmapStepRepository = roadmapStepRepository;

        this.userRepository = userRepository;

        this.entityManager = entityManager;
    }

    // ==================================================
    // 1. Start a roadmap step
    // ==================================================

    @Transactional
    public StepProgressResponse startStep(
            Long userId,
            Long stepId) {

        validateUserId(userId);

        validateId(
                stepId,
                "Invalid roadmap step ID"
        );

        Roadmap roadmap = lockRoadmapForStep(
                userId,
                stepId
        );

        validateActiveRoadmap(roadmap);

        RoadmapStep step = getOwnedStep(
                userId,
                stepId
        );

        // Prevent restarting completed steps

        if (step.isCompleted()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This step has already been completed"
            );
        }

        // Return existing progress if already started

        if (step.isInProgress()) {

            return StepProgressResponse.fromEntity(
                    step,
                    "This step is already in progress"
            );
        }

        // Ensure previous steps are completed

        validatePreviousSteps(
                roadmap.getId(),
                step.getStepOrder()
        );

        // Prevent multiple simultaneous active steps

        long inProgressCount = progressRepository
                .countStepsByStatus(
                        roadmap.getId(),
                        RoadmapStep.StepStatus.IN_PROGRESS
                );

        if (inProgressCount > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Complete the current step before starting another"
            );
        }

        // Start the step

        step.startStep();

        roadmapStepRepository.saveAndFlush(step);

        return StepProgressResponse.fromEntity(
                step,
                "Roadmap step started successfully"
        );
    }

    // ==================================================
    // 2. Complete a roadmap step
    // ==================================================

    @Transactional
    public StepProgressResponse completeStep(
            Long userId,
            Long stepId) {

        validateUserId(userId);

        validateId(
                stepId,
                "Invalid roadmap step ID"
        );

        Roadmap roadmap = lockRoadmapForStep(
                userId,
                stepId
        );

        RoadmapStep step = getOwnedStep(
                userId,
                stepId
        );

        // Prevent duplicate completion

        if (step.isCompleted()) {

            return StepProgressResponse.fromEntity(
                    step,
                    "This step has already been completed"
            );
        }

        validateActiveRoadmap(roadmap);

        // Step must be started before completion

        if (!step.isInProgress()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Start this step before completing it"
            );
        }

        // Verify previous steps

        validatePreviousSteps(
                roadmap.getId(),
                step.getStepOrder()
        );

        // Mark step as completed

        step.completeStep();

        roadmapStepRepository.saveAndFlush(step);

        // Calculate completed steps

        long completedSteps = progressRepository
                .countStepsByStatus(
                        roadmap.getId(),
                        RoadmapStep.StepStatus.COMPLETED
                );

        long totalSteps = progressRepository
                .countTotalSteps(
                        roadmap.getId()
                );

        // Validate roadmap consistency

        if (totalSteps != roadmap.getTotalSteps()) {

            throw new IllegalStateException(
                    "Roadmap step count mismatch"
            );
        }

        String message =
                "Roadmap step completed successfully";

        // Automatically complete the roadmap

        if (completedSteps == totalSteps
                && totalSteps > 0) {

            roadmap.completeRoadmap();

            roadmapRepository.saveAndFlush(
                    roadmap
            );

            message = "Congratulations! You have completed "
                    + "your entire learning roadmap.";
        }

        return StepProgressResponse.fromEntity(
                step,
                message
        );
    }

    // ==================================================
    // 3. Retrieve individual step progress
    // ==================================================

    public StepProgressResponse getStepProgress(
            Long userId,
            Long stepId) {

        RoadmapStep step = getOwnedStep(
                userId,
                stepId
        );

        return StepProgressResponse.fromEntity(
                step,
                "Step progress retrieved successfully"
        );
    }

    // ==================================================
    // 4. Retrieve roadmap progress by ID
    // ==================================================

    public RoadmapProgressResponse getRoadmapProgress(
            Long userId,
            Long roadmapId) {

        Roadmap roadmap = getOwnedRoadmap(
                userId,
                roadmapId
        );

        return buildRoadmapProgressResponse(
                roadmap,
                "Roadmap progress retrieved successfully"
        );
    }

    // ==================================================
    // 5. Retrieve current roadmap progress
    // ==================================================

    public RoadmapProgressResponse getCurrentProgress(
            Long userId) {

        validateUserId(userId);

        Roadmap roadmap = getCurrentOrLatestRoadmap(
                userId
        );

        if (roadmap == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No roadmap found. Generate a roadmap first."
            );
        }

        return buildRoadmapProgressResponse(
                roadmap,
                "Current progress retrieved successfully"
        );
    }

    // ==================================================
    // 6. Retrieve all step progress
    // ==================================================

    public List<StepProgressResponse> getAllStepProgress(
            Long userId,
            Long roadmapId) {

        Roadmap roadmap = getOwnedRoadmap(
                userId,
                roadmapId
        );

        List<RoadmapStep> steps = progressRepository
                .findAllStepsByRoadmapAndUser(
                        roadmap.getId(),
                        userId
                );

        List<StepProgressResponse> responses =
                new ArrayList<>();

        for (RoadmapStep step : steps) {

            responses.add(
                    StepProgressResponse.fromEntity(
                            step,
                            "Step progress retrieved successfully"
                    )
            );
        }

        return List.copyOf(responses);
    }

    // ==================================================
    // 7. Retrieve progress dashboard
    // ==================================================

    public ProgressDashboardResponse getProgressDashboard(
            Long userId) {

        validateUserId(userId);

        User user = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        // Count all roadmaps

        long totalRoadmaps = progressRepository
                .countUserRoadmaps(
                        userId
                );

        long activeRoadmaps = progressRepository
                .countUserRoadmapsByStatus(
                        userId,
                        Roadmap.RoadmapStatus.ACTIVE
                );

        long completedRoadmaps = progressRepository
                .countUserRoadmapsByStatus(
                        userId,
                        Roadmap.RoadmapStatus.COMPLETED
                );

        long archivedRoadmaps = progressRepository
                .countUserRoadmapsByStatus(
                        userId,
                        Roadmap.RoadmapStatus.ARCHIVED
                );

        // Retrieve current or latest completed roadmap

        Roadmap roadmap = getCurrentOrLatestRoadmap(
                userId
        );

        // Handle users without an available roadmap

        if (roadmap == null) {

            return buildEmptyDashboard(
                    user,
                    totalRoadmaps,
                    activeRoadmaps,
                    completedRoadmaps,
                    archivedRoadmaps
            );
        }

        // Retrieve all roadmap steps

        List<RoadmapStep> steps = progressRepository
                .findAllStepsByRoadmapAndUser(
                        roadmap.getId(),
                        userId
                );

        if (steps.size() != roadmap.getTotalSteps()) {

            throw new IllegalStateException(
                    "Roadmap step count mismatch"
            );
        }

        List<StepProgressResponse> stepResponses =
                new ArrayList<>();

        StepProgressResponse currentStep = null;

        StepProgressResponse nextStep = null;

        int completedSteps = 0;

        int inProgressSteps = 0;

        int notStartedSteps = 0;

        int remainingEstimatedDays = 0;

        Instant lastActivityAt = null;

        // Process individual learning steps

        for (RoadmapStep step : steps) {

            StepProgressResponse response =
                    StepProgressResponse.fromEntity(
                            step,
                            "Step progress retrieved successfully"
                    );

            stepResponses.add(response);

            if (step.isCompleted()) {

                completedSteps++;

            } else if (step.isInProgress()) {

                inProgressSteps++;

                if (currentStep == null) {
                    currentStep = response;
                }

            } else {

                notStartedSteps++;

                if (nextStep == null) {
                    nextStep = response;
                }
            }

            // Calculate remaining estimated days

            if (!step.isCompleted()) {

                remainingEstimatedDays +=
                        step.getEstimatedDays();
            }

            // Determine latest learning activity

            if (step.getStartedAt() != null
                    && step.getUpdatedAt() != null) {

                if (lastActivityAt == null
                        || step.getUpdatedAt()
                                .isAfter(lastActivityAt)) {

                    lastActivityAt = step.getUpdatedAt();
                }
            }
        }

        // Build roadmap progress summary

        RoadmapProgressResponse roadmapProgress =
                RoadmapProgressResponse.fromEntity(
                        roadmap,
                        completedSteps,
                        inProgressSteps,
                        "Roadmap progress retrieved successfully"
                );

        // Build personalized dashboard message

        String message = generateDashboardMessage(
                roadmap,
                completedSteps,
                inProgressSteps
        );

        return new ProgressDashboardResponse(
                user.getId(),

                user.getFullName(),

                roadmap.getAssessment()
                        .getJobRole()
                        .getId(),

                roadmap.getAssessment()
                        .getJobRole()
                        .getName(),

                totalRoadmaps,

                activeRoadmaps,

                completedRoadmaps,

                archivedRoadmaps,

                roadmap.getTotalSteps(),

                completedSteps,

                inProgressSteps,

                notStartedSteps,

                roadmap.getTotalSteps() - completedSteps,

                roadmapProgress.progressPercentage(),

                roadmap.getInitialReadiness(),

                roadmap.getEstimatedDays(),

                remainingEstimatedDays,

                roadmapProgress,

                currentStep,

                nextStep,

                stepResponses,

                lastActivityAt,

                message
        );
    }

    // ==================================================
    // 8. Retrieve next recommended learning step
    // ==================================================

    public StepProgressResponse getNextStep(
            Long userId,
            Long roadmapId) {

        Roadmap roadmap = getOwnedRoadmap(
                userId,
                roadmapId
        );

        validateActiveRoadmap(roadmap);

        List<RoadmapStep> steps = progressRepository
                .findAllStepsByRoadmapAndUser(
                        roadmapId,
                        userId
                );

        // Return the first unfinished step

        for (RoadmapStep step : steps) {

            if (step.isInProgress()) {

                return StepProgressResponse.fromEntity(
                        step,
                        "Continue your current learning step"
                );
            }

            if (!step.isCompleted()) {

                return StepProgressResponse.fromEntity(
                        step,
                        "Next recommended learning step"
                );
            }
        }

        throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No remaining learning steps"
        );
    }

    // ==================================================
    // 9. Build roadmap progress response
    // ==================================================

    private RoadmapProgressResponse
            buildRoadmapProgressResponse(
                    Roadmap roadmap,
                    String message) {

        List<RoadmapStep> steps =
                roadmapStepRepository
                        .findByRoadmap_IdOrderByStepOrderAsc(
                                roadmap.getId()
                        );

        if (steps.size() != roadmap.getTotalSteps()) {

            throw new IllegalStateException(
                    "Roadmap step count mismatch"
            );
        }

        long completedSteps = 0;

        long inProgressSteps = 0;

        for (RoadmapStep step : steps) {

            if (step.isCompleted()) {

                completedSteps++;

            } else if (step.isInProgress()) {

                inProgressSteps++;
            }
        }

        return RoadmapProgressResponse.fromEntity(
                roadmap,
                completedSteps,
                inProgressSteps,
                message
        );
    }

    // ==================================================
    // 10. Retrieve current or latest completed roadmap
    // ==================================================

    private Roadmap getCurrentOrLatestRoadmap(
            Long userId) {

        Roadmap activeRoadmap = roadmapRepository
                .findFirstByAssessment_User_IdAndStatusOrderByCreatedAtDescIdDesc(
                        userId,
                        Roadmap.RoadmapStatus.ACTIVE
                )
                .orElse(null);

        if (activeRoadmap != null) {

            return activeRoadmap;
        }

        // Display completed progress when no active
        // roadmap exists

        return roadmapRepository
                .findFirstByAssessment_User_IdAndStatusOrderByCreatedAtDescIdDesc(
                        userId,
                        Roadmap.RoadmapStatus.COMPLETED
                )
                .orElse(null);
    }

    // ==================================================
    // 11. Build empty progress dashboard
    // ==================================================

    private ProgressDashboardResponse buildEmptyDashboard(
            User user,
            long totalRoadmaps,
            long activeRoadmaps,
            long completedRoadmaps,
            long archivedRoadmaps) {

        return new ProgressDashboardResponse(
                user.getId(),

                user.getFullName(),

                null,

                null,

                totalRoadmaps,

                activeRoadmaps,

                completedRoadmaps,

                archivedRoadmaps,

                0,

                0,

                0,

                0,

                0,

                BigDecimal.ZERO.setScale(2),

                null,

                0,

                0,

                null,

                null,

                null,

                List.of(),

                null,

                "Generate a personalized roadmap "
                        + "to start tracking your progress."
        );
    }

    // ==================================================
    // 12. Generate dashboard message
    // ==================================================

    private String generateDashboardMessage(
            Roadmap roadmap,
            int completedSteps,
            int inProgressSteps) {

        if (roadmap.isCompleted()) {

            return "Congratulations! You have completed "
                    + "your learning roadmap. Take a new "
                    + "assessment to measure your readiness.";
        }

        if (completedSteps == 0
                && inProgressSteps == 0) {

            return "Your personalized roadmap is ready. "
                    + "Start your first learning step.";
        }

        if (inProgressSteps > 0) {

            return "Keep learning! Continue your "
                    + "current step to improve your skills.";
        }

        int remainingSteps =
                roadmap.getTotalSteps() - completedSteps;

        if (remainingSteps == 1) {

            return "Almost there! Only one learning "
                    + "step remains.";
        }

        return "You have completed "
                + completedSteps
                + " out of "
                + roadmap.getTotalSteps()
                + " learning steps. Keep going!";
    }

    // ==================================================
    // 13. Lock roadmap before updating progress
    // ==================================================

    private Roadmap lockRoadmapForStep(
            Long userId,
            Long stepId) {

        Long roadmapId = progressRepository
                .findOwnedRoadmapIdByStepId(
                        stepId,
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Roadmap step not found"
                        )
                );

        Roadmap roadmap = progressRepository
                .findRoadmapForUpdate(
                        roadmapId,
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Roadmap not found"
                        )
                );

        entityManager.refresh(roadmap);

        return roadmap;
    }

    // ==================================================
    // 14. Verify previous steps are completed
    // ==================================================

    private void validatePreviousSteps(
            Long roadmapId,
            Integer stepOrder) {

        long incompleteSteps = progressRepository
                .countIncompletePreviousSteps(
                        roadmapId,
                        stepOrder,
                        RoadmapStep.StepStatus.COMPLETED
                );

        if (incompleteSteps > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Complete all previous steps first"
            );
        }
    }

    // ==================================================
    // 15. Validate active roadmap
    // ==================================================

    private void validateActiveRoadmap(
            Roadmap roadmap) {

        if (roadmap.isCompleted()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This roadmap has already been completed"
            );
        }

        if (roadmap.isArchived()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Archived roadmaps cannot be modified"
            );
        }

        if (!roadmap.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Roadmap is not active"
            );
        }
    }

    // ==================================================
    // 16. Verify roadmap ownership
    // ==================================================

    private Roadmap getOwnedRoadmap(
            Long userId,
            Long roadmapId) {

        validateUserId(userId);

        validateId(
                roadmapId,
                "Invalid roadmap ID"
        );

        return progressRepository
                .findOwnedRoadmap(
                        roadmapId,
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Roadmap not found"
                        )
                );
    }

    // ==================================================
    // 17. Verify roadmap step ownership
    // ==================================================

    private RoadmapStep getOwnedStep(
            Long userId,
            Long stepId) {

        validateUserId(userId);

        validateId(
                stepId,
                "Invalid roadmap step ID"
        );

        return progressRepository
                .findOwnedStep(
                        stepId,
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Roadmap step not found"
                        )
                );
    }

    // ==================================================
    // 18. Validate authenticated user ID
    // ==================================================

    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }
    }

    // ==================================================
    // 19. Validate request IDs
    // ==================================================

    private void validateId(
            Long id,
            String message) {

        if (id == null || id <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    message
            );
        }
    }
}