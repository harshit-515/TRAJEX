import { landingStages } from '../data/landingStages.js';
import { Staircase } from '../components/staircase.js';

export function initLanding() {
    let staircase;
    try {
        staircase = new Staircase(document.getElementById('staircase'), index => selectStage(index, false, true, true));
    }
    catch (error) {
        console.warn('TRAJEX staircase fallback active', error);
    }
    const tabs = [...document.querySelectorAll('[role="tab"]')];
    const panel = document.getElementById('stage-panel');
    let stage = 0;
    let initialized = false;
    // Reserve the maximum natural height independently for both content columns.
    const liveColumns = [...panel.children];
    const fields = (data, i) => ({ 'stage-tag': `Stage ${String(i + 1).padStart(2, '0')} — ${data.name}`,
        'stage-title': data.title, 'stage-text': data.text, 'stage-output': data.output, 'stage-description': data.description });
    for (const live of liveColumns) {
        const stack = document.createElement('div');
        stack.className = 'stage-stack';
        live.before(stack);
        stack.append(live);
        live.classList.add('stage-live');
        landingStages.forEach((data, i) => {
            const measure = live.cloneNode(true);
            measure.classList.remove('stage-live');
            measure.classList.add('stage-measure');
            measure.setAttribute('aria-hidden', 'true');
            measure.inert = true;
            for (const node of measure.querySelectorAll('[id]')) {
                const value = fields(data, i)[node.id];
                if (value !== undefined)
                    node.textContent = value;
                node.removeAttribute('id');
            }
            stack.append(measure);
        });
    }
    const motion = matchMedia('(prefers-reduced-motion: reduce)');

    function animateContent() {
        if (motion.matches)
            return;
        for (const el of [...liveColumns, document.querySelector('#scene-word'), document.querySelector('.scene-label')]) {
            if (!el.animate)
                continue;
            el.getAnimations().forEach(a => a.cancel());
            el.animate([{ opacity: .72, transform: 'translateY(7px)' }, { opacity: 1, transform: 'translateY(0)' }], { duration: 420, easing: 'cubic-bezier(.2,.7,.2,1)' });
        }
    }

    function selectStage(index, focus = false, announce = true, preserveAngle = false) {
        const previous = stage;
        stage = (index + landingStages.length) % landingStages.length;
        const data = landingStages[stage];
        const number = String(stage + 1).padStart(2, '0');
        const values = { 'scene-word': data.word, 'scene-number': `${number}.`, 'scene-caption': data.caption,
            'stage-tag': `Stage ${number} — ${data.name}`, 'stage-title': data.title, 'stage-text': data.text,
            'stage-output': data.output, 'stage-description': data.description };
        for (const [id, value] of Object.entries(values))
            document.getElementById(id).textContent = value;
        tabs.forEach((tab, i) => {
            tab.setAttribute('aria-selected', String(i === stage));
            tab.tabIndex = i === stage ? 0 : -1;
        });
        panel.setAttribute('aria-labelledby', tabs[stage].id);
        if (staircase)
            staircase.setStage(stage, preserveAngle);
        if (initialized && previous !== stage)
            animateContent();
        initialized = true;
        if (focus)
            tabs[stage].focus({ preventScroll: true });
        if (announce)
            document.getElementById('stage-announcement').textContent = `Stage ${stage + 1} of ${landingStages.length}: ${data.name}. ${data.output}.`;
    }
    tabs.forEach((tab, i) => {
        tab.addEventListener('click', () => selectStage(i));
        tab.addEventListener('keydown', event => {
            const targets = { ArrowRight: i + 1, ArrowLeft: i - 1, Home: 0, End: tabs.length - 1 };
            if (!Object.prototype.hasOwnProperty.call(targets, event.key))
                return;
            event.preventDefault();
            selectStage(targets[event.key], true, false);
        });
    });
    document.getElementById('previous-stage').addEventListener('click', () => selectStage(stage - 1));
    document.getElementById('next-stage').addEventListener('click', () => selectStage(stage + 1));
    selectStage(0, false, false);
}
