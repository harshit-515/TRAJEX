import {
    startLearningStep,
    completeLearningStep
} from '../services/progressService.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

// ==================================================
// 1. Display progress messages
// ==================================================

function showProgressMessage(container, text, type) {

    let message = container.querySelector(
        '.step-progress-message'
    );

    if (!message) {

        message = document.createElement('div');

        message.className = 'step-progress-message';

        message.setAttribute('role', 'status');

        container.appendChild(message);
    }

    message.className =
        `step-progress-message step-message-${type}`;

    message.textContent = text;

    message.hidden = false;
}

// ==================================================
// 2. Create action button
// ==================================================

function createButton(text, className) {

    const button = document.createElement('button');

    button.type = 'button';

    button.className = className;

    button.textContent = text;

    return button;
}

// ==================================================
// 3. Generate progress error messages
// ==================================================

function getProgressError(error) {

    if (error.status === 400) {

        return 'Complete the previous steps and check the current step status.';
    }

    if (error.status === 403) {

        return 'You cannot update this learning step.';
    }

    if (error.status === 404) {

        return 'Learning step not found.';
    }

    if (error.status === 409) {

        return 'The step status has changed. Refresh your roadmap.';
    }

    if (error.status >= 500) {

        return 'Server error. Please try again later.';
    }

    return 'Unable to confirm your progress. Refresh your roadmap and try again.';
}

// ==================================================
// 4. Initialize progress tracking
// ==================================================

