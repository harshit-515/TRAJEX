import {
    displaySubmittedResult
} from './assessmentResults.js';

import {
    startAssessment,
    getAssessmentQuestions,
    submitAssessment
} from '../services/assessmentService.js';

import {
    fetchUserProfile,
    getTargetRoleName
} from '../services/profileService.js';

import {
    isLoggedIn,
    getSessionSecondsRemaining
} from '../services/authService.js';

// ==================================================
// 1. Initialize assessment
// ==================================================

export function initAssessment() {

    const dialog = document.getElementById(
        'assessment-dialog'
    );

    if (!dialog || typeof dialog.showModal !== 'function') {
        return;
    }

    if (dialog.dataset.initialized === 'true') {
        return;
    }

    dialog.dataset.initialized = 'true';

    const body = document.getElementById(
        'assessment-body'
    );

    const closeButton = dialog.querySelector(
        '.dialog-close'
    );

    const heading = dialog.querySelector(
        '.dialog-head .eyebrow'
    );

    if (heading) {
        heading.textContent = 'Skill assessment';
    }

    let user = null;
    let assessment = null;
    let questions = [];
    let answers = {};
    let current = 0;
    let busy = false;
    let trigger = null;
    let requestId = 0;
        let sessionTimer;

    // ==================================================
    // Session expiration monitoring
    // ==================================================

    function watchSession() {

        clearTimeout(sessionTimer);

        // Monitor only active questions and review screen

        if (
            !dialog.open ||
            !body.querySelector(
                '#assessment-question-form, #submit-assessment-btn'
            )
        ) {
            return;
        }

        const seconds = getSessionSecondsRemaining();

        // Session expired

        if (seconds <= 0) {

            showLoginPrompt();

            return;
        }

        // Warn when two minutes remain

        if (
            seconds <= 120 &&
            !body.querySelector('#session-warning')
        ) {

            const warning = document.createElement('p');

            warning.id = 'session-warning';

            warning.setAttribute('role', 'alert');

            warning.textContent =
                'Your session expires within 2 minutes. ' +
                'You may need to log in again.';

            body.prepend(warning);
        }

        sessionTimer = setTimeout(
            watchSession,
            1000
        );
    }

    // ==================================================
    // Session expiration and assessment recovery
    // ==================================================

    function showLoginPrompt() {

        clearTimeout(sessionTimer);

        const hasDraft =
            assessment && questions.length > 0;

        // Preserve current assessment

        if (hasDraft && !saveProgress()) {

            showError(
                'Unable to save answers. Keep this tab open and retry saving.',
                showLoginPrompt
            );

            return;
        }

        body.innerHTML = `

            <h2 id="assessment-dialog-title">
                Please log in again
            </h2>

            <p>
                ${hasDraft
                    ? 'Answers saved in this tab. Sign in with the same account and choose Start or resume assessment.'
                    : 'Sign in to continue your assessment.'}
            </p>

            <a class="button button--primary"
               href="/src/pages/login.html?next=assessment">

                Log in to continue

            </a>

        `;

        focusTitle();
    }
    // ==================================================
    // 2. Focus dialog title
    // ==================================================

    function focusTitle() {

        const title = body.querySelector('h2');

        if (title) {
            title.tabIndex = -1;
            title.focus({ preventScroll: true });
        }

                dialog.scrollTop = 0;

        watchSession();
    }

    // ==================================================
    // 3. Display loading state
    // ==================================================

    function showLoading(message) {

        body.innerHTML = `
            <h2 id="assessment-dialog-title">
                Please wait
            </h2>

            <p id="assessment-loading"
               role="status">
            </p>
        `;

        document.getElementById(
            'assessment-loading'
        ).textContent = message;

        focusTitle();
    }

    // ==================================================
    // 4. Display errors
    // ==================================================

    function showError(message, retryAction) {

        body.innerHTML = `
            <h2 id="assessment-dialog-title">
                Something went wrong
            </h2>

            <p id="assessment-error"
               role="alert">
            </p>

            <div class="result-actions">

                <button
                    type="button"
                    class="button button--primary"
                    id="assessment-retry">
                    Try again
                </button>

                <a class="button button--dark"
                   href="src/pages/dashboard.html">
                    Dashboard
                </a>

            </div>
        `;

        document.getElementById(
            'assessment-error'
        ).textContent = message;

        document.getElementById(
            'assessment-retry'
        ).addEventListener('click', retryAction);

        focusTitle();
    }

    // ==================================================
    // 5. Session storage
    // ==================================================

    function getStorageKey() {

        return `trajex.assessment.${user.userId}.${assessment.assessmentId}`;
    }

        function saveProgress() {

        if (!assessment || !user || !questions.length) {
            return false;
        }

        try {

            sessionStorage.setItem(
                getStorageKey(),

                JSON.stringify({
                    current,
                    answers
                })
            );

            return true;

        } catch {

            return false;
        }
    }

    function restoreProgress() {

        answers = {};
        current = 0;

        try {

            const saved = sessionStorage.getItem(
                getStorageKey()
            );

            if (!saved) {
                return;
            }

            const data = JSON.parse(saved);

            // Restore only valid question and option IDs

            questions.forEach(question => {

                const questionId =
                    question.assessmentQuestionId;

                const selectedOption =
                    data.answers?.[questionId];

                const validOption = question.options.some(
                    option => option.optionId === selectedOption
                );

                if (validOption) {
                    answers[questionId] = selectedOption;
                }
            });

            if (
                Number.isInteger(data.current) &&
                data.current >= 0 &&
                data.current < questions.length
            ) {
                current = data.current;
            }

        } catch (error) {

            answers = {};
            current = 0;
        }
    }

    function clearProgress() {

        try {
            sessionStorage.removeItem(getStorageKey());
        } catch (error) {
            console.warn('Unable to clear saved progress.');
        }
    }

    // ==================================================
    // 6. Open assessment
    // ==================================================

    async function openAssessment() {

        if (!isLoggedIn()) {

            window.location.href =
                'src/pages/login.html?next=assessment';

            return;
        }

        if (busy) {
            return;
        }

        const activeRequest = ++requestId;

        assessment = null;
        questions = [];
        answers = {};
        current = 0;

        if (!dialog.open) {
            dialog.showModal();
        }

        showLoading('Loading your profile...');

        try {

            const profile = await fetchUserProfile();

            if (
                activeRequest !== requestId ||
                !dialog.open
            ) {
                return;
            }

            user = profile;

            if (!user.targetJobRole?.id) {

                showRoleRequired();

                return;
            }

            showAssessmentIntroduction();

        } catch (error) {

            if (
                activeRequest !== requestId ||
                !dialog.open
            ) {
                return;
            }

                        if (
                error.status === 401 ||
                error.code === 'AUTH_REQUIRED'
            ) {

                showLoginPrompt();

                return;
            }

            showError(
                error.message ||
                    'Unable to load your profile.',
                openAssessment
            );
        }
    }

    // ==================================================
    // 7. Target role required
    // ==================================================

    function showRoleRequired() {

        body.innerHTML = `
            <h2 id="assessment-dialog-title">
                Choose your target role
            </h2>

            <p>
                Select your target job role in your profile
                before starting an assessment.
            </p>

            <a class="button button--primary"
               href="src/pages/dashboard.html?view=profile">
                Open profile ↗
            </a>
        `;

        focusTitle();
    }

    // ==================================================
    // 8. Assessment introduction
    // ==================================================

    function showAssessmentIntroduction() {

        body.innerHTML = `
            <span class="eyebrow">
                Career readiness assessment
            </span>

            <h2 id="assessment-dialog-title"></h2>

            <p>
                Assess your current skills and discover
                where you need improvement.
            </p>

            <ul class="result-list">

                <li>
                    <b>30 questions</b>
                    Multiple-choice questions.
                </li>

                <li>
                    <b>10 skills</b>
                    Based on your target job role.
                </li>

                <li>
                    <b>Three difficulty levels</b>
                    Easy, Medium and Hard.
                </li>

                <li>
                    <b>Personalized results</b>
                    Identify your strengths and skill gaps.
                </li>

            </ul>

            <div class="result-actions">

                <button
                    type="button"
                    class="button button--primary"
                    id="start-real-assessment">

                    Start or resume assessment ↗

                </button>

                <a class="button button--dark"
                   href="src/pages/dashboard.html?view=profile">

                    Change role

                </a>

            </div>
        `;

        document.getElementById(
            'assessment-dialog-title'
        ).textContent = getTargetRoleName(user);

        document.getElementById(
            'start-real-assessment'
        ).addEventListener('click', beginAssessment);

        focusTitle();
    }

    // ==================================================
    // 9. Start or resume backend assessment
    // ==================================================

    async function beginAssessment() {

        if (busy) {
            return;
        }

        busy = true;

        const activeRequest = ++requestId;

        showLoading('Preparing your assessment...');

        try {

            const started = await startAssessment();

            if (
                activeRequest !== requestId ||
                !dialog.open
            ) {
                return;
            }

            if (!started?.assessmentId) {
                throw new Error('Invalid assessment response.');
            }

            if (started.jobRoleId !== user.targetJobRole.id) {
                throw new Error(
                    'The active assessment belongs to another role.'
                );
            }

            assessment = started;

            showLoading('Loading your questions...');

            const loadedQuestions =
                await getAssessmentQuestions(
                    assessment.assessmentId
                );

            if (
                activeRequest !== requestId ||
                !dialog.open
            ) {
                return;
            }

            if (
                loadedQuestions.length !==
                assessment.totalQuestions
            ) {
                throw new Error(
                    'Some assessment questions are missing.'
                );
            }

            const validQuestions = loadedQuestions.every(
                question =>
                    Number.isSafeInteger(
                        question.assessmentQuestionId
                    ) &&
                    Array.isArray(question.options) &&
                    question.options.length === 4 &&
                    question.options.every(
                        option => Number.isSafeInteger(
                            option.optionId
                        )
                    )
            );

            if (!validQuestions) {
                throw new Error(
                    'Invalid question or option data.'
                );
            }

            questions = loadedQuestions;

            restoreProgress();

            renderQuestion();

        } catch (error) {

            if (
                activeRequest !== requestId ||
                !dialog.open
            ) {
                return;
            }

                       if (
                error.status === 401 ||
                error.code === 'AUTH_REQUIRED'
            ) {

                showLoginPrompt();

                return;
            }

            showError(
                error.message ||
                    'Unable to start assessment.',
                beginAssessment
            );

        } finally {

            if (activeRequest === requestId) {
                busy = false;
            }
        }
    }

    // ==================================================
    // 10. Display assessment questions
    // ==================================================

    function renderQuestion() {

        const question = questions[current];

        if (!question) {
            return;
        }

        const questionId =
            question.assessmentQuestionId;

        const total = questions.length;

        const progress =
            ((current + 1) / total) * 100;

        const lastQuestion = current === total - 1;

        body.innerHTML = `
            <span class="eyebrow"
                  id="question-counter">
            </span>

            <div class="quiz-progress"
                 role="progressbar"
                 aria-label="Question progress"
                 aria-valuemin="0"
                 aria-valuemax="${total}"
                 aria-valuenow="${current + 1}">

                <span style="width:${progress}%"></span>

            </div>

            <h2 id="assessment-dialog-title"></h2>

            <p id="question-difficulty"></p>

            <form id="assessment-question-form">

                <fieldset>

                    <legend id="question-text"></legend>

                    <div id="assessment-options"></div>

                </fieldset>

                <p id="answered-count"
                   aria-live="polite">
                </p>

                <div class="result-actions">

                    <button
                        type="button"
                        id="previous-question"
                        class="button button--dark">

                        ← Previous

                    </button>

                    <button
                        type="submit"
                        class="button button--primary">

                        ${lastQuestion
                            ? 'Review answers ↗'
                            : 'Next question ↗'}

                    </button>

                </div>

            </form>
        `;

        document.getElementById(
            'question-counter'
        ).textContent =
            `${assessment.jobRoleName} · Question ${current + 1} of ${total}`;

        document.getElementById(
            'assessment-dialog-title'
        ).textContent = question.skillName;

        document.getElementById(
            'question-difficulty'
        ).textContent = `Difficulty: ${question.difficulty}`;

        document.getElementById(
            'question-text'
        ).textContent = question.questionText;

        const optionsContainer = document.getElementById(
            'assessment-options'
        );

        const sortedOptions = [...question.options].sort(
            (a, b) => a.optionOrder - b.optionOrder
        );

        // Create answer options safely

        sortedOptions.forEach(option => {

            const label = document.createElement('label');

            label.className = 'answer-option';

            const radio = document.createElement('input');

            radio.type = 'radio';
            radio.name = 'answer';
            radio.value = String(option.optionId);
            radio.required = true;

            radio.checked =
                answers[questionId] === option.optionId;

            const text = document.createElement('span');

            text.textContent = option.optionText;

            radio.addEventListener('change', () => {

                answers[questionId] = option.optionId;

                saveProgress();

                updateAnsweredCount();
            });

            label.append(radio, text);

            optionsContainer.appendChild(label);
        });

        updateAnsweredCount();

        const previousButton = document.getElementById(
            'previous-question'
        );

        previousButton.disabled = current === 0;

        // Previous question

        previousButton.addEventListener('click', () => {

            if (current > 0) {

                current--;

                saveProgress();

                renderQuestion();
            }
        });

        // Next question

        document.getElementById(
            'assessment-question-form'
        ).addEventListener('submit', event => {

            event.preventDefault();

            if (!answers[questionId]) {
                return;
            }

            if (lastQuestion) {

                showReview();

                return;
            }

            current++;

            saveProgress();

            renderQuestion();
        });

        focusTitle();
    }

    // ==================================================
    // 11. Update answered question count
    // ==================================================

    function updateAnsweredCount() {

        const count = Object.keys(answers).length;

        document.getElementById(
            'answered-count'
        ).textContent =
            `${count} of ${questions.length} questions answered`;
    }

    // ==================================================
    // 12. Review assessment
    // ==================================================

    function showReview() {

        const answered = Object.keys(answers).length;

        const remaining = questions.length - answered;

        body.innerHTML = `
            <span class="eyebrow">
                Final review
            </span>

            <h2 id="assessment-dialog-title">
                Ready to submit?
            </h2>

            <ul class="result-list">

                <li>
                    <b>Total questions</b>
                    ${questions.length}
                </li>

                <li>
                    <b>Answered</b>
                    ${answered}
                </li>

                <li>
                    <b>Remaining</b>
                    ${remaining}
                </li>

            </ul>

            <p>
                Once submitted, your answers cannot
                be changed.
            </p>

            <div class="result-actions">

                <button
                    type="button"
                    class="button button--dark"
                    id="review-back">

                    ← Review questions

                </button>

                <button
                    type="button"
                    class="button button--primary"
                    id="submit-assessment-btn">

                    Submit assessment ↗

                </button>

            </div>
        `;

        document.getElementById(
            'review-back'
        ).addEventListener('click', () => {

            const unansweredIndex = questions.findIndex(
                question =>
                    !answers[question.assessmentQuestionId]
            );

            current = unansweredIndex >= 0
                ? unansweredIndex
                : 0;

            saveProgress();

            renderQuestion();
        });

        const submitButton = document.getElementById(
            'submit-assessment-btn'
        );

        submitButton.disabled = remaining > 0;

        submitButton.addEventListener(
            'click',
            finishAssessment
        );

        focusTitle();
    }

    // ==================================================
    // 13. Submit answers to Spring Boot
    // ==================================================

    async function finishAssessment() {

        if (busy) {
            return;
        }

        const payload = questions.map(question => ({

            assessmentQuestionId:
                question.assessmentQuestionId,

            selectedOptionId:
                answers[question.assessmentQuestionId]

        }));

        if (payload.some(answer => !answer.selectedOptionId)) {

            showReview();

            return;
        }

                // Save answers before submission

        saveProgress();

        // Verify session before submission

        if (!isLoggedIn()) {

            showLoginPrompt();

            return;
        }

        busy = true;

        closeButton.disabled = true;

        showLoading('Submitting and evaluating your answers...');

        try {

            const result = await submitAssessment(
                assessment.assessmentId,
                payload
            );

            clearProgress();

            showResults(result);

        } catch (error) {

                        if (
                error.status === 401 ||
                error.code === 'AUTH_REQUIRED'
            ) {
                showLoginPrompt();
                return;
            }

            showError(
                error.message ||
                    'Submission could not be confirmed. Check your assessment history before retrying.',
                showReview
            );

        } finally {

            busy = false;

            closeButton.disabled = false;
        }
    }

    // ==================================================
    // 14. Display backend results
    // ==================================================

    // ==================================================
// 14. Display detailed assessment results
// ==================================================

function showResults(result) {

    try {

        displaySubmittedResult(
            result,
            body,
            dialog
        );

    } catch (error) {

        body.innerHTML = `
            <h2 id="assessment-dialog-title">
                Assessment submitted successfully!
            </h2>

            <p>
                Your assessment has been saved.
                Open assessment history to view
                your detailed results.
            </p>

            <a class="button button--primary"
               href="src/pages/dashboard.html?view=results">

                View assessment history ↗

            </a>
        `;

        focusTitle();
    }
}

    // ==================================================
    // 15. Assessment buttons
    // ==================================================

    document.querySelectorAll(
        '.assessment-trigger'
    ).forEach(element => {

        element.addEventListener('click', event => {

            event.preventDefault();

            trigger = element;

            openAssessment();
        });
    });

    // ==================================================
    // 16. Close assessment
    // ==================================================

    closeButton.addEventListener('click', () => {

        if (!closeButton.disabled) {
            dialog.close();
        }
    });

    dialog.addEventListener('cancel', event => {

        if (closeButton.disabled) {
            event.preventDefault();
        }
    });

    dialog.addEventListener('close', () => {

                clearTimeout(sessionTimer);

        requestId++;

        busy = false;

        if (trigger && !trigger.closest('[inert]')) {

            trigger.focus({
                preventScroll: true
            });
        }
    });

    // ==================================================
    // 17. Open after login or dashboard redirect
    // ==================================================

    const url = new URL(window.location.href);

    const intent = url.searchParams.get('assessment');

    if (intent === 'start') {

        trigger = document.querySelector(
            '.assessment-trigger'
        );

        url.searchParams.delete('assessment');

        history.replaceState(null, '', url);

        openAssessment();
    }
}