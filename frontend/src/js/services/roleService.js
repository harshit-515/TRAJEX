import { API_ENDPOINTS } from './apiConfig.js';
import {
    apiRequest,
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// Fetch all available job roles
export async function fetchJobRoles() {
    return apiRequest(API_ENDPOINTS.ROLES.ALL, {
        method: 'GET',
        auth: false
    });
}

// Fetch skills required for a job role
export async function fetchRoleSkills(roleId) {
    const id = Number(roleId);

    if (!Number.isSafeInteger(id) || id <= 0) {
        throw new Error('Invalid job role.');
    }

    return apiRequest(API_ENDPOINTS.ROLES.SKILLS_BY_ID(id), {
        method: 'GET',
        auth: false
    });
}

// Update the authenticated user's target job role
export async function updateTargetRole(roleId) {
    const id = Number(roleId);

    if (!Number.isSafeInteger(id) || id <= 0) {
        throw new Error('Please select a valid job role.');
    }

    try {
        return await apiRequest(
            API_ENDPOINTS.USER.UPDATE_TARGET_ROLE,
            {
                method: 'PUT',
                auth: true,
                body: {
                    jobRoleId: id
                }
            }
        );
    } catch (error) {
        if (error.status === 401 || !isLoggedIn()) {
            logoutAndRedirect();
        }

        throw error;
    }
}