import {
    getAssessmentResult,
    getAssessmentHistory
} from '../services/assessmentService.js';
import {
    attachSkillGapAnalysis
} from './skillGap.js';
import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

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
// 2. Format percentage
// ==================================================

function formatScore(value) {

    if (value === null || value === undefined) {
        return 'N/A';
    }

    const score = Number(value);

    if (!Number.isFinite(score)) {
        return 'N/A';
    }

    return `${Number(score.toFixed(2))}%`;
}

// ==================================================
// 3. Format date
// ==================================================

function formatDate(value) {

    if (!value) {
        return 'Not available';
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return 'Not available';
    }

    return date.toLocaleString('en-IN', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    });
}

// ==================================================
// 4. Score color classification
// ==================================================

function getScoreClass(value) {

    const score = Number(value);

    if (score >= 75) {
        return 'result-strong';
    }

    if (score >= 50) {
        return 'result-medium';
    }

    return 'result-weak';
}

// ==================================================
// 5. Generate detailed assessment result HTML
// ==================================================

export function buildAssessmentResult(result) {

    if (
        !result ||
        !Array.isArray(result.skillResults)
    ) {
        throw new Error('Invalid assessment result.');
    }

    const skills = [...result.skillResults];

    // Highest scoring skills first

    skills.sort(
        (a, b) =>
            Number(b.scorePercentage) -
            Number(a.scorePercentage)
    );

    const overallClass = getScoreClass(
        result.scorePercentage
    );

    const skillRows = skills.map(skill => {

        const score = Math.max(
            0,
            Math.min(
                100,
                Number(skill.scorePercentage) || 0
            )
        );

        const scoreClass = getScoreClass(score);

        return `
            <div class="result-skill-item">

                <div class="result-skill-header">

                    <strong>
                        ${escapeHtml(skill.skillName)}
                    </strong>

                    <span class="result-skill-score ${scoreClass}">
                        ${formatScore(skill.scorePercentage)}
                    </span>

                </div>

                <div
                    class="result-progress"
                    role="progressbar"
                    aria-label="${escapeHtml(skill.skillName)}"
                    aria-valuemin="0"
                    aria-valuemax="100"
                    aria-valuenow="${score}">

                    <div
                        class="result-progress-fill ${scoreClass}"
                        style="width: ${score}%">
                    </div>

                </div>

                <div class="result-skill-meta">

                    <span>
                        ${escapeHtml(skill.correctAnswers)}
                        of
                        ${escapeHtml(skill.totalQuestions)}
                        correct
                    </span>

                    <span>
                        ${escapeHtml(skill.incorrectAnswers)}
                        incorrect
                    </span>

                </div>

            </div>
        `;

    }).join('');

    return `
        <div class="assessment-result-container">

            <div class="result-role-header">

                <span class="result-completed-badge">
                    ✓ Assessment completed
                </span>

                <h3>
                    ${escapeHtml(result.jobRoleName)}
                </h3>

                <p>
                    ${escapeHtml(formatDate(result.submittedAt))}
                </p>

            </div>

            <div class="result-overall-card">

                <span class="result-overall-label">
                    Overall score
                </span>

                <strong class="result-overall-score ${overallClass}">
                    ${formatScore(result.scorePercentage)}
                </strong>

                <p>
                    You answered
                    ${escapeHtml(result.correctAnswers)}
                    out of
                    ${escapeHtml(result.totalQuestions)}
                    questions correctly.
                </p>

            </div>

            <div class="result-stat-grid">

                <div class="result-stat-card">

                    <strong>
                        ${escapeHtml(result.totalQuestions)}
                    </strong>

                    <span>Questions</span>

                </div>

                <div class="result-stat-card">

                    <strong class="result-strong">
                        ${escapeHtml(result.correctAnswers)}
                    </strong>

                    <span>Correct</span>

                </div>

                <div class="result-stat-card">

                    <strong class="result-weak">
                        ${escapeHtml(result.incorrectAnswers)}
                    </strong>

                    <span>Incorrect</span>

                </div>

            </div>

            <div class="result-skills-section">

                <h3>Skill-wise performance</h3>

                <p class="result-subtitle">
                    Your performance across ${skills.length} skills.
                </p>

                <div class="result-skills-list">

                    ${skillRows || `
                        <p>No individual skill results available.</p>
                    `}

                </div>

            </div>

        </div>
    `;
}

// ==================================================
// 6. Display results immediately after submission
// ==================================================

export function displaySubmittedResult(
    result,
    container,
    dialog
) {

    container.innerHTML = `
        <h2 id="assessment-dialog-title">
            Your assessment results
        </h2>

        ${buildAssessmentResult(result)}

        <div class="assessment-result-actions">

            <a class="button button--primary"
               href="src/pages/dashboard.html?view=results">

                Assessment history ↗

            </a>

            <a class="button button--dark"
               href="src/pages/dashboard.html">

                Go to dashboard

            </a>

        </div>
    `;
    attachSkillGapAnalysis(
        result.assessmentId,
        container
    );

    dialog.scrollTop = 0;

    const title = container.querySelector('h2');

    title.tabIndex = -1;

    title.focus({
        preventScroll: true
    });
}

// ==================================================
// 7. Open assessment history
// ==================================================

