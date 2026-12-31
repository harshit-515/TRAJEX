import {
    generateRoadmap,
    getCurrentRoadmap,
    getRoadmapSteps,
    getRoadmapById
} from '../services/roadmapService.js';

import {
    initLearningResources
} from './learningResources.js';

import {
    initProgressTracking
} from './progress.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

import {
    fetchUserProfile
} from '../services/profileService.js';
// ==================================================
// 1. Escape dynamic HTML
// ==================================================

function escapeHtml(value) {

    return String(value ?? '').replace(
        /[&<>"']/g,
        character => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#39;'
        }[character])
    );
}

// ==================================================
// 2. Format backend labels
// ==================================================

function formatLabel(value) {

    if (!value) {
        return 'Not available';
    }

    return String(value)
        .replaceAll('_', ' ')
        .toLowerCase()
        .replace(/\b\w/g, letter => letter.toUpperCase());
}

// ==================================================
// 3. Format percentage
// ==================================================

function formatPercentage(value) {

    if (value === null || value === undefined) {
        return 'N/A';
    }

    const number = Number(value);

    if (!Number.isFinite(number)) {
        return 'N/A';
    }

    return `${Number(number.toFixed(2))}%`;
}

// ==================================================
// 4. Format date
// ==================================================

function formatDate(value) {

    if (!value) {
        return 'Not available';
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return 'Not available';
    }

    return date.toLocaleDateString('en-IN', {
        day: '2-digit',
        month: 'short',
        year: 'numeric'
    });
}

// ==================================================
// 5. Priority styling
// ==================================================

function getPriorityClass(priority) {

    switch (priority) {

        case 'HIGH':
            return 'roadmap-high';

        case 'MEDIUM':
            return 'roadmap-medium';

        case 'LOW':
            return 'roadmap-low';

        default:
            return 'roadmap-neutral';
    }
}

// ==================================================
// 6. Step status styling
// ==================================================

function getStatusClass(status) {

    switch (status) {

        case 'COMPLETED':
            return 'roadmap-completed';

        case 'IN_PROGRESS':
            return 'roadmap-in-progress';

        case 'PENDING':
        case 'NOT_STARTED':
            return 'roadmap-pending';

        default:
            return 'roadmap-neutral';
    }
}

// ==================================================
// 7. Generate individual roadmap step
// ==================================================

function buildRoadmapStep(step) {

    const priorityClass = getPriorityClass(
        step.priority
    );

    const statusClass = getStatusClass(
        step.status
    );

    const completed = step.status === 'COMPLETED';

    return `
        <article
            class="roadmap-step-card"
            data-step-id="${escapeHtml(step.stepId)}">

            <div class="roadmap-step-top">

                <div class="roadmap-step-number ${
                    completed ? 'roadmap-step-done' : ''
                }">

                    ${
                        completed
                            ? '✓'
                            : escapeHtml(step.stepOrder)
                    }

                </div>

                <div class="roadmap-step-heading">

                    <span class="roadmap-step-skill">

                        ${escapeHtml(
                            step.skillName || 'Learning milestone'
                        )}

                    </span>

                    <h4>
                        ${escapeHtml(step.title)}
                    </h4>

                </div>

            </div>

            <p class="roadmap-step-description">

                ${escapeHtml(step.description)}

            </p>

            <div class="roadmap-step-badges">

                <span class="roadmap-badge ${priorityClass}">

                    ${escapeHtml(
                        formatLabel(step.priority)
                    )} priority

                </span>

                <span class="roadmap-badge ${statusClass}">

                    ${escapeHtml(
                        formatLabel(step.status)
                    )}

                </span>

            </div>

            <div class="roadmap-step-footer">

                <span>

                    Estimated time

                    <strong>

                        ${escapeHtml(step.estimatedDays)}

                        ${Number(step.estimatedDays) === 1
                            ? 'day'
                            : 'days'}

                    </strong>

                </span>

            </div>

            <div
                class="roadmap-step-resources"
                data-resource-step="${escapeHtml(step.stepId)}">
            </div>

        </article>
    `;
}

