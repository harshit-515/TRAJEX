import {
    API_ENDPOINTS
} from './apiConfig.js';

import {
    apiRequest,
    getProfile,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Retrieve authenticated user profile
// ==================================================

export async function fetchUserProfile() {

    try {

        const user = await getProfile();

        return user;

    } catch (error) {

        if (error.status === 401) {

            logoutAndRedirect();
        }

        throw error;
    }
}

// ==================================================
// 2. Update authenticated user profile
// ==================================================

export async function updateUserProfile(fullName) {

    const cleanedName = fullName.trim();

    if (cleanedName.length < 2) {

        throw new Error(
            'Full name must contain at least 2 characters.'
        );
    }

    if (cleanedName.length > 100) {

        throw new Error(
            'Full name cannot exceed 100 characters.'
        );
    }

    try {

        const response = await apiRequest(

            API_ENDPOINTS.USER.UPDATE_PROFILE,

            {
                method: 'PUT',

                body: {
                    fullName: cleanedName
                }
            }
        );

        return response;

    } catch (error) {

        if (error.status === 401) {

            logoutAndRedirect();
        }

        throw error;
    }
}

// ==================================================
// 3. Retrieve target job role name
// ==================================================

export function getTargetRoleName(user) {

    return user?.targetJobRole?.name
        || 'Not selected';
}

// ==================================================
// 4. Format account creation date
// ==================================================

export function formatProfileDate(dateValue) {

    if (!dateValue) {
        return 'Not available';
    }

    const date = new Date(dateValue);

    if (Number.isNaN(date.getTime())) {
        return 'Not available';
    }

    return date.toLocaleDateString('en-IN', {

        day: 'numeric',

        month: 'long',

        year: 'numeric'

    });
}

// ==================================================
// 5. Update dashboard username
// ==================================================

export function updateDashboardUsername(fullName) {

    const userName = document.getElementById(
        'authenticated-user-name'
    );

    if (userName) {

        userName.textContent =
            fullName || 'Student';
    }
}