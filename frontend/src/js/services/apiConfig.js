// ==================================================
// TRAJEX - Central API Configuration
// ==================================================

export const API_BASE_URL = "http://localhost:8080/api";

// ==================================================
// Request configuration
// ==================================================

export const API_CONFIG = Object.freeze({

    BASE_URL: API_BASE_URL,

    TIMEOUT: 15000,

    AI_TIMEOUT: 75000,

    CONTENT_TYPE: "application/json"

});

// ==================================================
// API endpoints
// ==================================================

export const API_ENDPOINTS = Object.freeze({

    // ==============================================
    // 1. Health Check
    // ==============================================

    HEALTH: `${API_BASE_URL}/health`,

    // ==============================================
    // 2. Authentication
    // ==============================================

    AUTH: {

        REGISTER: `${API_BASE_URL}/auth/register`,

        LOGIN: `${API_BASE_URL}/auth/login`,

        FORGOT_PASSWORD:
            `${API_BASE_URL}/auth/forgot-password`,

        RESET_PASSWORD:
            `${API_BASE_URL}/auth/reset-password`

    },

    // ==============================================
    // 3. User Management
    // ==============================================

    USER: {

        PROFILE: `${API_BASE_URL}/users/me`,

        UPDATE_PROFILE: `${API_BASE_URL}/users/me`,

        UPDATE_TARGET_ROLE:
            `${API_BASE_URL}/users/me/target-role`

    },

    // ==============================================
    // 4. Job Roles
    // ==============================================

    ROLES: {

        ALL: `${API_BASE_URL}/roles`,

        BY_ID: (id) =>
            `${API_BASE_URL}/roles/${encodeURIComponent(id)}`,

        BY_CODE: (code) =>
            `${API_BASE_URL}/roles/code/${encodeURIComponent(code)}`,

        SKILLS_BY_ID: (id) =>
            `${API_BASE_URL}/roles/${encodeURIComponent(id)}/skills`,

        SKILLS_BY_CODE: (code) =>
            `${API_BASE_URL}/roles/code/${encodeURIComponent(code)}/skills`

    },

    // ==============================================
    // 5. Skills
    // ==============================================

    SKILLS: {

        ALL: `${API_BASE_URL}/skills`,

        BY_ID: (id) =>
            `${API_BASE_URL}/skills/${encodeURIComponent(id)}`,

        BY_CODE: (code) =>
            `${API_BASE_URL}/skills/code/${encodeURIComponent(code)}`

    },

    // ==============================================
    // 6. Assessments
    // ==============================================

    ASSESSMENTS: {

    START: `${API_BASE_URL}/assessments/start`,

    BY_ID: (id) =>
        `${API_BASE_URL}/assessments/${encodeURIComponent(id)}`,

    QUESTIONS: (id) =>
        `${API_BASE_URL}/assessments/${encodeURIComponent(id)}/questions`,

    SUBMIT: (id) =>
        `${API_BASE_URL}/assessments/${encodeURIComponent(id)}/submit`,

    RESULT: (id) =>
        `${API_BASE_URL}/assessments/${encodeURIComponent(id)}/results`,

    HISTORY: `${API_BASE_URL}/assessments/history`,

    ABANDON: (id) =>
        `${API_BASE_URL}/assessments/${encodeURIComponent(id)}/abandon`

},

    // ==============================================
    // 7. Skill Gap Analysis
    // ==============================================

    SKILL_GAPS: {

        LATEST: `${API_BASE_URL}/skill-gaps/latest`,

        BY_ASSESSMENT: (id) =>
            `${API_BASE_URL}/skill-gaps/assessment/${encodeURIComponent(id)}`

    },

    // ==============================================
    // 8. Personalized Roadmaps
    // ==============================================

    ROADMAPS: {

        GENERATE: `${API_BASE_URL}/roadmaps/generate`,

        CURRENT: `${API_BASE_URL}/roadmaps/current`,

        BY_ID: (id) =>
            `${API_BASE_URL}/roadmaps/${encodeURIComponent(id)}`,

        STEPS: (id) =>
            `${API_BASE_URL}/roadmaps/${encodeURIComponent(id)}/steps`,

        HISTORY: `${API_BASE_URL}/roadmaps/history`,

        RESOURCES: (stepId) =>
            `${API_BASE_URL}/roadmaps/steps/${encodeURIComponent(stepId)}/resources`

    },

    // ==============================================
    // 9. Progress Tracking
    // ==============================================

    PROGRESS: {

        DASHBOARD: `${API_BASE_URL}/progress/dashboard`,

        CURRENT: `${API_BASE_URL}/progress/current`,

        START_STEP: (stepId) =>
            `${API_BASE_URL}/progress/steps/${encodeURIComponent(stepId)}/start`,

        COMPLETE_STEP: (stepId) =>
            `${API_BASE_URL}/progress/steps/${encodeURIComponent(stepId)}/complete`,

        STEP_DETAILS: (stepId) =>
            `${API_BASE_URL}/progress/steps/${encodeURIComponent(stepId)}`,

        ROADMAP: (roadmapId) =>
            `${API_BASE_URL}/progress/roadmaps/${encodeURIComponent(roadmapId)}`,

        ALL_STEPS: (roadmapId) =>
            `${API_BASE_URL}/progress/roadmaps/${encodeURIComponent(roadmapId)}/steps`,

        NEXT_STEP: (roadmapId) =>
            `${API_BASE_URL}/progress/roadmaps/${encodeURIComponent(roadmapId)}/next-step`

    },

    // ==============================================
    // 10. AI Career Coach
    // ==============================================

    AI: {

        COACH: `${API_BASE_URL}/ai/coach`

    }

});

export default API_ENDPOINTS;