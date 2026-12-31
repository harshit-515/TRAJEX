import {
    getStepResources
} from '../services/roadmapService.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

// ==================================================
// 1. Format backend labels
// ==================================================

function formatLabel(value) {

    if (!value) {
        return 'Not specified';
    }

    return String(value)
        .replaceAll('_', ' ')
        .toLowerCase()
        .replace(/\b\w/g, letter => letter.toUpperCase());
}

// ==================================================
// 2. Validate external resource URLs
// ==================================================

function getSafeUrl(value) {

    try {

        const url = new URL(value);

        if (
            url.protocol !== 'https:' ||
            url.username ||
            url.password
        ) {
            return null;
        }

        return url.href;

    } catch {

        return null;
    }
}

// ==================================================
// 3. Resource type styling
// ==================================================

function getResourceTypeClass(type) {

    switch (type) {

        case 'VIDEO':
            return 'resource-video';

        case 'ARTICLE':
            return 'resource-article';

        case 'DOCUMENTATION':
            return 'resource-documentation';

        case 'COURSE':
            return 'resource-course';

        case 'PRACTICE':
            return 'resource-practice';

        case 'PROJECT':
            return 'resource-project';

        default:
            return 'resource-default';
    }
}

// ==================================================
// 4. Difficulty styling
// ==================================================

function getDifficultyClass(difficulty) {

    switch (difficulty) {

        case 'BEGINNER':
        case 'EASY':
            return 'resource-beginner';

        case 'INTERMEDIATE':
        case 'MEDIUM':
            return 'resource-intermediate';

        case 'ADVANCED':
        case 'HARD':
            return 'resource-advanced';

        default:
            return 'resource-default';
    }
}

// ==================================================
// 5. Create individual resource card
// ==================================================

function createResourceCard(resource, index) {

    const card = document.createElement('article');

    card.className = 'learning-resource-card';

    // Resource header

    const header = document.createElement('div');

    header.className = 'learning-resource-header';

    const number = document.createElement('span');

    number.className = 'learning-resource-number';

    number.textContent = String(index + 1)
        .padStart(2, '0');

    const heading = document.createElement('div');

    heading.className = 'learning-resource-heading';

    const title = document.createElement('h5');

    title.textContent =
        resource.title || 'Learning resource';

    const platform = document.createElement('span');

    platform.className = 'learning-resource-platform';

    platform.textContent =
        resource.platform || 'External resource';

    heading.append(title, platform);

    header.append(number, heading);

    card.appendChild(header);

    // Resource description

    if (resource.description) {

        const description = document.createElement('p');

        description.className =
            'learning-resource-description';

        description.textContent =
            resource.description;

        card.appendChild(description);
    }

    // Resource badges

    const badges = document.createElement('div');

    badges.className = 'learning-resource-badges';

    // Resource type

    const typeBadge = document.createElement('span');

    typeBadge.className =
        `resource-badge ${
            getResourceTypeClass(resource.resourceType)
        }`;

    typeBadge.textContent = formatLabel(
        resource.resourceType
    );

    // Difficulty

    const difficultyBadge =
        document.createElement('span');

    difficultyBadge.className =
        `resource-badge ${
            getDifficultyClass(resource.difficulty)
        }`;

    difficultyBadge.textContent = formatLabel(
        resource.difficulty
    );

    // Free or paid

    const priceBadge = document.createElement('span');

    priceBadge.className = 'resource-badge';

    if (resource.free === true) {

        priceBadge.classList.add('resource-free');

        priceBadge.textContent = 'Free';

    } else if (resource.free === false) {

        priceBadge.classList.add('resource-paid');

        priceBadge.textContent = 'Paid';

    } else {

        priceBadge.classList.add('resource-default');

        priceBadge.textContent = 'Price unknown';
    }

    badges.append(
        typeBadge,
        difficultyBadge,
        priceBadge
    );

    card.appendChild(badges);

    // External resource link

    const safeUrl = getSafeUrl(resource.url);

    if (safeUrl) {

        const link = document.createElement('a');

        link.className = 'learning-resource-link';

        link.href = safeUrl;

        link.target = '_blank';

        link.rel = 'noopener noreferrer';

        link.textContent = 'Open resource ↗';

        link.setAttribute(
            'aria-label',
            `Open ${resource.title || 'resource'} in a new tab`
        );

        card.appendChild(link);

    } else {

        const unavailable = document.createElement('p');

        unavailable.className =
            'learning-resource-unavailable';

        unavailable.textContent =
            'Resource link unavailable.';

        card.appendChild(unavailable);
    }

    return card;
}

