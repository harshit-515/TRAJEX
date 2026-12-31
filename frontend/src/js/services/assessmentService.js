import { API_ENDPOINTS } from './apiConfig.js';

import {
    apiRequest,
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Authenticated assessment requests
// ==================================================

async function assessmentRequest(url, options = {}) {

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
// 2. Validate assessment ID
// ==================================================

function validateAssessmentId(assessmentId) {

    const id = Number(assessmentId);

    if (!Number.isSafeInteger(id) || id <= 0) {
        throw new Error('Invalid assessment ID.');
    }

    return id;
}

// ==================================================
// 3. Start or resume assessment
// ==================================================

export async function startAssessment() {

    return assessmentRequest(
        API_ENDPOINTS.ASSESSMENTS.START,
        {
            method: 'POST'
        }
    );
}

// ==================================================
// 4. Fetch assessment details
// ==================================================

export async function getAssessment(assessmentId) {

    const id = validateAssessmentId(assessmentId);

    return assessmentRequest(
        API_ENDPOINTS.ASSESSMENTS.BY_ID(id)
    );
}

// ==================================================
// 5. Fetch assessment questions
// ==================================================

export async function getAssessmentQuestions(assessmentId) {

    const id = validateAssessmentId(assessmentId);

    const questions = await assessmentRequest(
        API_ENDPOINTS.ASSESSMENTS.QUESTIONS(id)
    );

    if (!Array.isArray(questions) || questions.length === 0) {
        throw new Error('No assessment questions available.');
    }

    return [...questions].sort(
        (a, b) => a.questionOrder - b.questionOrder
    );
}

// ==================================================
// 6. Submit assessment
// ==================================================

export async function submitAssessment(
    assessmentId,
    answers
) {

    const id = validateAssessmentId(assessmentId);

    if (!Array.isArray(answers) || answers.length === 0) {
        throw new Error('Please answer the questions.');
    }

    return assessmentRequest(
        API_ENDPOINTS.ASSESSMENTS.SUBMIT(id),
        {
            method: 'POST',
            body: {
                answers
            }
        }
    );
}

// ==================================================
// 7. Fetch assessment results
// ==================================================

export async function getAssessmentResult(assessmentId) {

    const id = validateAssessmentId(assessmentId);

    return assessmentRequest(
        API_ENDPOINTS.ASSESSMENTS.RESULT(id)
    );
}

// ==================================================
// 8. Fetch assessment history
// ==================================================

export async function getAssessmentHistory() {

    return assessmentRequest(
        API_ENDPOINTS.ASSESSMENTS.HISTORY
    );
}