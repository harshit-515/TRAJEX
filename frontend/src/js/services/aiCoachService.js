import {
    API_CONFIG,
    API_ENDPOINTS
} from './apiConfig.js';

import {
    apiRequest,
    isLoggedIn,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// 1. Validate AI message
// ==================================================

function validateMessage(message) {

    if (typeof message !== 'string') {

        throw new Error('Invalid message.');
    }

    const trimmedMessage = message.trim();

    if (!trimmedMessage) {

        throw new Error('Please enter a message.');
    }

    if (trimmedMessage.length > 2000) {

        throw new Error(
            'Message must not exceed 2000 characters.'
        );
    }

    return trimmedMessage;
}

// ==================================================
// 2. Send message to AI Career Coach
// ==================================================

export async function sendCoachMessage(message) {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        throw new Error('Please log in again.');
    }

    const validatedMessage = validateMessage(message);

    try {

        const response = await apiRequest(
            API_ENDPOINTS.AI.COACH,
            {
                method: 'POST',

                auth: true,

                timeout: API_CONFIG.AI_TIMEOUT,

                body: {
                    message: validatedMessage
                }
            }
        );

        if (
            !response ||
            typeof response.reply !== 'string' ||
            !response.reply.trim()
        ) {

            throw new Error(
                'The AI coach returned an empty response.'
            );
        }

        return {
            reply: response.reply,

            jobRoleName:
                response.jobRoleName || null,

            recommendations:
                Array.isArray(response.recommendations)
                    ? response.recommendations
                    : [],

            suggestedQuestions:
                Array.isArray(response.suggestedQuestions)
                    ? response.suggestedQuestions
                    : [],

            personalized:
                response.personalized === true,

            generatedAt:
                response.generatedAt || null
        };

    } catch (error) {

        if (
            error.status === 401 ||
            !isLoggedIn()
        ) {

            logoutAndRedirect();

            throw new Error('Your session has expired.');
        }

        throw error;
    }
}