// ==================================================
// 8. Generate complete roadmap HTML
// ==================================================

function buildRoadmap(roadmap) {

    if (
        !roadmap ||
        !Array.isArray(roadmap.steps)
    ) {

        throw new Error('Invalid roadmap response.');
    }

    const steps = [...roadmap.steps];

    steps.sort(
        (a, b) => a.stepOrder - b.stepOrder
    );

    const progress = Math.max(
        0,
        Math.min(
            100,
            Number(roadmap.progressPercentage) || 0
        )
    );

    const stepCards = steps.map(
        step => buildRoadmapStep(step)
    ).join('');

    return `
        <div class="roadmap-container">

            <div class="roadmap-header">

                <span class="roadmap-eyebrow">
                    PERSONALIZED LEARNING ROADMAP
                </span>

                <h3>
                    ${escapeHtml(roadmap.jobRoleName)}
                </h3>

                <p>
                    ${escapeHtml(roadmap.title)}
                </p>

                <p class="roadmap-description">
                    ${escapeHtml(roadmap.description)}
                </p>

            </div>

            <div class="roadmap-progress-card">

                <div class="roadmap-progress-heading">

                    <span>Overall progress</span>

                    <strong>
                        ${formatPercentage(
                            roadmap.progressPercentage
                        )}
                    </strong>

                </div>

                <div
                    class="roadmap-progress-track"
                    role="progressbar"
                    aria-label="Roadmap progress"
                    aria-valuemin="0"
                    aria-valuemax="100"
                    aria-valuenow="${progress}">

                    <div
                        class="roadmap-progress-fill"
                        style="width: ${progress}%">
                    </div>

                </div>

                <p>

                    ${escapeHtml(roadmap.completedSteps)}

                    of

                    ${escapeHtml(roadmap.totalSteps)}

                    learning steps completed

                </p>

            </div>

            <div class="roadmap-stats">

                <div class="roadmap-stat">

                    <strong>
                        ${escapeHtml(roadmap.totalSteps)}
                    </strong>

                    <span>Total steps</span>

                </div>

                <div class="roadmap-stat">

                    <strong class="roadmap-green">
                        ${escapeHtml(roadmap.completedSteps)}
                    </strong>

                    <span>Completed</span>

                </div>

                <div class="roadmap-stat">

                    <strong class="roadmap-purple">
                        ${escapeHtml(roadmap.remainingSteps)}
                    </strong>

                    <span>Remaining</span>

                </div>

            </div>

            <div class="roadmap-info-card">

                <div class="roadmap-info-row">

                    <span>Estimated duration</span>

                    <strong>
                        ${escapeHtml(roadmap.estimatedDays)}
                        days
                    </strong>

                </div>

                <div class="roadmap-info-row">

                    <span>Initial job readiness</span>

                    <strong>
                        ${formatPercentage(
                            roadmap.initialReadiness
                        )}
                    </strong>

                </div>

                <div class="roadmap-info-row">

                    <span>Roadmap status</span>

                    <strong>
                        ${escapeHtml(
                            formatLabel(roadmap.status)
                        )}
                    </strong>

                </div>

                <div class="roadmap-info-row">

                    <span>Created on</span>

                    <strong>
                        ${escapeHtml(
                            formatDate(roadmap.createdAt)
                        )}
                    </strong>

                </div>

            </div>

            <div class="roadmap-learning-section">

                <h3>Your learning path</h3>

                <p>
                    Follow these steps in the recommended order.
                </p>

                <div class="roadmap-steps-list">

                    ${stepCards || `
                        <p>No learning steps available.</p>
                    `}

                </div>

            </div>

            <div class="roadmap-actions">

                <button
                    type="button"
                    class="roadmap-secondary-btn"
                    data-view="results">

                    View assessment results

                </button>

                <button
                    type="button"
                    class="roadmap-primary-btn"
                    id="refresh-roadmap-btn">

                    Refresh roadmap

                </button>

            </div>

        </div>
    `;
}

// ==================================================
// 9. Display roadmap, resources and progress tracking
// ==================================================