export function initProgressTracking(
    roadmap,
    refreshRoadmap
) {

    if (
        !roadmap ||
        !Array.isArray(roadmap.steps)
    ) {
        return;
    }

    const steps = [...roadmap.steps];

    // Arrange steps in learning order

    steps.sort(
        (a, b) => a.stepOrder - b.stepOrder
    );

    const roadmapContainer = document.querySelector(
        '#dash-dialog-content .roadmap-container'
    );

    if (!roadmapContainer) {
        return;
    }

    const stepCards = roadmapContainer.querySelectorAll(
        '.roadmap-step-card'
    );

    const stepMap = new Map(
        steps.map(step => [
            Number(step.stepId),
            step
        ])
    );

    // First incomplete step

    const nextStep = steps.find(
        step => step.status !== 'COMPLETED'
    );

    const isActive = roadmap.status === 'ACTIVE';

    const isCompleted = roadmap.status === 'COMPLETED';

    let busy = false;

    // ==================================================
    // 5. Display completed roadmap banner
    // ==================================================

    if (
        isCompleted &&
        !roadmapContainer.querySelector(
            '.roadmap-completion-banner'
        )
    ) {

        const banner = document.createElement('div');

        banner.className = 'roadmap-completion-banner';

        banner.innerHTML = `
            <span class="completion-check">✓</span>

            <h3>Roadmap completed!</h3>

            <p>
                You have completed all learning steps.
                Take another assessment to measure
                your improvement.
            </p>

            <button
                type="button"
                class="progress-reassess-btn"
                data-view="assessment">

                Reassess My Skills ↗

            </button>
        `;

        roadmapContainer.prepend(banner);
    }

    // ==================================================
    // 6. Handle start and completion requests
    // ==================================================

    async function updateStep(
        step,
        action,
        button,
        container
    ) {

        if (busy) {
            return;
        }

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        busy = true;

        const originalText = button.textContent;

        const refreshButton = document.getElementById(
            'refresh-roadmap-btn'
        );

        button.disabled = true;

        if (refreshButton) {
            refreshButton.disabled = true;
        }

        button.textContent =
            action === 'start'
                ? 'Starting...'
                : 'Saving progress...';

        const oldMessage = container.querySelector(
            '.step-progress-message'
        );

        if (oldMessage) {
            oldMessage.hidden = true;
        }

        let saved = false;

        try {

            if (action === 'start') {

                await startLearningStep(
                    step.stepId
                );

            } else {

                await completeLearningStep(
                    step.stepId
                );
            }

            saved = true;

            if (!container.isConnected) {
                return;
            }

            // Reload actual backend progress

            await refreshRoadmap(
                step.stepId,
                action
            );

        } catch (error) {

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            if (!container.isConnected) {
                return;
            }

            if (saved) {

                showProgressMessage(
                    container,
                    'Progress saved. Refresh the roadmap to see the updated status.',
                    'success'
                );

            } else {

                showProgressMessage(
                    container,
                    getProgressError(error),
                    'error'
                );
            }

        } finally {

            busy = false;

            if (button.isConnected) {

                button.disabled = saved;

                button.textContent = saved
                    ? 'Progress saved'
                    : originalText;
            }

            if (refreshButton?.isConnected) {

                refreshButton.disabled = false;
            }
        }
    }

    // ==================================================
    // 7. Add controls to individual learning steps
    // ==================================================

    stepCards.forEach(card => {

        const stepId = Number(
            card.dataset.stepId
        );

        const step = stepMap.get(stepId);

        if (!step) {
            return;
        }

        // Prevent duplicate controls

        if (
            card.querySelector('.step-progress-controls')
        ) {
            return;
        }

        const controls = document.createElement('div');

        controls.className = 'step-progress-controls';

        const isNextStep =
            Number(nextStep?.stepId) === stepId;

        // ==============================================
        // Completed step
        // ==============================================

        if (step.status === 'COMPLETED') {

            const completed = document.createElement('div');

            completed.className = 'step-completed-box';

            completed.textContent = '✓ Step completed';

            controls.appendChild(completed);

            if (step.completedAt) {

                const date = new Date(step.completedAt);

                if (!Number.isNaN(date.getTime())) {

                    const completedDate =
                        document.createElement('p');

                    completedDate.className =
                        'step-progress-date';

                    completedDate.textContent =
                        `Completed on ${date.toLocaleDateString(
                            'en-IN',
                            {
                                day: '2-digit',
                                month: 'short',
                                year: 'numeric'
                            }
                        )}`;

                    controls.appendChild(completedDate);
                }
            }
        }

        // ==============================================
        // Inactive roadmap
        // ==============================================

        else if (!isActive) {

            const inactive = document.createElement('div');

            inactive.className = 'step-locked-box';

            inactive.textContent =
                'This roadmap is no longer active.';

            controls.appendChild(inactive);
        }

        // ==============================================
        // Locked step
        // ==============================================

        else if (!isNextStep) {

            const locked = document.createElement('div');

            locked.className = 'step-locked-box';

            locked.textContent =
                'Complete the previous steps to unlock this step.';

            controls.appendChild(locked);
        }

        // ==============================================
        // Step already in progress
        // ==============================================

        else if (step.status === 'IN_PROGRESS') {

            const learning = document.createElement('div');

            learning.className = 'step-learning-status';

            learning.textContent =
                '● Learning in progress';

            controls.appendChild(learning);

            if (step.startedAt) {

                const date = new Date(step.startedAt);

                if (!Number.isNaN(date.getTime())) {

                    const startedDate =
                        document.createElement('p');

                    startedDate.className =
                        'step-progress-date';

                    startedDate.textContent =
                        `Started on ${date.toLocaleDateString(
                            'en-IN',
                            {
                                day: '2-digit',
                                month: 'short',
                                year: 'numeric'
                            }
                        )}`;

                    controls.appendChild(startedDate);
                }
            }

            const completeButton = createButton(
                'Mark as Completed ✓',
                'step-complete-btn'
            );

            completeButton.addEventListener(
                'click',
                () => {

                    updateStep(
                        step,
                        'complete',
                        completeButton,
                        controls
                    );
                }
            );

            controls.appendChild(completeButton);
        }

        // ==============================================
        // Available learning step
        // ==============================================

        else if (step.status === 'NOT_STARTED') {

            const startButton = createButton(
                'Start Learning ↗',
                'step-start-btn'
            );

            startButton.addEventListener(
                'click',
                () => {

                    updateStep(
                        step,
                        'start',
                        startButton,
                        controls
                    );
                }
            );

            controls.appendChild(startButton);
        }

        // ==============================================
        // Unknown status
        // ==============================================

        else {

            const unavailable = document.createElement('div');

            unavailable.className = 'step-locked-box';

            unavailable.textContent =
                'Step unavailable. Refresh your roadmap.';

            controls.appendChild(unavailable);
        }

        card.appendChild(controls);
    });
}