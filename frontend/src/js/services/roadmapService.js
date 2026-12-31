import { API_ENDPOINTS } from './apiConfig.js';

import {
    apiRequest,
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Authenticated roadmap requests
// ==================================================

async function roadmapRequest(url, options = {}) {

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
// 2. Validate roadmap ID
// ==================================================

function validateRoadmapId(roadmapId) {

    const id = Number(roadmapId);

    if (!Number.isSafeInteger(id) || id <= 0) {

        throw new Error('Invalid roadmap ID.');
    }

    return id;
}

// ==================================================
// 3. Generate personalized roadmap
// ==================================================

export async function generateRoadmap() {

    return roadmapRequest(
        API_ENDPOINTS.ROADMAPS.GENERATE,
        {
            method: 'POST'
        }
    );
}

// ==================================================
// 4. Fetch current roadmap
// ==================================================

export async function getCurrentRoadmap() {

    return roadmapRequest(
        API_ENDPOINTS.ROADMAPS.CURRENT,
        {
            method: 'GET'
        }
    );
}

// ==================================================
// 5. Fetch roadmap by ID
// ==================================================

export async function getRoadmapById(roadmapId) {

    const id = validateRoadmapId(roadmapId);

    return roadmapRequest(
        API_ENDPOINTS.ROADMAPS.BY_ID(id)
    );
}

// ==================================================
// 6. Fetch roadmap steps
// ==================================================

export async function getRoadmapSteps(roadmapId) {

    const id = validateRoadmapId(roadmapId);

    return roadmapRequest(
        API_ENDPOINTS.ROADMAPS.STEPS(id)
    );
}

// ==================================================
// 7. Fetch roadmap history
// ==================================================

export async function getRoadmapHistory() {

    return roadmapRequest(
        API_ENDPOINTS.ROADMAPS.HISTORY
    );
}

// ==================================================
// 8. Fetch learning resources for a roadmap step
// ==================================================

export async function getStepResources(stepId) {

    const id = Number(stepId);

    if (!Number.isSafeInteger(id) || id <= 0) {

        throw new Error('Invalid roadmap step ID.');
    }

    const resources = await roadmapRequest(
        API_ENDPOINTS.ROADMAPS.RESOURCES(id),
        {
            method: 'GET'
        }
    );

    if (!Array.isArray(resources)) {

        throw new Error(
            'Invalid learning resources response.'
        );
    }

    return [...resources].sort(
        (a, b) =>
            Number(a.displayOrder) -
            Number(b.displayOrder)
    );
}