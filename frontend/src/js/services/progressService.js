import { API_ENDPOINTS } from './apiConfig.js';

import {
    apiRequest,
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Authenticated progress requests
// ==================================================

async function progressRequest(url, options = {}) {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        throw new Error('Please log in again.');
    }

    try {

        return await apiRequest(url, {
            ...options,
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
// 2. Validate ID
// ==================================================

function validateId(value) {

    const id = Number(value);

    if (!Number.isSafeInteger(id) || id <= 0) {

        throw new Error('Invalid progress ID.');
    }

    return id;
}

// ==================================================
// 3. Start learning step
// ==================================================

export async function startLearningStep(stepId) {

    const id = validateId(stepId);

    return progressRequest(
        API_ENDPOINTS.PROGRESS.START_STEP(id),
        {
            method: 'PUT'
        }
    );
}

// ==================================================
// 4. Complete learning step
// ==================================================

export async function completeLearningStep(stepId) {

    const id = validateId(stepId);

    return progressRequest(
        API_ENDPOINTS.PROGRESS.COMPLETE_STEP(id),
        {
            method: 'PUT'
        }
    );
}

// ==================================================
// 5. Fetch current progress
// ==================================================

export async function getCurrentProgress() {

    return progressRequest(
        API_ENDPOINTS.PROGRESS.CURRENT
    );
}

// ==================================================
// 6. Fetch dashboard progress
// ==================================================

export async function getProgressDashboard() {

    return progressRequest(
        API_ENDPOINTS.PROGRESS.DASHBOARD
    );
}

// ==================================================
// 7. Fetch individual step progress
// ==================================================

export async function getStepProgress(stepId) {

    const id = validateId(stepId);

    return progressRequest(
        API_ENDPOINTS.PROGRESS.STEP_DETAILS(id)
    );
}

// ==================================================
// 8. Fetch roadmap progress
// ==================================================

export async function getRoadmapProgress(roadmapId) {

    const id = validateId(roadmapId);

    return progressRequest(
        API_ENDPOINTS.PROGRESS.ROADMAP(id)
    );
}