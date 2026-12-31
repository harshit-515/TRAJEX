package com.trajex.backend.ai;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.trajex.backend.progress.ProgressService;
import com.trajex.backend.progress.RoadmapProgressResponse;
import com.trajex.backend.progress.StepProgressResponse;
import com.trajex.backend.roadmap.Roadmap;
import com.trajex.backend.roadmap.RoadmapRepository;
import com.trajex.backend.skillgap.SkillGapAnalysisResponse;
import com.trajex.backend.skillgap.SkillGapResponse;
import com.trajex.backend.skillgap.SkillGapService;
import com.trajex.backend.user.UserRepository;

@Service
public class AiContextService {

    // ==================================================
    // Dependencies
    // ==================================================

    private final UserRepository userRepository;

    private final SkillGapService skillGapService;

    private final RoadmapRepository roadmapRepository;

    private final ProgressService progressService;

    // ==================================================
    // Context limits
    // ==================================================

    private static final int MAX_SKILLS = 15;

    private static final int MAX_UPCOMING_STEPS = 5;

    // ==================================================
    // Constructor injection
    // ==================================================

    public AiContextService(
            UserRepository userRepository,
            SkillGapService skillGapService,
            RoadmapRepository roadmapRepository,
            ProgressService progressService) {

        this.userRepository = userRepository;

        this.skillGapService = skillGapService;

        this.roadmapRepository = roadmapRepository;

        this.progressService = progressService;
    }

    // ==================================================
    // 1. Build personalized AI context
    // ==================================================

    public AiContext buildContext(Long userId) {

        validateUserId(userId);

        if (!userRepository.existsById(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
            );
        }

        // Retrieve latest skill gap analysis

        SkillGapAnalysisResponse analysis =
                getLatestAnalysis(userId);

        // Handle users without a completed assessment

        if (analysis == null) {

            return buildEmptyContext();
        }

        // Prepare skill information

        List<SkillContext> skills =
                buildSkillContext(
                        analysis.skillGaps()
                );

        // Retrieve roadmap associated with assessment

        Roadmap roadmap = roadmapRepository
                .findByAssessmentAndUser(
                        analysis.assessmentId(),
                        userId
                )
                .orElse(null);

        RoadmapContext roadmapContext = null;

        if (roadmap != null && !roadmap.isArchived()) {

            roadmapContext = buildRoadmapContext(
                    userId,
                    roadmap.getId()
            );
        }

        // Return personalized context

        return new AiContext(
                true,

                analysis.jobRoleName(),

                analysis.jobRoleCode(),

                analysis.overallAssessmentScore(),

                analysis.jobReadinessPercentage(),

                analysis.readinessLevel(),

                analysis.totalSkills(),

                analysis.strongSkills(),

                analysis.improvementNeededSkills(),

                analysis.weakSkills(),

                skills,

                roadmapContext
        );
    }

    // ==================================================
    // 2. Retrieve latest skill gap analysis
    // ==================================================

    private SkillGapAnalysisResponse getLatestAnalysis(
            Long userId) {

        try {

            return skillGapService
                    .getLatestSkillGapAnalysis(
                            userId
                    );

        } catch (ResponseStatusException exception) {

            int status = exception
                    .getStatusCode()
                    .value();

            // Allow general AI guidance when assessment
            // or target role is unavailable

            if (status == HttpStatus.NOT_FOUND.value()
                    || status == HttpStatus.CONFLICT.value()) {

                return null;
            }

            throw exception;
        }
    }

    // ==================================================
    // 3. Build skill context
    // ==================================================

    private List<SkillContext> buildSkillContext(
            List<SkillGapResponse> skillGaps) {

        if (skillGaps == null || skillGaps.isEmpty()) {

            return List.of();
        }

        List<SkillGapResponse> sortedSkills =
                new ArrayList<>(skillGaps);

        // Prioritize highest skill gaps

        sortedSkills.sort(
                Comparator.comparing(
                        (SkillGapResponse skill) ->
                                skill.gapScore(),
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )
        );

        List<SkillContext> skills = new ArrayList<>();

        for (SkillGapResponse skill : sortedSkills) {

            if (skills.size() >= MAX_SKILLS) {
                break;
            }

            SkillContext skillContext =
                    new SkillContext(

                            skill.skillName(),

                            skill.skillCode(),

                            skill.requiredScore(),

                            skill.achievedScore(),

                            skill.gapScore(),

                            skill.status(),

                            skill.priority()
                    );

            skills.add(skillContext);
        }

        return List.copyOf(skills);
    }

