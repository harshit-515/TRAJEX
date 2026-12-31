package com.trajex.backend.roadmap;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.trajex.backend.assessment.Assessment;
import com.trajex.backend.assessment.AssessmentRepository;
import com.trajex.backend.skill.Skill;
import com.trajex.backend.skillgap.SkillGapAnalysisResponse;
import com.trajex.backend.skillgap.SkillGapResponse;
import com.trajex.backend.skillgap.SkillGapService;
import com.trajex.backend.user.User;

@Service
@Transactional(readOnly = true)
public class RoadmapService {

    // ==================================================
    // Dependencies
    // ==================================================

    private final RoadmapRepository roadmapRepository;

    private final RoadmapStepRepository roadmapStepRepository;

    private final LearningResourceRepository
            learningResourceRepository;

    private final AssessmentRepository assessmentRepository;

    private final SkillGapService skillGapService;

    private final EntityManager entityManager;

    // ==================================================
    // Recommendation configuration
    // ==================================================

    private static final BigDecimal CRITICAL_GAP =
            BigDecimal.valueOf(40);

    private static final BigDecimal HIGH_GAP =
            BigDecimal.valueOf(20);

    private static final BigDecimal MEDIUM_GAP =
            BigDecimal.valueOf(10);

    private static final int CRITICAL_SKILL_DAYS = 10;

    private static final int HIGH_PRIORITY_DAYS = 7;

    private static final int MEDIUM_PRIORITY_DAYS = 5;

    private static final int SMALL_GAP_DAYS = 3;

    private static final int REVISION_DAYS = 2;

    // ==================================================
    // Skill prerequisites
    // ==================================================

    private static final Map<String, List<String>>
            PREREQUISITES = Map.ofEntries(

            Map.entry(
                    "oop",
                    List.of("java")
            ),

            Map.entry(
                    "collections",
                    List.of("java", "oop")
            ),

            Map.entry(
                    "exception_handling",
                    List.of("java", "oop")
            ),

            Map.entry(
                    "dsa",
                    List.of("problem_solving")
            ),

            Map.entry(
                    "sql",
                    List.of("dbms")
            ),

            Map.entry(
                    "spring_boot",
                    List.of(
                            "java",
                            "oop",
                            "collections",
                            "exception_handling"
                    )
            ),

            Map.entry(
                    "rest_api",
                    List.of("http")
            ),

            Map.entry(
                    "system_design",
                    List.of("dbms", "rest_api")
            ),

            Map.entry(
                    "css",
                    List.of("html")
            ),

            Map.entry(
                    "javascript",
                    List.of("html")
            ),

            Map.entry(
                    "react",
                    List.of("javascript", "css")
            ),

            Map.entry(
                    "responsive_design",
                    List.of("html", "css")
            ),

            Map.entry(
                    "accessibility",
                    List.of("html")
            ),

            Map.entry(
                    "pandas",
                    List.of("python")
            ),

            Map.entry(
                    "data_cleaning",
                    List.of("pandas")
            ),

            Map.entry(
                    "data_visualization",
                    List.of("statistics", "data_cleaning")
            ),

            Map.entry(
                    "power_bi",
                    List.of(
                            "excel",
                            "data_cleaning",
                            "data_visualization"
                    )
            ),

            Map.entry(
                    "testing",
                    List.of("sdlc")
            ),

            Map.entry(
                    "security",
                    List.of("http")
            )
    );

    // ==================================================
    // Constructor injection
    // ==================================================

    public RoadmapService(
            RoadmapRepository roadmapRepository,
            RoadmapStepRepository roadmapStepRepository,
            LearningResourceRepository learningResourceRepository,
            AssessmentRepository assessmentRepository,
            SkillGapService skillGapService,
            EntityManager entityManager) {

        this.roadmapRepository = roadmapRepository;

        this.roadmapStepRepository = roadmapStepRepository;

        this.learningResourceRepository =
                learningResourceRepository;

        this.assessmentRepository = assessmentRepository;

        this.skillGapService = skillGapService;

        this.entityManager = entityManager;
    }

