package com.trajex.backend.skillgap;

import com.trajex.backend.assessment.Assessment;
import com.trajex.backend.assessment.AssessmentRepository;
import com.trajex.backend.jobrole.JobRole;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SkillGapService {

    private static final BigDecimal HUNDRED =
            BigDecimal.valueOf(100);

    private static final BigDecimal WEAK_GAP_THRESHOLD =
            BigDecimal.valueOf(20);

    private static final BigDecimal JOB_READY_THRESHOLD =
            BigDecimal.valueOf(90);

    private static final BigDecimal ALMOST_READY_THRESHOLD =
            BigDecimal.valueOf(75);

    private static final BigDecimal DEVELOPING_THRESHOLD =
            BigDecimal.valueOf(50);

    private final SkillGapRepository skillGapRepository;

    private final AssessmentRepository assessmentRepository;

    public SkillGapService(
            SkillGapRepository skillGapRepository,
            AssessmentRepository assessmentRepository) {

        this.skillGapRepository = skillGapRepository;
        this.assessmentRepository = assessmentRepository;
    }

    // ==========================================
    // 1. GET LATEST SKILL GAP ANALYSIS
    // ==========================================

    public SkillGapAnalysisResponse getLatestSkillGapAnalysis(
            Long userId) {

        Long jobRoleId = skillGapRepository
                .findTargetJobRoleId(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Please select a target job role first"
                        )
                );

        Long assessmentId = skillGapRepository
                .findLatestCompletedAssessmentId(
                        userId,
                        jobRoleId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No completed assessment found "
                                        + "for the selected job role"
                        )
                );

        return getSkillGapAnalysis(
                userId,
                assessmentId
        );
    }

    // ==========================================
    // 2. GET ANALYSIS FOR A SPECIFIC ASSESSMENT
    // ==========================================

    public SkillGapAnalysisResponse getSkillGapAnalysis(
            Long userId,
            Long assessmentId) {

        Assessment assessment = assessmentRepository
                .findByIdAndUser_Id(
                        assessmentId,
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
                    "Assessment must be completed before analysis"
            );
        }

        JobRole jobRole = assessment.getJobRole();

        List<SkillGapRepository.SkillGapData> skillData =
                skillGapRepository.findSkillGapData(
                        userId,
                        assessmentId
                );

        if (skillData.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No skill data found for this assessment"
            );
        }

        long requiredSkillCount =
                skillGapRepository.countRequiredSkills(
                        jobRole.getId()
                );

        if (skillData.size() != requiredSkillCount) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Incomplete skill information"
            );
        }

        // ==========================================
        // 3. INITIALIZE ANALYSIS VARIABLES
        // ==========================================

        List<SkillGapResponse> skillGaps = new ArrayList<>();

        int strongSkills = 0;

        int improvementNeededSkills = 0;

        int weakSkills = 0;

        BigDecimal totalRequiredScore = BigDecimal.ZERO;

        BigDecimal totalAchievedScore = BigDecimal.ZERO;

        // ==========================================
        // 4. CALCULATE INDIVIDUAL SKILL GAPS
        // ==========================================

        for (SkillGapRepository.SkillGapData data : skillData) {

            if (data.achievedScore() == null) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Missing assessment result for skill: "
                                + data.skillName()
                );
            }

            BigDecimal requiredScore =
                    BigDecimal.valueOf(data.requiredScore());

            BigDecimal achievedScore =
                    data.achievedScore();

            BigDecimal gapScore = calculateSkillGap(
                    requiredScore,
                    achievedScore
            );

            String status = determineSkillStatus(gapScore);

            String priority = determinePriority(gapScore);

            // Count skill categories
            switch (status) {

                case "STRONG" -> strongSkills++;

                case "IMPROVEMENT_NEEDED" ->
                        improvementNeededSkills++;

                case "WEAK" -> weakSkills++;

                default -> throw new IllegalStateException(
                        "Unknown skill status"
                );
            }

            // Add required score
            totalRequiredScore =
                    totalRequiredScore.add(requiredScore);

            // Cap achieved score at required score
            BigDecimal cappedScore =
                    achievedScore.min(requiredScore);

            totalAchievedScore =
                    totalAchievedScore.add(cappedScore);

            // Create individual skill response
            SkillGapResponse skillGap = new SkillGapResponse(
                    data.skillId(),
                    data.skillCode(),
                    data.skillName(),
                    data.requiredScore(),
                    achievedScore,
                    gapScore,
                    status,
                    priority
            );

            skillGaps.add(skillGap);
        }

        // ==========================================
        // 5. SORT SKILLS BY HIGHEST GAP
        // ==========================================

                skillGaps.sort((first, second) -> {

            int gapComparison = second.gapScore()
                    .compareTo(first.gapScore());

            if (gapComparison != 0) {
                return gapComparison;
            }

            return first.skillName()
                    .compareTo(second.skillName());
        });

        // ==========================================
        // 6. CALCULATE JOB READINESS
        // ==========================================

        BigDecimal jobReadinessPercentage =
                calculateJobReadiness(
                        totalAchievedScore,
                        totalRequiredScore
                );

        String readinessLevel =
                determineReadinessLevel(
                        jobReadinessPercentage
                );

        // ==========================================
        // 7. RETURN COMPLETE ANALYSIS
        // ==========================================

        return new SkillGapAnalysisResponse(
                assessment.getId(),
                jobRole.getId(),
                jobRole.getCode(),
                jobRole.getName(),
                skillGaps.size(),
                strongSkills,
                improvementNeededSkills,
                weakSkills,
                assessment.getScorePercentage(),
                jobReadinessPercentage,
                readinessLevel,
                skillGaps,
                assessment.getSubmittedAt(),
                "Skill gap analysis generated successfully"
        );
    }

    // ==========================================
    // 8. CALCULATE SKILL GAP
    // ==========================================

    private BigDecimal calculateSkillGap(
            BigDecimal requiredScore,
            BigDecimal achievedScore) {

        return requiredScore
                .subtract(achievedScore)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // ==========================================
    // 9. DETERMINE SKILL STATUS
    // ==========================================

    private String determineSkillStatus(
            BigDecimal gapScore) {

        if (gapScore.compareTo(BigDecimal.ZERO) == 0) {

            return "STRONG";
        }

        if (gapScore.compareTo(WEAK_GAP_THRESHOLD) <= 0) {

            return "IMPROVEMENT_NEEDED";
        }

        return "WEAK";
    }

    // ==========================================
    // 10. DETERMINE LEARNING PRIORITY
    // ==========================================

    private String determinePriority(
            BigDecimal gapScore) {

        if (gapScore.compareTo(BigDecimal.ZERO) == 0) {

            return "LOW";
        }

        if (gapScore.compareTo(WEAK_GAP_THRESHOLD) <= 0) {

            return "MEDIUM";
        }

        return "HIGH";
    }

    // ==========================================
    // 11. CALCULATE JOB READINESS PERCENTAGE
    // ==========================================

    private BigDecimal calculateJobReadiness(
            BigDecimal totalAchievedScore,
            BigDecimal totalRequiredScore) {

        if (totalRequiredScore.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid required skill score configuration"
            );
        }

        return totalAchievedScore
                .multiply(HUNDRED)
                .divide(
                        totalRequiredScore,
                        2,
                        RoundingMode.HALF_UP
                )
                .min(HUNDRED);
    }

    // ==========================================
    // 12. DETERMINE READINESS LEVEL
    // ==========================================

    private String determineReadinessLevel(
            BigDecimal readinessPercentage) {

        if (readinessPercentage.compareTo(
                JOB_READY_THRESHOLD) >= 0) {

            return "JOB_READY";
        }

        if (readinessPercentage.compareTo(
                ALMOST_READY_THRESHOLD) >= 0) {

            return "ALMOST_READY";
        }

        if (readinessPercentage.compareTo(
                DEVELOPING_THRESHOLD) >= 0) {

            return "DEVELOPING";
        }

        return "BEGINNER";
    }
}