function renderRoadmap(roadmap, showDialog) {

    showDialog(
        'My roadmap',
        buildRoadmap(roadmap)
    );

    const dialog = document.getElementById(
        'dash-dialog'
    );

    const roadmapContainer = dialog.querySelector(
        '.roadmap-container'
    );

    dialog.scrollTop = 0;

    // Initialize learning resources

    initLearningResources(roadmap);

    // Initialize progress tracking

    initProgressTracking(
        roadmap,
        async (updatedStepId, action) => {

            const previousScroll = dialog.scrollTop;

            // Fetch updated roadmap from backend

            const updatedRoadmap =
                await getRoadmapById(
                    roadmap.roadmapId
                );

            const completeRoadmap =
                await loadRoadmapSteps(
                    updatedRoadmap
                );

            // Prevent stale requests from reopening dialogs

            if (
                !roadmapContainer?.isConnected ||
                !dialog.open
            ) {
                return;
            }

            // Render updated progress

            renderRoadmap(
                completeRoadmap,
                showDialog
            );

            // Display completion banner at the top

            if (completeRoadmap.status === 'COMPLETED') {

                dialog.scrollTop = 0;

                return;
            }

            // Find the updated step

            const updatedCard = dialog.querySelector(
                `[data-step-id="${Number(updatedStepId)}"]`
            );

            if (updatedCard) {

                const notification =
                    document.createElement('div');

                notification.className =
                    'roadmap-update-message';

                notification.setAttribute(
                    'role',
                    'status'
                );

                notification.textContent =
                    action === 'start'
                        ? 'Learning step started successfully!'
                        : 'Step completed successfully! Progress updated.';

                updatedCard.appendChild(notification);

                // Restore approximate previous position

                dialog.scrollTop = previousScroll;

                updatedCard.scrollIntoView({
                    behavior: 'auto',
                    block: 'nearest'
                });

                // Remove temporary notification

                window.setTimeout(() => {

                    if (notification.isConnected) {
                        notification.remove();
                    }

                }, 3500);
            }
        }
    );

    // Refresh roadmap

    document.getElementById(
        'refresh-roadmap-btn'
    ).addEventListener('click', () => {

        openRoadmap(showDialog);
    });
}

// ==================================================
// 10. Load missing roadmap steps
// ==================================================

async function loadRoadmapSteps(roadmap) {

    if (
        !roadmap ||
        !roadmap.roadmapId
    ) {

        throw new Error('Invalid roadmap data.');
    }

    if (
        !Array.isArray(roadmap.steps) ||
        (
            roadmap.steps.length === 0 &&
            Number(roadmap.totalSteps) > 0
        )
    ) {

        const steps = await getRoadmapSteps(
            roadmap.roadmapId
        );

        return {
            ...roadmap,
            steps
        };
    }

    return roadmap;
}

// ==================================================
// 11. Display roadmap generation screen
// ==================================================