export async function openAssessmentHistory(showDialog) {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        return;
    }

    showDialog(
        'Assessment history',
        `
        <div id="assessment-history-loading"
             class="assessment-result-loading"
             role="status">

            Loading your assessment history...

        </div>
        `
    );

    const loading = document.getElementById(
        'assessment-history-loading'
    );

    const dialog = document.getElementById(
        'dash-dialog'
    );

    try {

        const history = await getAssessmentHistory();

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        if (!Array.isArray(history)) {
            throw new Error('Invalid assessment history.');
        }

        // Display completed assessments only

        const completed = history.filter(
            assessment =>
                assessment.status === 'COMPLETED'
        );

        // Latest assessment first

        completed.sort(
            (a, b) =>
                new Date(b.submittedAt).getTime() -
                new Date(a.submittedAt).getTime()
        );

        if (completed.length === 0) {

            showDialog(
                'Assessment history',
                `
                <div class="assessment-result-empty">

                    <h3>No completed assessments yet</h3>

                    <p>
                        Complete your first assessment to
                        view your detailed results.
                    </p>

                    <button
                        type="button"
                        class="button button--primary"
                        data-view="assessment">

                        Take Assessment ↗

                    </button>

                </div>
                `
            );

            return;
        }

        const cards = completed.map(item => {

            const scoreClass = getScoreClass(
                item.scorePercentage
            );

            return `
                <div class="assessment-history-card">

                    <div class="assessment-history-header">

                        <h3>
                            ${escapeHtml(item.jobRoleName)}
                        </h3>

                        <strong class="${scoreClass}">
                            ${formatScore(item.scorePercentage)}
                        </strong>

                    </div>

                    <p class="assessment-history-date">
                        ${escapeHtml(formatDate(item.submittedAt))}
                    </p>

                    <p>
                        ${escapeHtml(item.correctAnswers)}
                        /
                        ${escapeHtml(item.totalQuestions)}
                        correct answers
                    </p>

                    <button
                        type="button"
                        class="result-view-btn"
                        data-result-id="${escapeHtml(item.assessmentId)}">

                        View detailed results ↗

                    </button>

                </div>
            `;

        }).join('');

        showDialog(
            'Assessment history',
            `
            <div class="assessment-history-container">

                <p class="result-subtitle">
                    ${completed.length}
                    completed assessment${completed.length === 1 ? '' : 's'}
                </p>

                ${cards}

            </div>
            `
        );

        dialog.scrollTop = 0;

        document.querySelectorAll(
            '[data-result-id]'
        ).forEach(button => {

            button.addEventListener('click', () => {

                const assessmentId = Number(
                    button.dataset.resultId
                );

                openDetailedResult(
                    assessmentId,
                    showDialog
                );
            });
        });

    } catch (error) {

        if (!isLoggedIn()) {
            logoutAndRedirect();
            return;
        }

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        showDialog(
            'Assessment history',
            `
            <div class="assessment-result-error">

                <p>
                    Unable to load assessment history.
                </p>

                <button type="button"
                        class="result-view-btn"
                        id="retry-history">

                    Try again

                </button>

            </div>
            `
        );

        document.getElementById(
            'retry-history'
        ).addEventListener('click', () => {

            openAssessmentHistory(showDialog);
        });
    }
}

// ==================================================
// 8. Open a previous assessment result
// ==================================================

export async function openDetailedResult(
    assessmentId,
    showDialog
) {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        return;
    }

    showDialog(
        'Assessment results',
        `
        <div id="detailed-result-loading"
             class="assessment-result-loading"
             role="status">

            Loading assessment results...

        </div>
        `
    );

    const loading = document.getElementById(
        'detailed-result-loading'
    );

    const dialog = document.getElementById(
        'dash-dialog'
    );

    try {

        const result = await getAssessmentResult(
            assessmentId
        );

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        showDialog(
            'Assessment results',
            `
            ${buildAssessmentResult(result)}

            <div class="assessment-result-actions">

                <button
                    type="button"
                    class="result-view-btn"
                    id="back-to-history">

                    ← Back to history

                </button>

                <button
                    type="button"
                    class="button button--primary"
                    data-view="assessment">

                    Take another assessment ↗

                </button>

            </div>
            `
        );
        attachSkillGapAnalysis(
            result.assessmentId,
            document.getElementById('dash-dialog-content')
        );
        dialog.scrollTop = 0;

        document.getElementById(
            'back-to-history'
        ).addEventListener('click', () => {

            openAssessmentHistory(showDialog);
        });

    } catch (error) {

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        let errorMessage =
            'Unable to load assessment results.';

        if (error.status === 404) {

            errorMessage =
                'Assessment results were not found.';

        } else if (error.status === 403) {

            errorMessage =
                'You cannot access this assessment.';

        } else if (error.status >= 500) {

            errorMessage =
                'Server error. Please try again later.';
        }

        showDialog(
            'Assessment results',
            `
            <div class="assessment-result-error">

                <p>${escapeHtml(errorMessage)}</p>

                <button
                    type="button"
                    class="result-view-btn"
                    id="result-error-back">

                    Back to history

                </button>

            </div>
            `
        );

        document.getElementById(
            'result-error-back'
        ).addEventListener('click', () => {

            openAssessmentHistory(showDialog);
        });
    }
}