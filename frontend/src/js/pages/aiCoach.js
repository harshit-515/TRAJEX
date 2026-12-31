import {
    sendCoachMessage
} from '../services/aiCoachService.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

// ==================================================
// 1. Default suggested questions
// ==================================================

const DEFAULT_QUESTIONS = [

    'What should I learn next?',

    'Analyze my weak skills.',

    'How can I improve my job readiness?',

    'Create a study plan for this week.'
];

// ==================================================
// 2. Initialize AI Career Coach
// ==================================================

export function initAiCoach() {

    const dashboard = document.getElementById(
        'dashboard-main'
    );

    if (!dashboard || !isLoggedIn()) {
        return;
    }

    // Prevent duplicate initialization

    if (document.getElementById('ai-coach-root')) {
        return;
    }

    const root = document.createElement('div');

    root.id = 'ai-coach-root';

    root.innerHTML = `

        <button
            type="button"
            class="ai-floating-btn"
            id="ai-open-btn"
            aria-label="Open AI Career Coach"
            aria-controls="ai-chat-panel"
            aria-expanded="false">

            <svg
                width="23"
                height="23"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true">

                <path d="M12 3L14.5 9.5L21 12L14.5 14.5L12 21L9.5 14.5L3 12L9.5 9.5Z"/>

                <path d="M19 2V6M17 4H21"/>

            </svg>

            <span>AI Coach</span>

        </button>

        <section
            class="ai-chat-panel"
            id="ai-chat-panel"
            role="dialog"
            aria-labelledby="ai-chat-title"
            aria-modal="false"
            hidden>

            <div class="ai-chat-header">

                <div class="ai-header-left">

                    <div class="ai-header-avatar">
                        ✦
                    </div>

                    <div>

                        <h3 id="ai-chat-title">
                            TRAJEX AI Coach
                        </h3>

                        <span class="ai-header-subtitle">
                            Powered by Gemini
                        </span>

                    </div>

                </div>

                <div class="ai-header-actions">

                    <button
                        type="button"
                        id="ai-clear-btn"
                        class="ai-icon-btn"
                        title="Clear conversation"
                        aria-label="Clear conversation">

                        ↻

                    </button>

                    <button
                        type="button"
                        id="ai-close-btn"
                        class="ai-icon-btn"
                        title="Close AI Coach"
                        aria-label="Close AI Coach">

                        ×

                    </button>

                </div>

            </div>

            <div
                class="ai-chat-messages"
                id="ai-chat-messages"
                role="log"
                aria-live="polite"
                aria-relevant="additions">
            </div>

            <div
                class="ai-suggestions"
                id="ai-suggestions">
            </div>

            <div
                id="ai-chat-error"
                class="ai-chat-error"
                role="alert"
                hidden>
            </div>

            <form
                class="ai-input-form"
                id="ai-input-form">

                <div class="ai-input-wrapper">

                    <textarea
                        id="ai-message-input"
                        class="ai-message-input"
                        placeholder="Ask me anything about your career..."
                        aria-label="Message AI Career Coach"
                        maxlength="2000"
                        rows="1"
                        required>
                    </textarea>

                    <button
                        type="submit"
                        id="ai-send-btn"
                        class="ai-send-btn"
                        aria-label="Send message"
                        disabled>

                        <svg
                            width="20"
                            height="20"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            stroke-width="2"
                            stroke-linecap="round"
                            stroke-linejoin="round"
                            aria-hidden="true">

                            <path d="M22 2L11 13"/>

                            <path d="M22 2L15 22L11 13L2 9Z"/>

                        </svg>

                    </button>

                </div>

                <div class="ai-input-footer">

                    <span>
                        AI can make mistakes. Verify important advice.
                    </span>

                    <span id="ai-character-count">
                        0/2000
                    </span>

                </div>

            </form>

        </section>
    `;

    document.body.appendChild(root);

    // ==================================================
    // 3. DOM references
    // ==================================================

    const openButton = document.getElementById(
        'ai-open-btn'
    );

    const closeButton = document.getElementById(
        'ai-close-btn'
    );

    const clearButton = document.getElementById(
        'ai-clear-btn'
    );

    const panel = document.getElementById(
        'ai-chat-panel'
    );

    const messages = document.getElementById(
        'ai-chat-messages'
    );

    const suggestions = document.getElementById(
        'ai-suggestions'
    );

    const form = document.getElementById(
        'ai-input-form'
    );

    const input = document.getElementById(
        'ai-message-input'
    );

    const sendButton = document.getElementById(
        'ai-send-btn'
    );

    const characterCount = document.getElementById(
        'ai-character-count'
    );

    const errorBox = document.getElementById(
        'ai-chat-error'
    );

    let busy = false;

    input.value = '';

    // ==================================================
    // 4. Scroll to latest message
    // ==================================================

    function scrollToBottom() {

        requestAnimationFrame(() => {

            messages.scrollTop = messages.scrollHeight;
        });
    }

    // ==================================================
    // 5. Display errors
    // ==================================================

    function showError(message) {

        errorBox.textContent = message;

        errorBox.hidden = false;
    }

    function clearError() {

        errorBox.textContent = '';

        errorBox.hidden = true;
    }

    // ==================================================
    // 6. Format message time
    // ==================================================

    function getMessageTime(dateValue) {

        const date = dateValue
            ? new Date(dateValue)
            : new Date();

        if (Number.isNaN(date.getTime())) {
            return '';
        }

        return date.toLocaleTimeString('en-IN', {

            hour: '2-digit',

            minute: '2-digit'
        });
    }

    // ==================================================
    // 7. Create chat message
    // ==================================================

    function addMessage(
        sender,
        text,
        generatedAt = null
    ) {

        const row = document.createElement('div');

        row.className =
            `ai-message-row ai-message-${sender}`;

        const bubble = document.createElement('div');

        bubble.className = 'ai-message-bubble';

        const messageText = document.createElement('div');

        messageText.className = 'ai-message-text';

        // Render user and AI content safely

        messageText.textContent = text;

        const time = document.createElement('span');

        time.className = 'ai-message-time';

        time.textContent = getMessageTime(generatedAt);

        bubble.append(messageText, time);

        row.appendChild(bubble);

        messages.appendChild(row);

        scrollToBottom();

        return bubble;
    }

    // ==================================================
    // 8. Display AI recommendations
    // ==================================================

    function addRecommendations(
        bubble,
        recommendations
    ) {

        if (
            !Array.isArray(recommendations) ||
            recommendations.length === 0
        ) {
            return;
        }

        const section = document.createElement('div');

        section.className = 'ai-recommendations';

        const heading = document.createElement('strong');

        heading.textContent = 'Recommended next steps';

        const list = document.createElement('ul');

        recommendations.forEach(recommendation => {

            if (
                typeof recommendation !== 'string' ||
                !recommendation.trim()
            ) {
                return;
            }

            const item = document.createElement('li');

            item.textContent = recommendation;

            list.appendChild(item);
        });

        if (!list.children.length) {
            return;
        }

        section.append(heading, list);

        const timestamp = bubble.querySelector(
            '.ai-message-time'
        );

        bubble.insertBefore(section, timestamp);
    }

    // ==================================================
    // 9. Display personalized response badge
    // ==================================================

    function addPersonalizationBadge(
        bubble,
        response
    ) {

        if (!response.personalized) {
            return;
        }

        const badge = document.createElement('div');

        badge.className = 'ai-personalized-badge';

        badge.textContent = response.jobRoleName
            ? `✦ Personalized for ${response.jobRoleName}`
            : '✦ Personalized guidance';

        bubble.prepend(badge);
    }

    // ==================================================
    // 10. Suggested questions
    // ==================================================

    function renderSuggestions(questions) {

        suggestions.replaceChildren();

        const validQuestions = questions.filter(
            question =>
                typeof question === 'string' &&
                question.trim().length > 0 &&
                question.length <= 2000
        );

        validQuestions.slice(0, 4).forEach(question => {

            const button = document.createElement('button');

            button.type = 'button';

            button.className = 'ai-suggestion-btn';

            button.textContent = question;

            button.disabled = busy;

            button.addEventListener('click', () => {

                if (busy) {
                    return;
                }

                input.value = question;

                updateInput();

                form.requestSubmit();
            });

            suggestions.appendChild(button);
        });

        suggestions.hidden =
            suggestions.children.length === 0;
    }

    // ==================================================
    // 11. Typing indicator
    // ==================================================

    function showTyping() {

        const typing = document.createElement('div');

        typing.id = 'ai-typing';

        typing.className =
            'ai-message-row ai-message-assistant';

        typing.innerHTML = `
            <div class="ai-typing-bubble"
                 role="status"
                 aria-label="AI Coach is thinking">

                <span></span>
                <span></span>
                <span></span>

            </div>
        `;

        messages.appendChild(typing);

        scrollToBottom();
    }

    function hideTyping() {

        document.getElementById(
            'ai-typing'
        )?.remove();
    }

    // ==================================================
    // 12. Update input field
    // ==================================================

    function updateInput() {

        const length = input.value.length;

        characterCount.textContent =
            `${length}/2000`;

        input.style.height = 'auto';

        input.style.height =
            `${Math.min(input.scrollHeight, 120)}px`;

        sendButton.disabled =
            busy || !input.value.trim();
    }

    // ==================================================
    // 13. Welcome message
    // ==================================================

    function showWelcome() {

        const userName = document.getElementById(
            'authenticated-user-name'
        )?.textContent.trim();

        const greeting =
            userName && userName !== 'Student'
                ? `Hi ${userName}!`
                : 'Hello!';

        addMessage(
            'assistant',

            `${greeting} I'm your TRAJEX AI Career Coach.

I can help you understand your assessment results, identify weak skills, plan your learning and prepare for your target job role.

What would you like to work on today?`
        );

        renderSuggestions(DEFAULT_QUESTIONS);
    }

    // ==================================================
    // 14. Open AI Coach
    // ==================================================

    function openCoach() {

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        panel.hidden = false;

        openButton.setAttribute(
            'aria-expanded',
            'true'
        );

        openButton.hidden = true;

        if (!messages.children.length) {

            showWelcome();
        }

        updateInput();

        input.focus();

        scrollToBottom();
    }

    // ==================================================
    // 15. Close AI Coach
    // ==================================================

    function closeCoach() {

        panel.hidden = true;

        openButton.hidden = false;

        openButton.setAttribute(
            'aria-expanded',
            'false'
        );

        openButton.focus();
    }

    // ==================================================
    // 16. Clear conversation
    // ==================================================

    function clearConversation() {

        if (busy) {
            return;
        }

        messages.replaceChildren();

        suggestions.replaceChildren();

        input.value = '';

        clearError();

        updateInput();

        showWelcome();

        input.focus();
    }

    // ==================================================
    // 17. Get error message
    // ==================================================

    function getErrorMessage(error) {

        if (error.status === 400) {

            return 'Please enter a valid career-related question.';
        }

        if (error.status === 403) {

            return 'You do not have permission to use AI Coach.';
        }

        if (error.status === 429) {

            return 'AI request limit reached. Please try again later.';
        }

        if (error.status === 503) {

            return 'AI Coach is temporarily unavailable.';
        }

        if (error.status === 504) {

            return 'The AI response took too long. Please try again.';
        }

        if (error.status >= 500) {

            return 'The AI service encountered an error. Please try again.';
        }

        if (
            error.name === 'AbortError' ||
            error.name === 'TimeoutError' ||
            /timeout|timed out/i.test(error.message || '')
        ) {

            return 'The request timed out. Please try again.';
        }

        return 'Unable to get a response. Check your connection and try again.';
    }

    // ==================================================
    // 18. Send message
    // ==================================================

    async function handleSend(event) {

        event.preventDefault();

        if (busy) {
            return;
        }

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        const message = input.value.trim();

        if (!message) {
            return;
        }

        if (message.length > 2000) {

            showError(
                'Message must not exceed 2000 characters.'
            );

            return;
        }

        clearError();

        busy = true;

        clearButton.disabled = true;

        sendButton.disabled = true;

        input.disabled = true;

        suggestions.replaceChildren();

        suggestions.hidden = true;

        addMessage('user', message);

        input.value = '';

        updateInput();

        showTyping();

        let nextSuggestions = DEFAULT_QUESTIONS;

        try {

            const response = await sendCoachMessage(
                message
            );

            hideTyping();

            const bubble = addMessage(
                'assistant',
                response.reply,
                response.generatedAt
            );

            addPersonalizationBadge(
                bubble,
                response
            );

            addRecommendations(
                bubble,
                response.recommendations
            );

            if (response.suggestedQuestions.length > 0) {

                nextSuggestions =
                    response.suggestedQuestions;
            }

            scrollToBottom();

        } catch (error) {

            hideTyping();

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            showError(
                getErrorMessage(error)
            );

            // Restore the message so the user can retry

            input.value = message;

        } finally {

            busy = false;

            input.disabled = false;

            clearButton.disabled = false;

            updateInput();

            renderSuggestions(nextSuggestions);

            if (!panel.hidden) {

                input.focus();
            }

            scrollToBottom();
        }
    }

    // ==================================================
    // 19. Event listeners
    // ==================================================

    openButton.addEventListener(
        'click',
        openCoach
    );

    closeButton.addEventListener(
        'click',
        closeCoach
    );

    clearButton.addEventListener(
        'click',
        clearConversation
    );

    form.addEventListener(
        'submit',
        handleSend
    );

    input.addEventListener('input', () => {

        clearError();

        updateInput();
    });

    // Enter sends a message
    // Shift + Enter creates a new line

    input.addEventListener('keydown', event => {

        if (
            event.key === 'Enter' &&
            !event.shiftKey &&
            !event.isComposing
        ) {

            event.preventDefault();

            if (!busy && input.value.trim()) {

                form.requestSubmit();
            }
        }
    });

    // Escape closes AI Coach

    document.addEventListener('keydown', event => {

        if (
            event.key === 'Escape' &&
            !panel.hidden &&
            !document.querySelector('dialog[open]')
        ) {

            closeCoach();
        }
    });
}