function showGenerationScreen(showDialog, roleName) {

    showDialog(
        'My roadmap',
        `
        <div class="roadmap-empty">

            <span class="roadmap-eyebrow">
                PERSONALIZED LEARNING
            </span>

            <h3>
                Build your learning roadmap
            </h3>

            <p>
                Target role
                <strong>${escapeHtml(roleName)}</strong>
            </p>

            <p>
                Generate a personalized learning plan
                based on your assessment and skill gaps.
            </p>

            <div class="roadmap-benefits">

                <div>✓ Personalized learning steps</div>

                <div>✓ Skill-based priorities</div>

                <div>✓ Estimated learning duration</div>

                <div>✓ Progress tracking</div>

            </div>

            <button
                type="button"
                class="roadmap-primary-btn"
                id="generate-roadmap-btn">

                Generate My Roadmap ↗

            </button>

            <button
                type="button"
                class="roadmap-secondary-btn"
                data-view="assessment">

                Take Assessment

            </button>

            <div
                id="roadmap-generation-message"
                role="status"
                hidden>
            </div>

        </div>
        `
    );

    const generateButton = document.getElementById(
        'generate-roadmap-btn'
    );

    const message = document.getElementById(
        'roadmap-generation-message'
    );

    const dialog = document.getElementById(
        'dash-dialog'
    );

    let busy = false;

    generateButton.addEventListener('click', async () => {

        if (busy) {
            return;
        }

        busy = true;

        generateButton.disabled = true;

        generateButton.textContent =
            'Generating your roadmap...';

        message.hidden = true;

        try {

            const generated = await generateRoadmap();

            if (
                !generateButton.isConnected ||
                !dialog.open
            ) {
                return;
            }

            const roadmap = await loadRoadmapSteps(
                generated || await getCurrentRoadmap()
            );

            if (
                !generateButton.isConnected ||
                !dialog.open
            ) {
                return;
            }

            renderRoadmap(roadmap, showDialog);

        } catch (error) {

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            if (
                !generateButton.isConnected ||
                !dialog.open
            ) {
                return;
            }

            let errorMessage =
                'Unable to generate your roadmap.';

            if (
                error.status === 400 ||
                error.status === 404
            ) {

                errorMessage =
                    'Please check your target role and complete an assessment before generating a roadmap.';

            } else if (error.status === 409) {

                errorMessage =
                    'A roadmap may already exist. Close this window and reopen My Roadmap.';

            } else if (error.status === 403) {

                errorMessage =
                    'You do not have permission to generate this roadmap.';

            } else if (error.status >= 500) {

                errorMessage =
                    'Server error. Please try again later.';
            }

            message.className = 'roadmap-error';

            message.textContent = errorMessage;

            message.hidden = false;

        } finally {

            busy = false;

            generateButton.disabled = false;

            generateButton.textContent =
                'Generate My Roadmap ↗';
        }
    });
}

// ==================================================
// 12. Display target role required screen
// ==================================================

function showRoleRequired(showDialog) {

    showDialog(
        'My roadmap',
        `
        <div class="roadmap-empty">

            <h3>Select your target role</h3>

            <p>
                Choose your target job role before
                generating a learning roadmap.
            </p>

            <button
                type="button"
                class="roadmap-primary-btn"
                data-view="profile">

                Open Profile

            </button>

        </div>
        `
    );
}

// ==================================================
// 13. Open current personalized roadmap
// ==================================================

export async function openRoadmap(showDialog) {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        return;
    }

    showDialog(
        'My roadmap',
        `
        <div
            class="roadmap-loading"
            id="roadmap-loading"
            role="status">

            Loading your personalized roadmap...

        </div>
        `
    );

    const loading = document.getElementById(
        'roadmap-loading'
    );

    const dialog = document.getElementById(
        'dash-dialog'
    );

    try {

        const user = await fetchUserProfile();

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        if (!user.targetJobRole?.id) {

            showRoleRequired(showDialog);

            return;
        }

        let roadmap = null;

        try {

            roadmap = await getCurrentRoadmap();

        } catch (error) {

            // No roadmap exists yet

            if (error.status !== 404) {
                throw error;
            }
        }

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        if (
            !roadmap ||
            Number(roadmap.jobRoleId) !==
            Number(user.targetJobRole.id)
        ) {

            showGenerationScreen(
                showDialog,
                user.targetJobRole.name
            );

            return;
        }

        const completeRoadmap =
            await loadRoadmapSteps(roadmap);

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        renderRoadmap(
            completeRoadmap,
            showDialog
        );

    } catch (error) {

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        let errorMessage =
            'Unable to load your roadmap.';

        if (error.status === 403) {

            errorMessage =
                'You cannot access this roadmap.';

        } else if (error.status >= 500) {

            errorMessage =
                'Server error. Please try again later.';
        }

        showDialog(
            'My roadmap',
            `
            <div class="roadmap-error">

                <p>${escapeHtml(errorMessage)}</p>

                <button
                    type="button"
                    class="roadmap-secondary-btn"
                    id="retry-roadmap-btn">

                    Try again

                </button>

            </div>
            `
        );

        document.getElementById(
            'retry-roadmap-btn'
        ).addEventListener('click', () => {

            openRoadmap(showDialog);
        });
    }
}