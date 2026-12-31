import {
    fetchUserProfile
} from './profileService.js';

import {
    getAssessmentHistory
} from './assessmentService.js';

import {
    getSkillGapByAssessment
} from './skillGapService.js';

import {
    getCurrentRoadmap,
    getRoadmapSteps
} from './roadmapService.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Fetch current roadmap
// ==================================================

async function fetchDashboardRoadmap(roleId) {

    if (!roleId) {
        return null;
    }

    let roadmap;

    try {

        roadmap = await getCurrentRoadmap();

    } catch (error) {

        if (error.status === 404) {
            return null;
        }

        throw error;
    }

    if (!roadmap) {
        return null;
    }

    if (Number(roadmap.jobRoleId) !== Number(roleId)) {
        return null;
    }

    if (
        !Array.isArray(roadmap.steps) ||
        (
            roadmap.steps.length === 0 &&
            Number(roadmap.totalSteps) > 0
        )
    ) {

        const steps = await getRoadmapSteps(
            roadmap.roadmapId
        );

        roadmap = {
            ...roadmap,
            steps
        };
    }

    if (!Array.isArray(roadmap.steps)) {
        throw new Error('Invalid roadmap steps.');
    }

    return {
        ...roadmap,

        steps: [...roadmap.steps].sort(
            (a, b) => a.stepOrder - b.stepOrder
        )
    };
}

// ==================================================
// 2. Fetch assessment history for target role
// ==================================================

async function fetchDashboardAssessments(roleId) {

    if (!roleId) {
        return [];
    }

    const history = await getAssessmentHistory();

    if (!Array.isArray(history)) {
        throw new Error('Invalid assessment history.');
    }

    return history

        .filter(assessment =>

            assessment.status === 'COMPLETED' &&

            Number(assessment.jobRoleId) ===
            Number(roleId)
        )

        .sort((a, b) =>

            new Date(a.submittedAt).getTime() -
            new Date(b.submittedAt).getTime()
        );
}

// ==================================================
// 3. Fetch complete dashboard data
// ==================================================

export async function loadDashboardData() {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        throw new Error('Please log in again.');
    }

    const user = await fetchUserProfile();

    const roleId = user.targetJobRole?.id;

    const errors = [];

    const [assessmentResponse, roadmapResponse] =
        await Promise.allSettled([

            fetchDashboardAssessments(roleId),

            fetchDashboardRoadmap(roleId)
        ]);

    if (!isLoggedIn()) {

        logoutAndRedirect();

        throw new Error('Your session has expired.');
    }

    // Assessment history

    let assessments = [];

    if (assessmentResponse.status === 'fulfilled') {

        assessments = assessmentResponse.value;

    } else {

        errors.push('Assessment history');
    }

    // Personalized roadmap

    let roadmap = null;

    if (roadmapResponse.status === 'fulfilled') {

        roadmap = roadmapResponse.value;

    } else {

        errors.push('Roadmap');
    }

    // Latest completed assessment

    const latestAssessment =
        assessments.length > 0
            ? assessments[assessments.length - 1]
            : null;

    // Latest skill gap analysis

    let skillGap = null;

    if (latestAssessment) {

        try {

            skillGap = await getSkillGapByAssessment(
                latestAssessment.assessmentId
            );

        } catch (error) {

            if (!isLoggedIn()) {

                logoutAndRedirect();

                throw error;
            }

            errors.push('Skill gap analysis');
        }
    }

    // Roadmap steps

    const steps = roadmap?.steps || [];

    const completedSteps = steps.filter(
        step => step.status === 'COMPLETED'
    );

    const pendingSteps = steps.filter(
        step => step.status !== 'COMPLETED'
    );

    const nextStep = pendingSteps[0] || null;

    // Real skill scores

    const skills = Array.isArray(skillGap?.skillGaps)

        ? [...skillGap.skillGaps].sort(

            (a, b) =>

                Number(b.achievedScore) -
                Number(a.achievedScore)
        )

        : [];

    return {

        user,

        targetRole:
            user.targetJobRole || null,

        assessments,

        latestAssessment,

        assessmentCount:
            assessments.length,

        assessmentScore:
            latestAssessment?.scorePercentage ?? null,

        skillGap,

        skills,

        jobReadiness:
            skillGap?.jobReadinessPercentage ?? null,

        readinessLevel:
            skillGap?.readinessLevel ?? null,

        roadmap,

        steps,

        completedSteps,

        pendingSteps,

        nextStep,

        totalSteps:
            roadmap?.totalSteps ?? 0,

        completedCount:
            roadmap?.completedSteps ?? 0,

        remainingCount:
            roadmap?.remainingSteps ?? 0,

        progressPercentage:
            roadmap?.progressPercentage ?? null,

        estimatedDays:
            roadmap?.estimatedDays ?? null,

        errors
    };
}