    // ==================================================
    // 4. Build roadmap and progress context
    // ==================================================

    private RoadmapContext buildRoadmapContext(
            Long userId,
            Long roadmapId) {

        RoadmapProgressResponse progress =
                progressService.getRoadmapProgress(
                        userId,
                        roadmapId
                );

        List<StepProgressResponse> steps =
                progressService.getAllStepProgress(
                        userId,
                        roadmapId
                );

        StepContext currentStep = null;

        List<StepContext> upcomingSteps =
                new ArrayList<>();

        int remainingEstimatedDays = 0;

        for (StepProgressResponse step : steps) {

            // Skip completed learning steps

            if (step.completed()) {
                continue;
            }

            remainingEstimatedDays +=
                    step.estimatedDays();

            StepContext stepContext =
                    new StepContext(

                            step.stepOrder(),

                            step.title(),

                            step.skillName(),

                            step.priority(),

                            step.status(),

                            step.estimatedDays()
                    );

            // Identify current learning step

            if (step.inProgress()) {

                if (currentStep == null) {

                    currentStep = stepContext;
                }

                continue;
            }

            // Collect upcoming learning steps

            if (upcomingSteps.size()
                    < MAX_UPCOMING_STEPS) {

                upcomingSteps.add(stepContext);
            }
        }

        return new RoadmapContext(

                progress.roadmapTitle(),

                progress.status(),

                progress.totalSteps(),

                progress.completedSteps(),

                progress.inProgressSteps(),

                progress.remainingSteps(),

                progress.progressPercentage(),

                progress.estimatedDays(),

                remainingEstimatedDays,

                currentStep,

                upcomingSteps
        );
    }

    // ==================================================
    // 5. Build context without assessment data
    // ==================================================

    private AiContext buildEmptyContext() {

        return new AiContext(

                false,

                null,

                null,

                null,

                null,

                null,

                0,

                0,

                0,

                0,

                List.of(),

                null
        );
    }

    // ==================================================
    // 6. Validate authenticated user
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
    // 7. Main AI context record
    // ==================================================

    public record AiContext(

            boolean personalized,

            String jobRoleName,

            String jobRoleCode,

            BigDecimal overallAssessmentScore,

            BigDecimal jobReadinessPercentage,

            String readinessLevel,

            Integer totalSkills,

            Integer strongSkills,

            Integer improvementNeededSkills,

            Integer weakSkills,

            List<SkillContext> skills,

            RoadmapContext roadmap

    ) {

        public AiContext {

            skills = skills == null
                    ? List.of()
                    : List.copyOf(skills);
        }

        @Override
        public String toString() {

            return "AiContext[personalized="
                    + personalized
                    + ", details=REDACTED]";
        }
    }

    // ==================================================
    // 8. Skill context record
    // ==================================================

    public record SkillContext(

            String skillName,

            String skillCode,

            Integer requiredScore,

            BigDecimal achievedScore,

            BigDecimal gapScore,

            String status,

            String priority

    ) {
    }

    // ==================================================
    // 9. Roadmap context record
    // ==================================================

    public record RoadmapContext(

            String roadmapTitle,

            String status,

            Integer totalSteps,

            Integer completedSteps,

            Integer inProgressSteps,

            Integer remainingSteps,

            BigDecimal progressPercentage,

            Integer estimatedDays,

            Integer remainingEstimatedDays,

            StepContext currentStep,

            List<StepContext> upcomingSteps

    ) {

        public RoadmapContext {

            upcomingSteps = upcomingSteps == null
                    ? List.of()
                    : List.copyOf(upcomingSteps);
        }
    }

    // ==================================================
    // 10. Individual learning step context record
    // ==================================================

    public record StepContext(

            Integer stepOrder,

            String title,

            String skillName,

            String priority,

            String status,

            Integer estimatedDays

    ) {
    }
}