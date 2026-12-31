import {
    loadDashboardData
} from '../services/dashboardService.js';

import {
    openProfile
} from './profile.js';

import {
    openAssessmentHistory
} from './assessmentResults.js';

import {
    openRoadmap
} from './roadmap.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

// ==================================================
// 1. Initialize live dashboard
// ==================================================

export function initDashboard() {

    const dashboard = document.getElementById(
        'dashboard-main'
    );

    if (!dashboard) {
        return;
    }

    if (dashboard.dataset.initialized === 'true') {
        return;
    }

    dashboard.dataset.initialized = 'true';

    const dialog = document.getElementById(
        'dash-dialog'
    );

    const content = document.getElementById(
        'dash-dialog-content'
    );

    const chart = document.getElementById(
        'performance-chart'
    );

    const period = document.getElementById(
        'chart-period'
    );

    const taskPeriod = document.getElementById(
        'task-period'
    );

    const skillFilter = document.getElementById(
        'skill-filter'
    );

    const search = document.getElementById(
        'course-search'
    );

    const refreshButton = document.getElementById(
        'dashboard-refresh-btn'
    );

    let data = null;

    let requestNumber = 0;

    let chartAnchor = null;

    let refreshAfterClose = false;

    // ==================================================
    // 2. Helper functions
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

    function setText(id, value) {

        const element = document.getElementById(id);

        if (element) {

            element.textContent = value;
        }
    }

    function formatPercentage(value) {

        if (value === null || value === undefined) {
            return '—';
        }

        const number = Number(value);

        if (!Number.isFinite(number)) {
            return '—';
        }

        return `${Number(number.toFixed(2))}%`;
    }

    function formatLabel(value) {

        if (!value) {
            return 'Not available';
        }

        return String(value)
            .replaceAll('_', ' ')
            .toLowerCase()
            .replace(/\b\w/g, letter =>
                letter.toUpperCase()
            );
    }

    function formatDate(value) {

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return '—';
        }

        return date.toLocaleDateString('en-IN', {

            day: '2-digit',

            month: 'short'
        });
    }

    function announce(message) {

        setText('dash-announcement', message);
    }

    // ==================================================
    // 3. Dashboard dialog
    // ==================================================

    function showDialog(title, html) {

        if (chartAnchor) {
            restoreChart();
        }

        setText('dash-dialog-title', title);

        content.innerHTML = html;

        if (!dialog.open) {

            dialog.showModal();
        }

        dialog.scrollTop = 0;
    }

    // ==================================================
    // 4. Empty state generator
    // ==================================================

    function emptyState(message, label, viewName) {

        return `
            <div class="live-empty-state">

                <p>${escapeHtml(message)}</p>

                <button
                    type="button"
                    class="live-action-btn"
                    data-view="${escapeHtml(viewName)}">

                    ${escapeHtml(label)} ↗

                </button>

            </div>
        `;
    }

    // ==================================================
    // 5. Update existing dashboard headings
    // ==================================================

    function configureDashboard() {

        const courseHeading = document.querySelector(
            '#course-panel .panel-heading h2'
        );

        const chartHeading = document.querySelector(
            '#chart-panel .panel-heading h2'
        );

        const taskHeading = document.querySelector(
            '.homework-panel .panel-heading h2'
        );

        const skillHeading = document.querySelector(
            '.score-panel .panel-heading h2'
        );

        if (courseHeading) {
            courseHeading.textContent = 'My Learning Path';
        }

        if (chartHeading) {
            chartHeading.textContent = 'Assessment Performance';
        }

        if (taskHeading) {
            taskHeading.textContent = 'Learning Tasks';
        }

        if (skillHeading) {
            skillHeading.textContent = 'Skill Scores';
        }

        search.placeholder = 'Search learning steps';

        search.setAttribute(
            'aria-label',
            'Search learning steps'
        );

        chart.setAttribute(
            'aria-label',
            'Assessment scores for your target role'
        );

        period.innerHTML = `
            <option value="5">Last 5</option>
            <option value="10">Last 10</option>
        `;

        taskPeriod.innerHTML = `
            <option value="pending">Pending</option>
            <option value="completed">Completed</option>
            <option value="all">All</option>
        `;

        skillFilter.innerHTML = `
            <option value="all">All</option>
            <option value="strong">Strong</option>
            <option value="gap">Gaps</option>
        `;
    }

    // ==================================================
    // 6. Fetch dashboard data
    // ==================================================

    async function refreshDashboard() {

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        const activeRequest = ++requestNumber;

        const warning = document.getElementById(
            'dashboard-warning'
        );

        if (refreshButton) {

            refreshButton.disabled = true;

            refreshButton.textContent = 'Refreshing...';
        }

        if (warning) {

            warning.hidden = true;
        }

        if (!data) {

            document.getElementById(
                'course-list'
            ).innerHTML = `
                <div class="live-dashboard-loading">
                    Loading your learning path...
                </div>
            `;

            setText('task-list', 'Loading tasks...');

            setText('skill-list', 'Loading skill scores...');
        }

        try {

            const response = await loadDashboardData();

            if (activeRequest !== requestNumber) {
                return;
            }

            data = response;

            renderSummary();

            renderCourses(search.value);

            renderTasks();

            renderSkills();

            drawChart();

            updateNotificationIndicator();

            if (data.errors.length && warning) {

                warning.textContent =
                    `Unable to load ${data.errors.join(', ')}. Please refresh the dashboard.`;

                warning.hidden = false;
            }

            announce('Dashboard updated successfully.');

        } catch (error) {

            if (activeRequest !== requestNumber) {
                return;
            }

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            console.error(
                'Dashboard data loading failed:',
                error
            );

            if (warning) {

                warning.textContent =
                    'Unable to load dashboard data. Please refresh and try again.';

                warning.hidden = false;
            }

            if (!data) {

                setText(
                    'course-list',
                    'Learning path unavailable.'
                );

                setText(
                    'task-list',
                    'Tasks unavailable.'
                );

                setText(
                    'skill-list',
                    'Skill scores unavailable.'
                );

                setText(
                    'dashboard-target-role',
                    'Unavailable'
                );
            }

        } finally {

            if (
                activeRequest === requestNumber &&
                refreshButton
            ) {

                refreshButton.disabled = false;

                refreshButton.textContent =
                    '↻ Refresh dashboard';
            }
        }
    }

    // ==================================================
    // 7. Render dashboard summary cards
    // ==================================================

    function renderSummary() {

        setText(
            'authenticated-user-name',
            data.user.fullName || 'Student'
        );

        setText(
            'dashboard-target-role',
            data.targetRole?.name || 'Not selected'
        );

        // Assessment score

        setText(
            'dashboard-assessment-score',
            formatPercentage(data.assessmentScore)
        );

        setText(
            'dashboard-assessment-detail',

            data.errors.includes('Assessment history')

                ? 'Assessment history unavailable'

                : data.latestAssessment

                    ? `${data.latestAssessment.correctAnswers} of ${data.latestAssessment.totalQuestions} correct`

                    : 'Take your first assessment'
        );

        // Job readiness

        setText(
            'dashboard-readiness',
            formatPercentage(data.jobReadiness)
        );

        setText(
            'dashboard-readiness-level',

            data.readinessLevel
                ? formatLabel(data.readinessLevel)
                : 'No readiness score available'
        );

        // Roadmap progress

        setText(
            'dashboard-progress',
            formatPercentage(data.progressPercentage)
        );

        setText(
            'dashboard-progress-detail',

            data.errors.includes('Roadmap')

                ? 'Roadmap unavailable'

                : data.roadmap

                    ? `${data.completedCount} of ${data.totalSteps} steps completed`

                    : 'Generate your roadmap'
        );

        // Skill gaps

        const skillGaps = data.skillGap

            ? Number(data.skillGap.weakSkills) +
              Number(data.skillGap.improvementNeededSkills)

            : null;

        setText(
            'dashboard-skill-gaps',
            skillGaps ?? '—'
        );

        setText(
            'dashboard-skill-detail',

            data.skillGap

                ? `${data.skillGap.strongSkills} strong skills`

                : 'No skill analysis available'
        );
    }

    // ==================================================
    // 8. Render real learning path
    // ==================================================

    function renderCourses(query = '') {

        if (!data) {
            return;
        }

        const list = document.getElementById(
            'course-list'
        );

        if (!data.targetRole) {

            list.innerHTML = emptyState(
                'Select a target job role to begin.',
                'Select target role',
                'profile'
            );

            return;
        }

        if (data.errors.includes('Roadmap')) {

            list.innerHTML = emptyState(
                'Your roadmap could not be loaded.',
                'Retry',
                'refresh'
            );

            return;
        }

        if (!data.roadmap) {

            list.innerHTML = emptyState(
                'Create a personalized learning roadmap.',
                'Open My Roadmap',
                'roadmap'
            );

            return;
        }

        const normalizedQuery =
            query.trim().toLowerCase();

        const matches = data.steps.filter(step => {

            const searchableText = [

                step.title,

                step.skillName,

                step.description

            ].join(' ').toLowerCase();

            return searchableText.includes(
                normalizedQuery
            );
        });

        if (!matches.length) {

            list.innerHTML = `
                <p class="empty-state">
                    No matching learning steps.
                </p>
            `;

            return;
        }

        list.innerHTML = matches.map((step, index) => `

            <button
                type="button"
                class="course-card live-course-card live-card-${index % 4}"
                data-dashboard-step="${escapeHtml(step.stepId)}">

                <span class="live-course-number">

                    STEP ${escapeHtml(step.stepOrder)}

                </span>

                <h3>
                    ${escapeHtml(step.title)}
                </h3>

                <p>

                    ${escapeHtml(
                        step.skillName || 'Final revision'
                    )}

                    ·

                    ${escapeHtml(
                        formatLabel(step.priority)
                    )} priority

                </p>

                <div class="live-course-footer">

                    <span>

                        ${escapeHtml(step.estimatedDays)}
                        days

                    </span>

                    <span class="live-course-status">

                        ${escapeHtml(
                            formatLabel(step.status)
                        )}

                    </span>

                </div>

            </button>

        `).join('');
    }

    // ==================================================
    // 9. Display selected learning step
    // ==================================================

    function showLearningStep(stepId) {

        if (!data) {
            return;
        }

        const step = data.steps.find(
            item =>
                Number(item.stepId) === Number(stepId)
        );

        if (!step) {
            return;
        }

        showDialog(

            step.title,

            `
            <div class="dialog-detail">

                <h3>
                    ${escapeHtml(
                        step.skillName || 'Final revision'
                    )}
                </h3>

                <p>
                    ${escapeHtml(step.description)}
                </p>

            </div>

            <div class="dialog-detail">

                <p>

                    <strong>Priority</strong>

                    ${escapeHtml(
                        formatLabel(step.priority)
                    )}

                </p>

                <p>

                    <strong>Status</strong>

                    ${escapeHtml(
                        formatLabel(step.status)
                    )}

                </p>

                <p>

                    <strong>Estimated duration</strong>

                    ${escapeHtml(step.estimatedDays)}
                    days

                </p>

            </div>

            <button
                type="button"
                class="live-action-btn"
                data-view="roadmap">

                Open roadmap and resources ↗

            </button>
            `
        );
    }

    // ==================================================
    // 10. Render learning tasks
    // ==================================================

    function renderTasks() {

        if (!data) {
            return;
        }

        const container = document.getElementById(
            'task-list'
        );

        if (data.errors.includes('Roadmap')) {

            container.innerHTML = emptyState(
                'Learning tasks unavailable.',
                'Retry',
                'refresh'
            );

            return;
        }

        if (!data.roadmap) {

            container.innerHTML = emptyState(
                'Generate your roadmap to view learning tasks.',
                'My Roadmap',
                'roadmap'
            );

            return;
        }

        const filter = taskPeriod.value;

        let tasks = data.steps;

        if (filter === 'pending') {

            tasks = data.pendingSteps;

        } else if (filter === 'completed') {

            tasks = data.completedSteps;
        }

        if (!tasks.length) {

            container.innerHTML = `
                <p class="empty-state">

                    ${
                        filter === 'completed'

                            ? 'No completed steps yet.'

                            : 'No remaining learning tasks.'
                    }

                </p>
            `;

            return;
        }

        container.innerHTML = tasks.map(step => `

            <div class="live-task-row">

                <div class="live-task-info">

                    <strong>
                        ${escapeHtml(step.title)}
                    </strong>

                    <small>

                        ${escapeHtml(
                            formatLabel(step.status)
                        )}

                        ·

                        ${escapeHtml(step.estimatedDays)}
                        days

                    </small>

                </div>

                <button
                    type="button"
                    class="live-task-btn"
                    data-view="roadmap">

                    ${
                        step.status === 'COMPLETED'

                            ? 'Review'

                            : step.status === 'IN_PROGRESS'

                                ? 'Continue'

                                : 'View'
                    }

                </button>

            </div>

        `).join('');
    }

    // ==================================================
    // 11. Render actual skill scores
    // ==================================================

    function renderSkills() {

        if (!data) {
            return;
        }

        const list = document.getElementById(
            'skill-list'
        );

        if (
            data.errors.includes('Skill gap analysis') ||
            data.errors.includes('Assessment history')
        ) {

            list.innerHTML = emptyState(
                'Skill analysis unavailable.',
                'Retry',
                'refresh'
            );

            return;
        }

        if (!data.skills.length) {

            list.innerHTML = emptyState(
                'Complete an assessment to view your skills.',
                'Take Assessment',
                'assessment'
            );

            return;
        }

        const filter = skillFilter.value;

        const skills = data.skills.filter(skill => {

            if (filter === 'strong') {

                return skill.status === 'STRONG';
            }

            if (filter === 'gap') {

                return skill.status !== 'STRONG';
            }

            return true;
        });

        if (!skills.length) {

            list.innerHTML = `
                <p class="empty-state">
                    No skills match this filter.
                </p>
            `;

            return;
        }

        list.innerHTML = skills.map(skill => {

            const score = Math.max(
                0,
                Math.min(
                    100,
                    Number(skill.achievedScore) || 0
                )
            );

            const color =

                skill.status === 'STRONG'

                    ? 'live-strong'

                    : skill.status === 'IMPROVEMENT_NEEDED'

                        ? 'live-medium'

                        : 'live-weak';

            return `
                <div class="live-skill-row">

                    <div class="live-skill-heading">

                        <strong>
                            ${escapeHtml(skill.skillName)}
                        </strong>

                        <span class="${color}">

                            ${formatPercentage(
                                skill.achievedScore
                            )}

                        </span>

                    </div>

                    <div
                        class="live-skill-track"
                        role="progressbar"
                        aria-label="${escapeHtml(skill.skillName)}"
                        aria-valuemin="0"
                        aria-valuemax="100"
                        aria-valuenow="${score}">

                        <div
                            class="live-skill-fill ${color}"
                            style="width: ${score}%">
                        </div>

                    </div>

                    <div class="live-skill-meta">

                        <span>

                            ${escapeHtml(
                                formatLabel(skill.status)
                            )}

                        </span>

                        <span>

                            Target

                            ${formatPercentage(
                                skill.requiredScore
                            )}

                        </span>

                    </div>

                </div>
            `;

        }).join('');
    }

    // ==================================================
    // 12. Render real assessment performance chart
    // ==================================================

    function drawChart() {

        if (!data) {
            return;
        }

        const legend = document.getElementById(
            'chart-legend'
        );

        const chartDays = document.getElementById(
            'chart-days'
        );

        const limit = Number(period.value) || 5;

        const assessments =
            data.assessments.slice(-limit);

        legend.innerHTML = `
            <div class="live-chart-legend">

                <i></i>

                Assessment score

            </div>
        `;

        chartDays.className =
            'chart-days live-chart-days';

        chartDays.replaceChildren();

        chart.setAttribute(
            'viewBox',
            '0 0 760 242'
        );

        if (!assessments.length) {

            const message =
                data.errors.includes('Assessment history')

                    ? 'Assessment history unavailable'

                    : 'Complete an assessment to see your scores';

            chart.innerHTML = `
                <text
                    x="380"
                    y="120"
                    text-anchor="middle"
                    font-size="17"
                    fill="#737681">

                    ${escapeHtml(message)}

                </text>
            `;

            return;
        }

        const left = 55;
        const right = 730;
        const top = 28;
        const bottom = 215;

        const width = right - left;
        const height = bottom - top;

        let output = '';

        // Horizontal grid lines

        [0, 25, 50, 75, 100].forEach(value => {

            const y = bottom - value / 100 * height;

            output += `
                <line
                    x1="${left}"
                    y1="${y}"
                    x2="${right}"
                    y2="${y}"
                    stroke="#e3e5ee"
                    stroke-width="1"/>

                <text
                    x="45"
                    y="${y + 5}"
                    text-anchor="end"
                    font-size="13"
                    fill="#737681">

                    ${value}%

                </text>
            `;
        });

        // Calculate real assessment coordinates

        const points = assessments.map(
            (assessment, index) => {

                const score = Math.max(
                    0,
                    Math.min(
                        100,
                        Number(
                            assessment.scorePercentage
                        ) || 0
                    )
                );

                const x = left +
                    ((index + 0.5) / assessments.length)
                    * width;

                const y = bottom -
                    score / 100 * height;

                return {

                    x,
                    y,
                    score,
                    date: assessment.submittedAt
                };
            }
        );

        // Draw connected line for multiple assessments

        if (points.length > 1) {

            const line = points.map(
                point => `${point.x},${point.y}`
            ).join(' ');

            output += `
                <polyline
                    points="${line}"
                    fill="none"
                    stroke="#7465c4"
                    stroke-width="3"
                    stroke-linecap="round"
                    stroke-linejoin="round"/>
            `;
        }

        // Draw assessment bars and points

        points.forEach(point => {

            const barWidth = Math.min(
                42,
                width / points.length * 0.45
            );

            output += `
                <rect
                    x="${point.x - barWidth / 2}"
                    y="${point.y}"
                    width="${barWidth}"
                    height="${Math.max(0, bottom - point.y)}"
                    rx="6"
                    fill="#7465c4"
                    opacity="0.16"/>

                <circle
                    cx="${point.x}"
                    cy="${point.y}"
                    r="6"
                    fill="#7465c4"
                    stroke="#ffffff"
                    stroke-width="2">

                    <title>
                        ${escapeHtml(formatDate(point.date))}
                        — ${formatPercentage(point.score)}
                    </title>

                </circle>

                <text
                    x="${point.x}"
                    y="${point.y - 12}"
                    text-anchor="middle"
                    font-size="14"
                    font-weight="700"
                    fill="#584b9f">

                    ${formatPercentage(point.score)}

                </text>
            `;
        });

        chart.innerHTML = output;

        chart.setAttribute(
            'aria-label',

            assessments.map(item =>

                `${formatDate(item.submittedAt)} ${
                    formatPercentage(item.scorePercentage)
                }`

            ).join(', ')
        );

        assessments.forEach(item => {

            const date = document.createElement('span');

            date.textContent = formatDate(
                item.submittedAt
            );

            chartDays.appendChild(date);
        });
    }

    // ==================================================
    // 13. Expand performance chart
    // ==================================================

    function expandChart() {

        if (dialog.open || chartAnchor) {
            return;
        }

        const panel = document.getElementById(
            'chart-panel'
        );

        chartAnchor = document.createElement('div');

        chartAnchor.className =
            'chart-panel chart-placeholder';

        chartAnchor.style.height =
            panel.getBoundingClientRect().height + 'px';

        chartAnchor.setAttribute(
            'aria-hidden',
            'true'
        );

        panel.before(chartAnchor);

        setText(
            'dash-dialog-title',
            'Assessment performance'
        );

        content.replaceChildren(panel);

        dialog.classList.add('chart-dialog');

        dialog.showModal();
    }

    function restoreChart() {

        if (chartAnchor) {

            chartAnchor.replaceWith(
                document.getElementById('chart-panel')
            );

            chartAnchor = null;
        }

        dialog.classList.remove('chart-dialog');
    }

    // ==================================================
    // 14. Display live notifications
    // ==================================================

    function showNotifications() {

        if (!data) {
            return;
        }

        const notifications = [];

        if (!data.targetRole) {

            notifications.push({

                title: 'Choose your target role',

                message:
                    'Select a job role to personalize your preparation.'
            });

        } else if (
            !data.latestAssessment &&
            !data.errors.includes('Assessment history')
        ) {

            notifications.push({

                title: 'Complete your first assessment',

                message:
                    'Take an assessment to identify your skill gaps.'
            });
        }

        if (
            data.latestAssessment &&
            !data.roadmap &&
            !data.errors.includes('Roadmap')
        ) {

            notifications.push({

                title: 'Your assessment is ready',

                message:
                    'Generate your personalized roadmap to begin learning.'
            });
        }

        if (data.nextStep) {

            notifications.push({

                title: 'Your next learning step',

                message: data.nextStep.title
            });
        }

        if (data.roadmap) {

            notifications.push({

                title: 'Roadmap progress',

                message:
                    `${data.completedCount} of ${data.totalSteps} learning steps completed.`
            });
        }

        if (data.roadmap?.status === 'COMPLETED') {

            notifications.push({

                title: 'Roadmap completed',

                message:
                    'Take another assessment to measure your improvement.'
            });
        }

        if (data.skillGap?.weakSkills > 0) {

            notifications.push({

                title: 'Skills requiring attention',

                message:
                    `${data.skillGap.weakSkills} weak skills identified in your latest assessment.`
            });
        }

        const html = notifications.map(item => `

            <div class="live-notification">

                <h3>${escapeHtml(item.title)}</h3>

                <p>${escapeHtml(item.message)}</p>

            </div>

        `).join('');

        showDialog(
            'Notifications',
            html || '<p>No updates available.</p>'
        );

        document.querySelectorAll(
            '.notification-button i'
        ).forEach(dot => {

            dot.hidden = true;
        });
    }

    function updateNotificationIndicator() {

        const hasUpdates = Boolean(

            data?.nextStep ||

            data?.skillGap?.weakSkills ||

            !data?.targetRole
        );

        document.querySelectorAll(
            '.notification-button i'
        ).forEach(dot => {

            dot.hidden = !hasUpdates;
        });
    }

    // ==================================================
    // 15. Dashboard navigation
    // ==================================================

    function view(name) {

        switch (name) {

            case 'dashboard':

                if (dialog.open) {
                    dialog.close();
                }

                window.scrollTo({

                    top: 0,

                    behavior: window.matchMedia(
                        '(prefers-reduced-motion: reduce)'
                    ).matches ? 'auto' : 'smooth'
                });

                break;

            case 'profile':

            case 'settings':

                refreshAfterClose = true;

                openProfile(showDialog);

                break;

            case 'assessment':

                if (dialog.open) {
                    dialog.close();
                }

                window.location.href =
                    '../../index.html?assessment=start';

                break;

            case 'results':

                openAssessmentHistory(showDialog);

                break;

            case 'roadmap':

            case 'courses':

                refreshAfterClose = true;

                openRoadmap(showDialog);

                break;

            case 'progress':

                if (dialog.open) {

                    dialog.close();

                    setTimeout(expandChart, 0);

                } else {

                    expandChart();
                }

                break;

            case 'notifications':

                showNotifications();

                break;

            case 'refresh':

                refreshDashboard();

                break;
        }
    }

    // ==================================================
    // 16. Dashboard click handling
    // ==================================================

    document.addEventListener('click', event => {

        const element = event.target.closest(
            '[data-view], [data-dashboard-step]'
        );

        if (!element) {
            return;
        }

        if (element.dataset.dashboardStep) {

            event.preventDefault();

            showLearningStep(
                element.dataset.dashboardStep
            );

            return;
        }

        if (element.dataset.view) {

            event.preventDefault();

            view(element.dataset.view);
        }
    });

    // ==================================================
    // 17. Dialog controls
    // ==================================================

    document.getElementById(
        'dash-close'
    ).addEventListener('click', () => {

        dialog.close();
    });

    dialog.addEventListener('click', event => {

        if (event.target === dialog) {

            dialog.close();
        }
    });

    dialog.addEventListener('close', () => {

        restoreChart();

        // Reload after profile or roadmap changes

        if (refreshAfterClose) {

            refreshAfterClose = false;

            refreshDashboard();
        }
    });

    // ==================================================
    // 18. Search learning steps
    // ==================================================

    search.addEventListener('input', event => {

        renderCourses(event.target.value);
    });

    document.querySelector(
        '.course-search'
    ).addEventListener('submit', event => {

        event.preventDefault();

        renderCourses(search.value);
    });

    document.getElementById(
        'global-search'
    ).addEventListener('click', () => {

        search.focus();

        document.getElementById(
            'course-panel'
        ).scrollIntoView({

            block: 'nearest',

            behavior: 'smooth'
        });
    });

    // ==================================================
    // 19. Dashboard filters
    // ==================================================

    period.addEventListener(
        'change',
        drawChart
    );

    taskPeriod.addEventListener(
        'change',
        renderTasks
    );

    skillFilter.addEventListener(
        'change',
        renderSkills
    );

    document.getElementById(
        'chart-expand'
    ).addEventListener(
        'click',
        expandChart
    );

    refreshButton?.addEventListener(
        'click',
        refreshDashboard
    );

    // ==================================================
    // 20. Initialize dashboard
    // ==================================================

    configureDashboard();

    refreshDashboard();

    // ==================================================
    // 21. AI Career Coach integration
    // ==================================================

    import('./aiCoach.js')

        .then(({ initAiCoach }) => {

            initAiCoach();
        })

        .catch(error => {

            console.error(
                'Unable to initialize AI Coach:',
                error
            );
        });

    // ==================================================
    // 22. Handle requested dashboard view
    // ==================================================

    const requestedView = new URLSearchParams(
        location.search
    ).get('view');

    const allowedViews = [

        'progress',
        'courses',
        'profile',
        'settings',
        'assessment',
        'results',
        'roadmap'
    ];

    if (allowedViews.includes(requestedView)) {

        try {

            const url = new URL(location.href);

            url.searchParams.delete('view');

            history.replaceState(
                null,
                '',
                url
            );

        } catch {

            // Continue if URL cleanup is unavailable.
        }

        view(requestedView);
    }
}

// ==================================================
// 23. Initialize after DOM is ready
// ==================================================

if (document.readyState === 'loading') {

    document.addEventListener(
        'DOMContentLoaded',
        initDashboard,
        { once: true }
    );

} else {

    initDashboard();
}