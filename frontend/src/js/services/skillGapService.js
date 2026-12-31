import { API_ENDPOINTS } from './apiConfig.js';

import {
    apiRequest,
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Authenticated skill gap request
// ==================================================

async function skillGapRequest(url) {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        throw new Error('Please log in again.');
    }

    try {

        return await apiRequest(url, {
            method: 'GET',
            auth: true
        });

    } catch (error) {

        if (error.status === 401 || !isLoggedIn()) {

            logoutAndRedirect();
        }

        throw error;
    }
}

// ==================================================
// 2. Fetch latest skill gap analysis
// ==================================================

export async function getLatestSkillGap() {

    return skillGapRequest(
        API_ENDPOINTS.SKILL_GAPS.LATEST
    );
}

// ==================================================
// 3. Fetch skill gaps for a specific assessment
// ==================================================

export async function getSkillGapByAssessment(
    assessmentId
) {

    const id = Number(assessmentId);

    if (!Number.isSafeInteger(id) || id <= 0) {

        throw new Error('Invalid assessment ID.');
    }

    return skillGapRequest(
        API_ENDPOINTS.SKILL_GAPS.BY_ASSESSMENT(id)
    );
}