    // ==================================================
    // 1. Generate personalized roadmap
    // ==================================================

    @Transactional
    public RoadmapResponse generateRoadmap(Long userId) {

        validateUserId(userId);

        // Prevent simultaneous roadmap generation
        // for the same user

        User user = entityManager.find(
                User.class,
                userId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
            );
        }

        // Retrieve latest skill gap analysis

        SkillGapAnalysisResponse analysis =
                skillGapService.getLatestSkillGapAnalysis(
                        userId
                );

        if (analysis == null
                || analysis.assessmentId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Complete an assessment before generating a roadmap"
            );
        }

        // Retrieve the authenticated user's assessment

        Assessment assessment = assessmentRepository
                .findByIdAndUser_Id(
                        analysis.assessmentId(),
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Assessment not found"
                        )
                );

        if (!assessment.isCompleted()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Assessment must be completed"
            );
        }

        // Prevent duplicate roadmap generation

        Roadmap existingRoadmap = roadmapRepository
                .findByAssessment_Id(
                        assessment.getId()
                )
                .orElse(null);

        if (existingRoadmap != null) {

            return buildRoadmapResponse(
                    existingRoadmap,
                    "Roadmap already exists for this assessment"
            );
        }

        if (analysis.skillGaps() == null
                || analysis.skillGaps().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Skill gap analysis contains no skills"
            );
        }

        // Select skills requiring improvement

        List<SkillGapResponse> learningSkills =
                getSkillsRequiringImprovement(
                        analysis.skillGaps()
                );

        // Arrange skills according to priorities
        // and learning prerequisites

        List<SkillGapResponse> orderedSkills =
                arrangeLearningSequence(
                        learningSkills
                );

        // Calculate roadmap duration

        int estimatedDays = calculateTotalEstimatedDays(
                orderedSkills
        );

        // Include final revision step

        int totalSteps = orderedSkills.size() + 1;

        String jobRoleName =
                assessment.getJobRole().getName();

        String title = jobRoleName
                + " Personalized Learning Roadmap";

        String description = generateRoadmapDescription(
                jobRoleName,
                orderedSkills.size(),
                estimatedDays
        );

        // Archive previous active roadmaps
        // belonging to the same job role

        archivePreviousRoadmaps(
                userId,
                assessment.getJobRole().getId()
        );

        // Create roadmap

        Roadmap roadmap = new Roadmap(
                assessment,
                title,
                description,
                totalSteps,
                estimatedDays,
                analysis.jobReadinessPercentage()
        );

        roadmap = roadmapRepository.saveAndFlush(
                roadmap
        );

        // Create personalized learning steps

        List<RoadmapStep> steps =
                createRoadmapSteps(
                        roadmap,
                        orderedSkills
                );

        roadmapStepRepository.saveAllAndFlush(
                steps
        );

        return buildRoadmapResponse(
                roadmap,
                "Personalized roadmap generated successfully"
        );
    }

        // ==================================================
    // 2. Retrieve current active or completed roadmap
    // ==================================================

    public RoadmapResponse getCurrentRoadmap(
            Long userId) {

        validateUserId(userId);

        Roadmap roadmap = entityManager
                .createQuery("""
                        SELECT r
                        FROM Roadmap r
                        WHERE r.assessment.user.id = :userId
                        AND r.status IN (:statuses)
                        ORDER BY r.createdAt DESC, r.id DESC
                        """, Roadmap.class)
                .setParameter("userId", userId)
                .setParameter(
                        "statuses",
                        List.of(
                                Roadmap.RoadmapStatus.ACTIVE,
                                Roadmap.RoadmapStatus.COMPLETED
                        )
                )
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No roadmap found"
                        )
                );

        return buildRoadmapResponse(
                roadmap,
                "Current roadmap retrieved successfully"
        );
    }

    // ==================================================
    // 3. Retrieve roadmap by ID
    // ==================================================

    public RoadmapResponse getRoadmapById(
            Long userId,
            Long roadmapId) {

        Roadmap roadmap = getOwnedRoadmap(
                userId,
                roadmapId
        );

        return buildRoadmapResponse(
                roadmap,
                "Roadmap retrieved successfully"
        );
    }

    // ==================================================
    // 4. Retrieve all roadmap steps
    // ==================================================

    public List<RoadmapStepResponse> getRoadmapSteps(
            Long userId,
            Long roadmapId) {

        Roadmap roadmap = getOwnedRoadmap(
                userId,
                roadmapId
        );

        return buildStepResponses(
                roadmap.getId()
        );
    }

    // ==================================================
    // 5. Retrieve roadmap history
    // ==================================================

    public List<RoadmapHistoryResponse> getRoadmapHistory(
            Long userId) {

        validateUserId(userId);

        List<Roadmap> roadmaps = roadmapRepository
                .findByAssessment_User_IdOrderByCreatedAtDescIdDesc(
                        userId
                );

        if (roadmaps.isEmpty()) {
            return List.of();
        }

        List<Long> roadmapIds = new ArrayList<>();

        for (Roadmap roadmap : roadmaps) {
            roadmapIds.add(roadmap.getId());
        }

        // Fetch completed step counts in one query

        Map<Long, Long> completedCounts =
                getCompletedStepCounts(
                        roadmapIds
                );

        List<RoadmapHistoryResponse> history =
                new ArrayList<>();

        for (Roadmap roadmap : roadmaps) {

            long completedSteps =
                    completedCounts.getOrDefault(
                            roadmap.getId(),
                            0L
                    );

            history.add(
                    RoadmapHistoryResponse.fromEntity(
                            roadmap,
                            completedSteps
                    )
            );
        }

        return List.copyOf(history);
    }

    // ==================================================
    // 6. Retrieve learning resources for a step
    // ==================================================

    public List<LearningResourceResponse> getStepResources(
            Long userId,
            Long stepId) {

        validateUserId(userId);

        validateId(
                stepId,
                "Invalid roadmap step ID"
        );

        RoadmapStep step = roadmapStepRepository
                .findStepByIdAndUserId(
                        stepId,
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Roadmap step not found"
                        )
                );

        // General revision steps may have no skill

        if (step.getSkill() == null) {
            return List.of();
        }

        List<LearningResource> resources =
                learningResourceRepository
                        .findBySkill_IdAndActiveTrueOrderByDisplayOrderAscIdAsc(
                                step.getSkill().getId()
                        );

        List<LearningResourceResponse> responses =
                new ArrayList<>();

        for (LearningResource resource : resources) {

            responses.add(
                    LearningResourceResponse.fromEntity(
                            resource
                    )
            );
        }

        return List.copyOf(responses);
    }

    // ==================================================
    // 7. Identify skills requiring improvement
    // ==================================================

    private List<SkillGapResponse>
            getSkillsRequiringImprovement(
                    List<SkillGapResponse> skillGaps) {

        List<SkillGapResponse> improvementSkills =
                new ArrayList<>();

        Set<Long> processedSkills = new HashSet<>();

        for (SkillGapResponse skill : skillGaps) {

            if (skill == null
                    || skill.skillId() == null
                    || skill.skillCode() == null
                    || skill.skillName() == null
                    || skill.gapScore() == null) {

                throw new IllegalStateException(
                        "Incomplete skill gap information"
                );
            }

            // Skip skills meeting the required score

            if (skill.gapScore()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                continue;
            }

            // Prevent duplicate skill steps

            if (processedSkills.add(skill.skillId())) {
                improvementSkills.add(skill);
            }
        }

        // Highest skill gaps receive priority

        improvementSkills.sort(
                Comparator.comparing(
                        (SkillGapResponse skill) ->
                                skill.gapScore()
                )
                .reversed()
                .thenComparing(
                        skill -> skill.skillName()
                )
        );

        return improvementSkills;
    }

    // ==================================================
    // 8. Arrange learning sequence
    // ==================================================

    private List<SkillGapResponse> arrangeLearningSequence(
            List<SkillGapResponse> skills) {

        Map<String, SkillGapResponse> skillMap =
                new LinkedHashMap<>();

        for (SkillGapResponse skill : skills) {

            skillMap.put(
                    skill.skillCode(),
                    skill
            );
        }

        List<SkillGapResponse> orderedSkills =
                new ArrayList<>();

        Set<String> visited = new HashSet<>();

        Set<String> processing = new HashSet<>();

        for (SkillGapResponse skill : skills) {

            addSkillWithPrerequisites(
                    skill.skillCode(),
                    skillMap,
                    visited,
                    processing,
                    orderedSkills
            );
        }

        return orderedSkills;
    }

    // ==================================================
    // 9. Resolve prerequisite skills
    // ==================================================

    private void addSkillWithPrerequisites(
            String skillCode,
            Map<String, SkillGapResponse> skillMap,
            Set<String> visited,
            Set<String> processing,
            List<SkillGapResponse> orderedSkills) {

        if (visited.contains(skillCode)) {
            return;
        }

        SkillGapResponse skill =
                skillMap.get(skillCode);

        if (skill == null) {
            return;
        }

        // Detect circular prerequisites

        if (!processing.add(skillCode)) {

            throw new IllegalStateException(
                    "Circular skill prerequisite detected"
            );
        }

        List<String> prerequisites =
                PREREQUISITES.getOrDefault(
                        skillCode,
                        List.of()
                );

        for (String prerequisite : prerequisites) {

            if (skillMap.containsKey(prerequisite)) {

                addSkillWithPrerequisites(
                        prerequisite,
                        skillMap,
                        visited,
                        processing,
                        orderedSkills
                );
            }
        }

        processing.remove(skillCode);

        visited.add(skillCode);

        orderedSkills.add(skill);
    }

    // ==================================================
    // 10. Determine learning priority
    // ==================================================

    private RoadmapStep.StepPriority determinePriority(
            BigDecimal gapScore) {

        if (gapScore.compareTo(HIGH_GAP) > 0) {

            return RoadmapStep.StepPriority.HIGH;
        }

        if (gapScore.compareTo(BigDecimal.ZERO) > 0) {

            return RoadmapStep.StepPriority.MEDIUM;
        }

        return RoadmapStep.StepPriority.LOW;
    }

    // ==================================================
    // 11. Calculate skill learning duration
    // ==================================================

    private int calculateSkillDays(
            BigDecimal gapScore) {

        if (gapScore.compareTo(CRITICAL_GAP) > 0) {
            return CRITICAL_SKILL_DAYS;
        }

        if (gapScore.compareTo(HIGH_GAP) > 0) {
            return HIGH_PRIORITY_DAYS;
        }

        if (gapScore.compareTo(MEDIUM_GAP) > 0) {
            return MEDIUM_PRIORITY_DAYS;
        }

        if (gapScore.compareTo(BigDecimal.ZERO) > 0) {
            return SMALL_GAP_DAYS;
        }

        return 0;
    }

    // ==================================================
    // 12. Calculate total roadmap duration
    // ==================================================

    private int calculateTotalEstimatedDays(
            List<SkillGapResponse> skills) {

        int totalDays = REVISION_DAYS;

        for (SkillGapResponse skill : skills) {

            totalDays += calculateSkillDays(
                    skill.gapScore()
            );
        }

        return totalDays;
    }

    // ==================================================
    // 13. Create roadmap steps
    // ==================================================

    private List<RoadmapStep> createRoadmapSteps(
            Roadmap roadmap,
            List<SkillGapResponse> orderedSkills) {

        List<RoadmapStep> roadmapSteps =
                new ArrayList<>();

        int stepOrder = 1;

        for (SkillGapResponse skillGap : orderedSkills) {

            Skill skill = entityManager.getReference(
                    Skill.class,
                    skillGap.skillId()
            );

            RoadmapStep.StepPriority priority =
                    determinePriority(
                            skillGap.gapScore()
                    );

            int estimatedDays = calculateSkillDays(
                    skillGap.gapScore()
            );

            String title = generateStepTitle(
                    skillGap,
                    priority
            );

            String description = generateStepDescription(
                    skillGap,
                    estimatedDays
            );

            RoadmapStep step = new RoadmapStep(
                    roadmap,
                    skill,
                    stepOrder,
                    title,
                    description,
                    priority,
                    estimatedDays
            );

            roadmapSteps.add(step);

            stepOrder++;
        }

        // Add final revision and reassessment step

        RoadmapStep revisionStep = new RoadmapStep(
                roadmap,
                null,
                stepOrder,
                "Final Revision and Reassessment",
                "Review the skills covered in your roadmap, "
                        + "revise important concepts, "
                        + "practice additional questions and "
                        + "retake the assessment to measure "
                        + "your updated job readiness.",
                RoadmapStep.StepPriority.LOW,
                REVISION_DAYS
        );

        roadmapSteps.add(revisionStep);

        return roadmapSteps;
    }

    // ==================================================
    // 14. Generate roadmap title description
    // ==================================================

    private String generateRoadmapDescription(
            String jobRoleName,
            int skillCount,
            int estimatedDays) {

        if (skillCount == 0) {

            return "You have achieved the required scores "
                    + "for all assessed skills for the "
                    + jobRoleName
                    + " role. Complete a final revision "
                    + "and reassessment to maintain "
                    + "your readiness.";
        }

        return "This personalized learning roadmap "
                + "is designed to improve your readiness "
                + "for the "
                + jobRoleName
                + " role. It focuses on "
                + skillCount
                + " skills identified through your "
                + "assessment and skill gap analysis. "
                + "The estimated learning duration is "
                + estimatedDays
                + " days, including final revision.";
    }

    // ==================================================
    // 15. Generate individual learning step title
    // ==================================================

    private String generateStepTitle(
            SkillGapResponse skill,
            RoadmapStep.StepPriority priority) {

        return switch (priority) {

            case HIGH ->
                    "Strengthen " + skill.skillName();

            case MEDIUM ->
                    "Improve " + skill.skillName();

            case LOW ->
                    "Revise " + skill.skillName();
        };
    }

    // ==================================================
    // 16. Generate personalized step description
    // ==================================================

    private String generateStepDescription(
            SkillGapResponse skill,
            int estimatedDays) {

        return "Your current score in "
                + skill.skillName()
                + " is "
                + skill.achievedScore()
                + "%. The required score is "
                + skill.requiredScore()
                + "%. Your skill gap is "
                + skill.gapScore()
                + " percentage points. "
                + "Study the recommended resources, "
                + "practice relevant exercises and "
                + "apply the concepts through examples. "
                + "Recommended learning duration is "
                + estimatedDays
                + " days.";
    }

    // ==================================================
    // 17. Archive previous active roadmaps
    // ==================================================

    private void archivePreviousRoadmaps(
            Long userId,
            Long jobRoleId) {

        List<Roadmap> activeRoadmaps =
                roadmapRepository
                        .findByAssessment_User_IdAndStatusOrderByCreatedAtDescIdDesc(
                                userId,
                                Roadmap.RoadmapStatus.ACTIVE
                        );

        boolean archived = false;

        for (Roadmap roadmap : activeRoadmaps) {

            Long existingJobRoleId = roadmap
                    .getAssessment()
                    .getJobRole()
                    .getId();

            if (Objects.equals(
                    existingJobRoleId,
                    jobRoleId
            )) {

                roadmap.archiveRoadmap();

                archived = true;
            }
        }

        if (archived) {
            roadmapRepository.flush();
        }
    }

    // ==================================================
    // 18. Build complete roadmap response
    // ==================================================

    private RoadmapResponse buildRoadmapResponse(
            Roadmap roadmap,
            String message) {

        List<RoadmapStepResponse> steps =
                buildStepResponses(
                        roadmap.getId()
                );

        return RoadmapResponse.fromEntity(
                roadmap,
                steps,
                message
        );
    }

    // ==================================================
    // 19. Build roadmap step responses
    // ==================================================

    private List<RoadmapStepResponse> buildStepResponses(
            Long roadmapId) {

        List<RoadmapStep> steps =
                roadmapStepRepository
                        .findByRoadmap_IdOrderByStepOrderAsc(
                                roadmapId
                        );

        if (steps.isEmpty()) {
            return List.of();
        }

        // Collect unique skill IDs

        Set<Long> skillIds = new HashSet<>();

        for (RoadmapStep step : steps) {

            if (step.getSkill() != null) {

                skillIds.add(
                        step.getSkill().getId()
                );
            }
        }

        // Retrieve resources for all skills together

        Map<Long, List<LearningResourceResponse>>
                resourcesBySkill =
                getResourcesGroupedBySkill(
                        skillIds
                );

        List<RoadmapStepResponse> responses =
                new ArrayList<>();

        for (RoadmapStep step : steps) {

            List<LearningResourceResponse> resources =
                    List.of();

            if (step.getSkill() != null) {

                resources = resourcesBySkill
                        .getOrDefault(
                                step.getSkill().getId(),
                                List.of()
                        );
            }

            RoadmapStepResponse response =
                    RoadmapStepResponse.fromEntity(
                            step,
                            resources
                    );

            responses.add(response);
        }

        return List.copyOf(responses);
    }

    // ==================================================
    // 20. Group learning resources by skill
    // ==================================================

    private Map<Long, List<LearningResourceResponse>>
            getResourcesGroupedBySkill(
                    Collection<Long> skillIds) {

        if (skillIds == null || skillIds.isEmpty()) {
            return Map.of();
        }

        List<LearningResource> resources =
                learningResourceRepository
                        .findActiveResourcesBySkillIds(
                                skillIds
                        );

        Map<Long, List<LearningResourceResponse>>
                groupedResources = new HashMap<>();

        for (LearningResource resource : resources) {

            Long skillId = resource
                    .getSkill()
                    .getId();

            LearningResourceResponse response =
                    LearningResourceResponse.fromEntity(
                            resource
                    );

            groupedResources
                    .computeIfAbsent(
                            skillId,
                            key -> new ArrayList<>()
                    )
                    .add(response);
        }

        return groupedResources;
    }

    // ==================================================
    // 21. Retrieve completed step counts
    // ==================================================

    private Map<Long, Long> getCompletedStepCounts(
            Collection<Long> roadmapIds) {

        if (roadmapIds == null
                || roadmapIds.isEmpty()) {

            return Map.of();
        }

        List<Object[]> results = entityManager
                .createQuery("""
                        SELECT rs.roadmap.id, COUNT(rs)
                        FROM RoadmapStep rs
                        WHERE rs.roadmap.id IN :roadmapIds
                        AND rs.status = :status
                        GROUP BY rs.roadmap.id
                        """, Object[].class)
                .setParameter(
                        "roadmapIds",
                        roadmapIds
                )
                .setParameter(
                        "status",
                        RoadmapStep.StepStatus.COMPLETED
                )
                .getResultList();

        Map<Long, Long> counts = new HashMap<>();

        for (Object[] row : results) {

            Long roadmapId = (Long) row[0];

            Long completedCount = (Long) row[1];

            counts.put(
                    roadmapId,
                    completedCount
            );
        }

        return counts;
    }

    // ==================================================
    // 22. Verify roadmap ownership
    // ==================================================

    private Roadmap getOwnedRoadmap(
            Long userId,
            Long roadmapId) {

        validateUserId(userId);

        validateId(
                roadmapId,
                "Invalid roadmap ID"
        );

        return roadmapRepository
                .findByIdAndAssessment_User_Id(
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
    // 23. Validate authenticated user ID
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
    // 24. Validate request IDs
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