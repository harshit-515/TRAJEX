import {
    getSkillGapByAssessment
} from '../services/skillGapService.js';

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
// 3. Format backend labels
// ==================================================

function formatLabel(value) {

    if (value === null || value === undefined) {
        return 'Not available';
    }

    return String(value)
        .replaceAll('_', ' ')
        .toLowerCase()
        .replace(/\b\w/g, letter => letter.toUpperCase());
}

// ==================================================
// 4. Get skill status class
// ==================================================

function getStatusClass(status) {

    switch (status) {

        case 'STRONG':
            return 'gap-strong';

        case 'IMPROVEMENT_NEEDED':
            return 'gap-improvement';

        case 'WEAK':
            return 'gap-weak';

        default:
            return 'gap-neutral';
    }
}

// ==================================================
// 5. Safe progress bar width
// ==================================================

function getBarWidth(value) {

    const number = Number(value);

    if (!Number.isFinite(number)) {
        return 0;
    }

    return Math.max(
        0,
        Math.min(100, number)
    );
}

// ==================================================
// 6. Generate individual skill card
// ==================================================

function buildSkillCard(skill) {

    const statusClass = getStatusClass(
        skill.status
    );

    const achieved = getBarWidth(
        skill.achievedScore
    );

    const required = getBarWidth(
        skill.requiredScore
    );

    return `
        <div class="gap-skill-card">

            <div class="gap-skill-header">

                <h4>
                    ${escapeHtml(skill.skillName)}
                </h4>

                <span class="gap-status ${statusClass}">
                    ${escapeHtml(formatLabel(skill.status))}
                </span>

            </div>

            <div class="gap-score-row">

                <span>
                    Achieved
                    <strong>
                        ${formatPercentage(skill.achievedScore)}
                    </strong>
                </span>

                <span>
                    Required
                    <strong>
                        ${formatPercentage(skill.requiredScore)}
                    </strong>
                </span>

            </div>

            <div
                class="gap-progress"
                role="progressbar"
                aria-label="${escapeHtml(skill.skillName)}"
                aria-valuemin="0"
                aria-valuemax="100"
                aria-valuenow="${achieved}">

                <div
                    class="gap-progress-fill ${statusClass}"
                    style="width: ${achieved}%">
                </div>

                <div
                    class="gap-target-marker"
                    style="left: ${required}%">
                </div>

            </div>

            <div class="gap-skill-footer">

                <span>

                    Skill gap

                    <strong>
                        ${formatPercentage(skill.gapScore)}
                    </strong>

                </span>

                <span>

                    Priority

                    <strong>
                        ${escapeHtml(formatLabel(skill.priority))}
                    </strong>

                </span>

            </div>

        </div>
    `;
}

// ==================================================
// 7. Generate complete skill gap analysis
// ==================================================

function buildSkillGapAnalysis(analysis) {

    if (
        !analysis ||
        !Array.isArray(analysis.skillGaps)
    ) {

        throw new Error(
            'Invalid skill gap analysis response.'
        );
    }

    const skills = [...analysis.skillGaps];

    // Display largest skill gaps first

    skills.sort(
        (a, b) =>
            Number(b.gapScore) -
            Number(a.gapScore)
    );

    const readiness = getBarWidth(
        analysis.jobReadinessPercentage
    );

    const skillCards = skills.map(
        skill => buildSkillCard(skill)
    ).join('');

    return `
        <div class="skill-gap-container">

            <div class="gap-heading">

                <span class="gap-eyebrow">
                    SKILL GAP ANALYSIS
                </span>

                <h3>
                    ${escapeHtml(analysis.jobRoleName)}
                </h3>

                <p>
                    Your current performance compared
                    with the required skill levels.
                </p>

            </div>

            <div class="gap-readiness-card">

                <span class="gap-readiness-label">
                    Job readiness
                </span>

                <strong class="gap-readiness-score">
                    ${formatPercentage(
                        analysis.jobReadinessPercentage
                    )}
                </strong>

                <span class="gap-readiness-level">
                    ${escapeHtml(
                        formatLabel(analysis.readinessLevel)
                    )}
                </span>

                <div
                    class="gap-readiness-progress"
                    role="progressbar"
                    aria-label="Job readiness"
                    aria-valuemin="0"
                    aria-valuemax="100"
                    aria-valuenow="${readiness}">

                    <div
                        class="gap-readiness-fill"
                        style="width: ${readiness}%">
                    </div>

                </div>

                <p>
                    Assessment score
                    <strong>
                        ${formatPercentage(
                            analysis.overallAssessmentScore
                        )}
                    </strong>
                </p>

            </div>

            <div class="gap-summary-grid">

                <div class="gap-summary-card gap-summary-strong">

                    <strong>
                        ${escapeHtml(analysis.strongSkills)}
                    </strong>

                    <span>Strong</span>

                </div>

                <div class="gap-summary-card gap-summary-medium">

                    <strong>
                        ${escapeHtml(
                            analysis.improvementNeededSkills
                        )}
                    </strong>

                    <span>Needs improvement</span>

                </div>

                <div class="gap-summary-card gap-summary-weak">

                    <strong>
                        ${escapeHtml(analysis.weakSkills)}
                    </strong>

                    <span>Weak</span>

                </div>

            </div>

            <div class="gap-breakdown">

                <h3>Skill comparison</h3>

                <p class="gap-description">
                    ${escapeHtml(analysis.totalSkills)}
                    skills analyzed. Largest gaps appear first.
                </p>

                <div class="gap-legend">

                    <span>
                        <i class="gap-legend-achieved"></i>
                        Achieved score
                    </span>

                    <span>
                        <i class="gap-legend-target"></i>
                        Required score
                    </span>

                </div>

            <div class="gap-skills-list">

                ${skillCards || `
                    <p>No skill information available.</p>
                `}

            </div>

        </div>

        <div class="gap-roadmap-action">

            <a class="gap-analysis-btn"
               href="${new URL(
                   '../../pages/dashboard.html?view=roadmap',
                   import.meta.url
               ).href}"
               style="text-decoration: none;
                      box-sizing: border-box;">

                Open My Roadmap ↗

            </a>

            <p style="font-size: 13px;
                      color: #737681;
                      text-align: center;
                      margin-top: 10px;">

                View the learning roadmap for your
                current target role.

            </p>

        </div>

    </div>
    `;
}

