import {
    fetchJobRoles,
    fetchRoleSkills
} from '../services/roleService.js';

export function initPreview() {

    const root = document.querySelector('.lab-window');

    if (!root) return;

    const select = root.querySelector('#lab-role');
    const display = root.querySelector('#lab-display');

    if (!select || !display) return;

    const chapters = [
        ...document.querySelectorAll('[data-lab-chapter]')
    ];

    const tabs = [
        ...root.querySelectorAll('[data-lab-tab]')
    ];

    const motion = matchMedia(
        '(prefers-reduced-motion: reduce)'
    );

    const mobile = matchMedia('(max-width:900px)');

    let stage = 0;
    let scheduled = false;
    let lastScroll = 0;
    let manualUntil = 0;
    let requestId = 0;
    let roles = [];

    // ==========================================
    // 1. Escape dynamic HTML
    // ==========================================

    function escapeHtml(value) {
        return String(value ?? '').replace(
            /[&<>"']/g,
            character => ({
                '&': '&amp;',
                '<': '&lt;',
                '>': '&gt;',
                '"': '&quot;',
                "'": '&#39;'
            })[character]
        );
    }

    // ==========================================
    // 2. Load job roles from backend
    // ==========================================

    async function loadRoles() {

        select.disabled = true;

        display.textContent = 'Loading career options...';

        try {

            roles = await fetchJobRoles();

            if (!Array.isArray(roles) || !roles.length) {
                throw new Error('No job roles available.');
            }

            select.replaceChildren();

            roles.forEach(role => {

                const option = document.createElement('option');

                option.value = role.id;
                option.textContent = role.name;

                select.appendChild(option);

            });

            select.disabled = false;

            await loadSkills();

        } catch (error) {

            console.error('Role loading error:', error);

            showError(
                'Unable to load career options.',
                loadRoles
            );

        }
    }

    // ==========================================
    // 3. Load required skills
    // ==========================================

    async function loadSkills() {

        const currentRequest = ++requestId;

        const role = roles.find(
            item => String(item.id) === select.value
        );

        if (!role) return;

        display.textContent = 'Loading required skills...';

        try {

            const skills = await fetchRoleSkills(role.id);

            if (currentRequest !== requestId) return;

            if (!Array.isArray(skills) || !skills.length) {

                display.textContent =
                    'No skill requirements available.';

                return;
            }

            render(role, skills);

        } catch (error) {

            if (currentRequest !== requestId) return;

            console.error('Skill loading error:', error);

            showError(
                'Unable to load skill requirements.',
                loadSkills
            );

        }
    }

    // ==========================================
    // 4. Display errors
    // ==========================================

    function showError(message, retry) {

        const paragraph = document.createElement('p');

        paragraph.textContent = message;

        const button = document.createElement('button');

        button.type = 'button';
        button.className = 'button button--primary';
        button.textContent = 'Try again';

        button.addEventListener('click', retry);

        display.replaceChildren(paragraph, button);
    }

    // ==========================================
    // 5. Render career information
    // ==========================================

    function render(role, skills) {

        const topSkills = [...skills]
            .sort(
                (a, b) =>
                    Number(b.requiredScore) -
                    Number(a.requiredScore)
            )
            .slice(0, 3);

        const skillRows = topSkills.map(skill => `

            <div class="lab-data-row">

                <span>
                    ${escapeHtml(skill.skillName)}
                </span>

                <span>
                    ${escapeHtml(skill.requiredScore)}% target
                </span>

            </div>

        `).join('');

        const skillBars = topSkills.map(skill => {

            const score = Math.min(
                100,
                Math.max(0, Number(skill.requiredScore) || 0)
            );

            return `

                <div class="lab-skill">

                    ${escapeHtml(skill.skillName)}

                    <span>${score}% required</span>

                    <div class="skill-track"
                         style="--target:${score}%">

                        <i style="width:${score}%"></i>

                        <b></b>

                    </div>

                </div>

            `;

        }).join('');

        const pages = [

            `
                <h3>${escapeHtml(role.name)}</h3>

                <p>${escapeHtml(role.description)}</p>

                ${skillRows}
            `,

            `
                <h3>Required skill levels</h3>

                <p>
                    ${skills.length} skills required
                    for this career.
                </p>

                ${skillBars}
            `,

            `
                <h3>Build your learning roadmap</h3>

                <p>
                    Complete an assessment to receive
                    personalized learning recommendations.
                </p>

                <div class="lab-data-row">
                    <span>01</span>
                    <span>Identify skill gaps</span>
                </div>

                <div class="lab-data-row">
                    <span>02</span>
                    <span>Study recommended resources</span>
                </div>

                <div class="lab-data-row">
                    <span>03</span>
                    <span>Track your progress</span>
                </div>
            `,

            `
                <h3>Reassess and improve</h3>

                <p>
                    Take another assessment to measure
                    your improvement and update your
                    career readiness.
                </p>

                <a href="index.html?assessment=start"
                   class="button button--primary">

                    Take Assessment ↗

                </a>

                <a href="src/pages/dashboard.html"
                   class="auth-text-link">

                    Open Dashboard →

                </a>
            `

        ];

        display.innerHTML = pages.map((markup, index) => `

            <div aria-hidden="${index !== stage}"
                 ${index !== stage ? 'inert' : ''}>

                ${markup}

            </div>

        `).join('');

        update(false);
    }

    // ==========================================
    // 6. Preserve existing animations
    // ==========================================

    function update(animate = true) {

        [...display.children].forEach((element, index) => {

            if (element.tagName !== 'DIV') return;

            element.setAttribute(
                'aria-hidden',
                String(index !== stage)
            );

            element.inert = index !== stage;

            element.getAnimations().forEach(
                animation => animation.cancel()
            );

            if (index === stage && animate && !motion.matches) {

                element.animate(
                    [
                        {
                            opacity: 0.45,
                            transform: 'translateY(10px)'
                        },
                        {
                            opacity: 1,
                            transform: 'translateY(0)'
                        }
                    ],
                    {
                        duration: 420,
                        easing: 'cubic-bezier(.2,.75,.2,1)'
                    }
                );

                element.querySelectorAll('.skill-track i')
                    .forEach(bar => {

                        bar.animate(
                            [
                                { transform: 'scaleX(0)' },
                                { transform: 'scaleX(1)' }
                            ],
                            {
                                duration: 650,
                                easing: 'ease-out'
                            }
                        );

                    });
            }
        });

        tabs.forEach((button, index) => {

            button.setAttribute(
                'aria-pressed',
                String(index === stage)
            );

        });

        chapters.forEach((chapter, index) => {

            chapter.classList.toggle(
                'is-current',
                index === stage
            );

        });

        const progress = root.querySelector('.lab-progress i');

        if (progress) {
            progress.style.width = `${(stage + 1) * 25}%`;
        }
    }

    // ==========================================
    // 7. Handle navigation
    // ==========================================

    function go(index) {

        if (stage === index) return;

        stage = index;

        update();
    }

    select.addEventListener('change', loadSkills);

    tabs.forEach((button, index) => {

        button.addEventListener('click', () => {

            manualUntil = performance.now() + 1200;

            go(index);

        });

    });

    // ==========================================
    // 8. Scroll animation
    // ==========================================

    function onScroll() {

        scheduled = false;

        if (
            mobile.matches ||
            motion.matches ||
            performance.now() < manualUntil ||
            chapters.length < 4
        ) {
            return;
        }

        const y = window.innerHeight * 0.52;

        const first = chapters[0].getBoundingClientRect();

        const last = chapters[3].getBoundingClientRect();

        if (first.top > y || last.bottom < y) return;

        const index = chapters.findIndex(element => {

            const rect = element.getBoundingClientRect();

            return rect.top <= y && rect.bottom > y;

        });

        if (index !== -1) go(index);
    }

    window.addEventListener('scroll', () => {

        if (window.scrollY === lastScroll) return;

        lastScroll = window.scrollY;

        if (!scheduled) {

            scheduled = true;

            requestAnimationFrame(onScroll);

        }

    }, { passive: true });

    // ==========================================
    // 9. Initialize
    // ==========================================

    loadRoles();
}