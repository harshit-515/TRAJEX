/** Original The Ascent spiral: 3D geometry projected onto Canvas 2D. */
export class Staircase {
    constructor(canvas, onSelect = () => {
    }) {
        this.canvas = canvas;
        this.ctx = canvas.getContext('2d');
        this.angle = this.targetAngle = -0.4;
        this.elevation = this.targetElevation = 0;
        this.stage = 0;
        this.stageLight = [1, 0, 0, 0];
        this.frame = 0;
        this.onSelect = onSelect;
        this.faces = [];
        this.pointer = null;
        this.gesture = null;
        this.hoverStage = null;
        this.hint = canvas.parentElement.querySelector('.scene-hint');
        this.tooltip = canvas.parentElement.querySelector('.scene-tooltip');
        this.motion = window.matchMedia('(prefers-reduced-motion: reduce)');
        if (!this.ctx)
            return;
        this.steps = this.createGeometry();
        this.bounds = this.calculateBounds();
        this.bindPointer();
        if (typeof ResizeObserver !== "undefined") {
            this.observer = new ResizeObserver(() => this.resize());
            this.observer.observe(canvas);
        }
        else {
            window.addEventListener("resize", () => this.resize());
        }
        if (this.motion.addEventListener)
            this.motion.addEventListener("change", () => this.requestDraw());
        else if (this.motion.addListener)
            this.motion.addListener(() => this.requestDraw());
        this.resize();
    }
    createGeometry() {
        const faceIndices = [[0, 1, 5, 4], [1, 2, 6, 5], [2, 3, 7, 6], [3, 0, 4, 7], [4, 5, 6, 7]];
        return Array.from({ length: 44 }, (_, i) => {
            const u = i * 0.195;
            const v = u + 0.195;
            const y = i * 0.138;
            const base = [[1.25 * Math.cos(u), y, 1.25 * Math.sin(u)], [2.6 * Math.cos(u), y, 2.6 * Math.sin(u)],
                [2.6 * Math.cos(v), y, 2.6 * Math.sin(v)], [1.25 * Math.cos(v), y, 1.25 * Math.sin(v)]];
            return { vertices: base.concat(base.map(([x, y, z]) => [x, y + 0.138, z])), faceIndices, stage: Math.floor(i / 11) };
        });
    }
    resize() {
        this.width = this.canvas.clientWidth;
        this.height = this.canvas.clientHeight;
        if (!this.width || !this.height)
            return;
        const dpr = Math.min(window.devicePixelRatio || 1, 2);
        const pixelWidth = Math.round(this.width * dpr);
        const pixelHeight = Math.round(this.height * dpr);
        if (this.canvas.width === pixelWidth && this.canvas.height === pixelHeight && this.canvas.classList.contains('is-ready'))
            return;
        this.canvas.width = pixelWidth;
        this.canvas.height = pixelHeight;
        this.ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        this.requestDraw();
    }
    setStage(stage, preserveAngle = false) {
        this.stage = stage;
        if (!preserveAngle) {
            const desired = -0.4 + stage * 0.65;
            const delta = Math.atan2(Math.sin(desired - this.angle), Math.cos(desired - this.angle));
            this.targetAngle = this.angle + delta;
        }
        this.targetElevation = stage * 0.16;
        this.requestDraw();
    }
    point(event) {
        const rect = this.canvas.getBoundingClientRect();
        return { x: (event.clientX - rect.left) * this.width / rect.width,
            y: (event.clientY - rect.top) * this.height / rect.height };
    }
    pick(point) {
        if (!point)
            return null;
        // Reverse the painter order: the visible frontmost face wins.
        for (let i = this.faces.length - 1; i >= 0; i--) {
            const { points, stage } = this.faces[i];
            let inside = false;
            for (let j = 0, k = points.length - 1; j < points.length; k = j++) {
                const [ax, ay] = points[j];
                const [bx, by] = points[k];
                if ((ay > point.y) !== (by > point.y) &&
                    point.x < (bx - ax) * (point.y - ay) / (by - ay) + ax)
                    inside = !inside;
            }
            if (inside)
                return stage;
        }
        return null;
    }
    updateHover() {
        const stage = this.gesture?.dragged ? null : this.pick(this.pointer);
        this.hoverStage = stage;
        this.canvas.style.cursor = this.gesture?.dragged ? 'grabbing' : stage !== null ? 'pointer' : 'grab';
        if (!this.tooltip)
            return;
        this.tooltip.hidden = stage === null || !this.pointer;
        if (this.tooltip.hidden)
            return;
        const names = ['Assessment', 'Analysis', 'Roadmap', 'Reassessment'];
        const label = `0${stage + 1} · ${names[stage]} — click to select`;
        if (this.tooltip.textContent !== label)
            this.tooltip.textContent = label;
        this.tooltip.style.left = `${Math.max(8, Math.min(this.width - this.tooltip.offsetWidth - 8, this.pointer.x + 16))}px`;
        this.tooltip.style.top = `${Math.max(8, Math.min(this.height - this.tooltip.offsetHeight - 8, this.pointer.y - 42))}px`;
    }
    bindPointer() {
        const c = this.canvas;
        c.addEventListener('pointerenter', event => {
            if (this.gesture)
                return;
            this.pointer = this.point(event);
            this.requestDraw();
        });
        c.addEventListener('pointermove', event => {
            const p = this.point(event);
            const prev = this.pointer;
            if (this.gesture && event.pointerId !== this.gesture.id)
                return;
            if (this.gesture) {
                const dx = p.x - this.gesture.start.x;
                const dy = p.y - this.gesture.start.y;
                if (Math.hypot(dx, dy) > 6)
                    this.gesture.dragged = true;
                if (this.gesture.dragged)
                    this.targetAngle = this.gesture.angle + dx * 0.014;
            }
            else if (event.pointerType === 'mouse' && prev && !this.motion.matches) {
                this.targetAngle += (p.x - prev.x) * 0.0045;
            }
            this.pointer = p;
            this.requestDraw();
        });
        c.addEventListener('pointerdown', event => {
            if (!event.isPrimary || event.button !== 0 || this.gesture)
                return;
            const p = this.point(event);
            this.pointer = p;
            this.targetAngle = this.angle;
            this.gesture = { id: event.pointerId, start: p, angle: this.angle, stage: this.pick(p), dragged: false };
            c.setPointerCapture(event.pointerId);
            this.requestDraw();
        });
        c.addEventListener('pointerup', event => {
            if (!this.gesture || event.pointerId !== this.gesture.id)
                return;
            const gesture = this.gesture;
            const p = this.point(event);
            this.gesture = null;
            if (c.hasPointerCapture(event.pointerId))
                c.releasePointerCapture(event.pointerId);
            this.pointer = event.pointerType === 'mouse' ? p : null;
            if (!gesture.dragged && Math.hypot(p.x - gesture.start.x, p.y - gesture.start.y) <= 6 && gesture.stage !== null)
                this.onSelect(gesture.stage);
            this.requestDraw();
        });
        const cancel = () => {
            this.gesture = null;
            this.pointer = null;
            this.requestDraw();
        };
        c.addEventListener('pointercancel', cancel);
        c.addEventListener('lostpointercapture', () => {
            if (this.gesture)
                cancel();
        });
        c.addEventListener('pointerleave', () => {
            if (!this.gesture) {
                this.pointer = null;
                this.requestDraw();
            }
        });
    }
    // Orthographic camera: scale and safe area are independent of orbit and stage.
    camera([x, y, z], angle = this.angle, elevation = this.elevation) {
        const X = x * Math.cos(angle) - z * Math.sin(angle);
        const Z = x * Math.sin(angle) + z * Math.cos(angle);
        const pitch = .27;
        const c = Math.cos(pitch);
        const s = Math.sin(pitch);
        return [X, -(y - elevation) * c + Z * s, Z * c + y * s];
    }
    calculateBounds() {
        let left = Infinity;
        let right = -Infinity;
        let top = Infinity;
        let bottom = -Infinity;
        for (let i = 0; i < 360; i++)
            for (const step of this.steps)
                for (const v of step.vertices) {
                    for (const e of [0, .48]) {
                        const [x, y] = this.camera(v, i * Math.PI / 180, e);
                        left = Math.min(left, x);
                        right = Math.max(right, x);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y);
                    }
                }
        return { left, right, top, bottom };
    }
    project(v) {
        const [x, y, depth] = this.camera(v);
        const b = this.bounds;
        const insetX = this.width < 450 ? 16 : 30;
        const insetTop = this.width < 450 ? 48 : 57;
        const insetBottom = this.width < 450 ? 54 : 57;
        const scale = Math.max(1, Math.min((this.width - 2 * insetX) / (b.right - b.left + .04), (this.height - insetTop - insetBottom) / (b.bottom - b.top + .04)));
        return [this.width / 2 + (x - (b.left + b.right) / 2) * scale,
            (insetTop + this.height - insetBottom) / 2 + (y - (b.top + b.bottom) / 2) * scale, depth];
    }
    requestDraw() {
        if (!this.ctx || this.frame || !this.width || !this.height)
            return;
        this.frame = requestAnimationFrame(() => {
            try {
                this.draw();
            }
            catch (error) {
                this.canvas.classList.remove("is-ready");
                this.canvas.previousElementSibling.style.visibility = "visible";
                console.warn("TRAJEX staircase fallback active", error);
            }
        });
    }
    draw() {
        this.frame = 0;
        const g = this.ctx;
        const reduced = this.motion.matches;
        this.angle += (this.targetAngle - this.angle) * (reduced ? 1 : 0.035);
        this.elevation += (this.targetElevation - this.elevation) * (reduced ? 1 : 0.03);
        this.stageLight = this.stageLight.map((value, i) => value + ((i === this.stage ? 1 : 0) - value) * (reduced ? 1 : .10));
        const mix = (from, to, t) => {
            const a = parseInt(from.slice(1), 16);
            const b = parseInt(to.slice(1), 16);
            return `rgb(${[16, 8, 0].map(shift => Math.round(((a >> shift) & 255) * (1 - t) + ((b >> shift) & 255) * t)).join(',')})`;
        };
        g.clearRect(0, 0, this.width, this.height);
        const faces = [];
        const stageColors = [
            ['#9184c0', '#c2b8eb', '#8274ad', '#aca0da', '#e5dfff'],
            ['#6898b6', '#a6d0e9', '#5984a2', '#88bbd9', '#def1ff'],
            ['#87a77a', '#b4d3a6', '#718c65', '#9ac08d', '#e7f7dc'],
            ['#b28b88', '#e3bcb6', '#987471', '#cfa39d', '#ffe7e1']
        ];
        const neutralColors = ['#9ca6b5', '#d4dbe4', '#828d9f', '#b6c0cf', '#f8fafc'];
        const palettes = stageColors.map((colors, stage) => neutralColors.map((color, i) => mix(color, colors[i], this.stageLight[stage])));
        for (const step of this.steps) {
            const vertices = step.vertices.map(v => this.project(v));
            const light = this.stageLight[step.stage];
            const colors = palettes[step.stage];
            step.faceIndices.forEach((indices, i) => {
                const points = indices.map(index => vertices[index]);
                faces.push({ points, depth: points.reduce((sum, p) => sum + p[2], 0) / points.length, color: colors[i], glow: i === 4 ? light : 0, stage: step.stage });
            });
        }
        // Painter's algorithm: render farther faces first.
        faces.sort((a, b) => a.depth - b.depth);
        this.faces = faces;
        this.updateHover();
        for (const face of faces) {
            g.beginPath();
            face.points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y));
            g.closePath();
            g.fillStyle = face.color;
            g.shadowBlur = 0;
            g.shadowColor = '#a79bd8';
            g.fill();
            g.shadowBlur = 0;
            g.strokeStyle = face.stage === this.hoverStage ? '#50489a' : '#525e743f';
            g.lineWidth = face.stage === this.hoverStage ? 1.25 : 0.6;
            g.stroke();
        }
        this.canvas.classList.add("is-ready");
        if (this.hint)
            this.hint.hidden = false;
        this.canvas.previousElementSibling.style.visibility = "hidden";
        // No continuous idle rendering once the camera has settled.
        if (Math.abs(this.targetAngle - this.angle) > 0.001 || Math.abs(this.targetElevation - this.elevation) > 0.001 || this.stageLight.some((v, i) => Math.abs(v - (i === this.stage ? 1 : 0)) > .001))
            this.requestDraw();
    }
}