// ==================================================
// 6. Render resource list
// ==================================================

function renderResources(container, resources) {

    container.replaceChildren();

    if (resources.length === 0) {

        const empty = document.createElement('div');

        empty.className = 'learning-resource-empty';

        empty.textContent =
            'No learning resources available for this step.';

        container.appendChild(empty);

        return;
    }

    const heading = document.createElement('h4');

    heading.className = 'learning-resources-title';

    heading.textContent =
        `Recommended resources (${resources.length})`;

    container.appendChild(heading);

    const list = document.createElement('div');

    list.className = 'learning-resources-list';

    resources.forEach((resource, index) => {

        list.appendChild(
            createResourceCard(resource, index)
        );
    });

    container.appendChild(list);
}

// ==================================================
// 7. Create resource toggle for a roadmap step
// ==================================================

function setupResourceToggle(container, step) {

    if (container.dataset.initialized === 'true') {
        return;
    }

    container.dataset.initialized = 'true';

    const stepId = Number(step.stepId);

    if (!Number.isSafeInteger(stepId) || stepId <= 0) {
        return;
    }

    // Final revision steps may have no linked skill

    if (step.skillId == null) {

        const revision = document.createElement('p');

        revision.className = 'learning-resource-revision';

        revision.textContent =
            'Review the learning resources from your previous steps.';

        container.appendChild(revision);

        return;
    }

    // Create View Resources button

    const button = document.createElement('button');

    button.type = 'button';

    button.className = 'learning-resources-btn';

    button.textContent = 'View Learning Resources ↓';

    button.setAttribute('aria-expanded', 'false');

    // Create resource content container

    const content = document.createElement('div');

    content.className = 'learning-resources-content';

    content.id = `learning-resources-${stepId}`;

    content.hidden = true;

    button.setAttribute(
        'aria-controls',
        content.id
    );

    container.append(button, content);

    let loaded = false;

    let busy = false;

    // ==================================================
    // 8. Handle resource loading
    // ==================================================

    button.addEventListener('click', async () => {

        if (busy) {
            return;
        }

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        // Collapse resources

        if (loaded && !content.hidden) {

            content.hidden = true;

            button.textContent =
                'View Learning Resources ↓';

            button.setAttribute(
                'aria-expanded',
                'false'
            );

            return;
        }

        // Reopen loaded resources

        if (loaded) {

            content.hidden = false;

            button.textContent =
                'Hide Learning Resources ↑';

            button.setAttribute(
                'aria-expanded',
                'true'
            );

            return;
        }

        // Fetch resources from backend

        busy = true;

        button.disabled = true;

        button.textContent = 'Loading resources...';

        button.setAttribute(
            'aria-expanded',
            'true'
        );

        content.hidden = false;

        content.innerHTML = `
            <div class="learning-resource-loading"
                 role="status">

                Loading recommended resources...

            </div>
        `;

        try {

            const resources = await getStepResources(
                stepId
            );

            if (!container.isConnected) {
                return;
            }

            renderResources(
                content,
                resources
            );

            loaded = true;

            button.textContent =
                'Hide Learning Resources ↑';

        } catch (error) {

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            if (!container.isConnected) {
                return;
            }

            let errorMessage =
                'Unable to load learning resources.';

            if (error.status === 404) {

                errorMessage =
                    'Roadmap step or resources not found.';

            } else if (error.status === 403) {

                errorMessage =
                    'You cannot access these resources.';

            } else if (error.status >= 500) {

                errorMessage =
                    'Server error. Please try again later.';

            } else if (!error.status) {

                errorMessage =
                    'Unable to load resources. Check your connection and try again.';
            }

            content.replaceChildren();

            const errorBox = document.createElement('div');

            errorBox.className = 'learning-resource-error';

            errorBox.setAttribute('role', 'alert');

            errorBox.textContent = errorMessage;

            content.appendChild(errorBox);

            button.textContent = 'Try again';

        } finally {

            busy = false;

            button.disabled = false;
        }
    });
}

// ==================================================
// 9. Initialize learning resource integration
// ==================================================

export function initLearningResources(roadmap) {

    if (
        !roadmap ||
        !Array.isArray(roadmap.steps)
    ) {
        return;
    }

    const containers = document.querySelectorAll(
        '[data-resource-step]'
    );

    const stepMap = new Map(
        roadmap.steps.map(step => [
            Number(step.stepId),
            step
        ])
    );

    containers.forEach(container => {

        const stepId = Number(
            container.dataset.resourceStep
        );

        const step = stepMap.get(stepId);

        if (!step) {
            return;
        }

        setupResourceToggle(
            container,
            step
        );
    });
}