// ==================================================
// 8. Attach analysis button to assessment results
// ==================================================

export function attachSkillGapAnalysis(
    assessmentId,
    container
) {

    if (!container) {
        return;
    }

    const resultContainer = container.querySelector(
        '.assessment-result-container'
    );

    if (!resultContainer) {
        return;
    }

    // Prevent duplicate buttons

    if (container.querySelector('.gap-launch-section')) {
        return;
    }

    const section = document.createElement('section');

    section.className = 'gap-launch-section';

    section.innerHTML = `
        <button
            type="button"
            class="gap-analysis-btn"
            aria-expanded="false">

            View Skill Gap Analysis ↗

        </button>

        <div class="gap-analysis-content" hidden>
        </div>
    `;

    resultContainer.after(section);

    const button = section.querySelector(
        '.gap-analysis-btn'
    );

    const content = section.querySelector(
        '.gap-analysis-content'
    );

    let loaded = false;

    let busy = false;

    // ==================================================
    // 9. Load skill gap analysis
    // ==================================================

    async function loadAnalysis() {

        if (busy) {
            return;
        }

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        // Collapse already visible analysis

        if (loaded && !content.hidden) {

            content.hidden = true;

            button.textContent =
                'View Skill Gap Analysis ↗';

            button.setAttribute(
                'aria-expanded',
                'false'
            );

            return;
        }

        // Reopen previously loaded analysis

        if (loaded) {

            content.hidden = false;

            button.textContent =
                'Hide Skill Gap Analysis ↑';

            button.setAttribute(
                'aria-expanded',
                'true'
            );

            scrollToAnalysis();

            return;
        }

        busy = true;

        button.disabled = true;

        button.textContent = 'Analyzing your skills...';

        button.setAttribute('aria-expanded', 'true');

        content.hidden = false;

        content.innerHTML = `
            <div class="gap-loading" role="status">

                Loading your skill gap analysis...

            </div>
        `;

        try {

            const analysis =
                await getSkillGapByAssessment(
                    assessmentId
                );

            if (!section.isConnected) {
                return;
            }

            if (
                Number(analysis?.assessmentId) !==
                Number(assessmentId)
            ) {

                throw new Error(
                    'Assessment result mismatch.'
                );
            }

            content.innerHTML =
                buildSkillGapAnalysis(analysis);

            loaded = true;

            button.textContent =
                'Hide Skill Gap Analysis ↑';

            scrollToAnalysis();

        } catch (error) {

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            if (!section.isConnected) {
                return;
            }

            let errorMessage =
                'Unable to load skill gap analysis.';

            if (error.status === 404) {

                errorMessage =
                    'No skill gap analysis was found for this assessment.';

            } else if (error.status === 403) {

                errorMessage =
                    'You cannot access this assessment.';

            } else if (error.status === 400) {

                errorMessage =
                    'A completed assessment is required.';

            } else if (error.status >= 500) {

                errorMessage =
                    'Server error. Please try again later.';
            }

            content.innerHTML = `
                <div class="gap-error" role="alert">

                    ${escapeHtml(errorMessage)}

                </div>
            `;

            button.textContent = 'Try again';

        } finally {

            busy = false;

            button.disabled = false;
        }
    }

    // ==================================================
    // 10. Scroll to skill gap analysis
    // ==================================================

    function scrollToAnalysis() {

        content.scrollIntoView({

            behavior: window.matchMedia(
                '(prefers-reduced-motion: reduce)'
            ).matches ? 'auto' : 'smooth',

            block: 'start'
        });
    }

    button.addEventListener(
        'click',
        loadAnalysis
    );
}