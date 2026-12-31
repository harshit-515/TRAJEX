# TRAJEX — The Ascent | v1.7.2


## v1.7.2 — Source coding style

The reference for handwritten frontend style is the user's Travel website (`assets/script.js`, `assets/style.css`, `assets/dashboard.css`, and the JavaScript/markup in the main and dashboard views). This is a source-only refinement, not a UI redesign or a migration to PHP/CodeIgniter.

### Coding conventions for future contributions

- Use four-space indentation and readable blocks rather than minified or densely packed code. Write CSS declarations on separate lines, with a blank line between rules. Keep selector and cascade order intact.
- Prefer direct `document.getElementById`, `document.querySelector`, and `document.querySelectorAll` calls instead of custom shorthand selector functions. Use short, meaningful local names such as `course_list` and `card`; use `let` for mutable variables and preserve `const` where values need not be reassigned.
- Use ordinary event listeners, explicit functions and understandable `if`/`else` logic. Use arrow callbacks and `forEach` where they make the code clearer. Separate variable declarations and logical sections. Use brief comments that identify sections or explain non-obvious logic.
- For repeated cards, follow the Travel pattern of selecting the container, creating the element, filling its markup and appending it. Continue escaping dynamic values when using HTML strings. Do not copy reference-site assets, credentials, backend code, dependencies or bugs.
- Keep the established TRAJEX modules, class names, IDs, accessibility attributes, validation, animation mathematics and existing project structure. Generated local-file preview scripts are rebuilt from the module sources rather than maintained independently.

### Changes in this release

All six HTML pages, all CSS files and JavaScript modules/preview bundles have been reformatted. Direct DOM lookups replace shorthand helpers in the dashboard and auth code. Dashboard course rendering now uses `createElement` and `appendChild` with escaped content. Existing CSS selector/declaration order and values, HTML tag attributes and visible text were preserved. Some specialized rendering and validation functions remain deliberately structured to protect their behavior; this is a close style adaptation rather than a literal reproduction of every inconsistency in the reference.

### Verification

All JavaScript files passed Node syntax checks. Parsed HTML tag/attribute order and non-whitespace text nodes match v1.7.1. Parsed CSS rules and declaration values/order match v1.7.1. Isolated Chromium with embedded assets and generated preview scripts passed landing stage switching (constant page height), mouse rotation, navigation collapse/restoration, sample assessment and roadmap handoff, dashboard chart expansion/restoration (938px before and during expansion at 1366×768), period switching, course search, task toggle and sample submissions on the four authentication pages. No page errors were observed. Horizontal overflow checks passed on the landing, dashboard and signup at 1920×1080, 1024×600, 768×900 and 390×844. Direct file navigation was blocked; actual Live Server/module loading, external fonts, full drag/step-hit regression and other browser engines were not tested in this release. Authentication and assessment remain frontend demonstrations.

## v1.7.1 — Hero legibility and alignment

- The four decorative stage words now use a solid lavender-slate fill (`#756c9d`), rather than a transparent fill and faint stroke. Text scales to the sculpture area and sits slightly right of center to reduce overlap at the initial camera angle. The staircase remains in front of the word, so some occlusion during rotation is intentional.
- Refined hero heading spacing, CTA alignment, 44px circular stage controls, control borders and interaction-hint clearance. No gradients added.
- Only `src/css/pages/landing.css` and this README changed. All JavaScript, staircase geometry, navigation, assessment, dashboard, authentication and folder paths remain unchanged.

**Verification for v1.7.1:** Isolated Chromium preview with local styles and classic preview bundle, fallback fonts, at 1366×768, 1024×600, 768×900 and 390×844. All four words fit in the scene; the scene bounds and document height stayed constant across stage changes; no horizontal page overflow or JS page errors. Desktop mouse rotation and previous/next controls passed. Direct file/Live Server navigation, external fonts, drag/direct step selection and other browser engines were not retested in this CSS-only release.

## v1.7.0 — Flat design and stability pass

This release is based on v1.6.3. No existing source files or directory names were removed. Open the extracted project folder in VS Code and run `index.html` with Live Server (recommended). The existing direct-file preview bundles are also regenerated from the ES module sources.

### Changes

- Solid cool-gray page background, white surfaces, charcoal text and restrained lavender, blue, mint and peach accents. Removed CSS background gradients, decorative hero grid and SVG chart gradients. The striped chart and staircase retain their distinct shape and solid-color depth shading.
- Standardized panel and control radii, borders, typography spacing and focus styling. Adjusted the hero heading to leave the staircase more visual space. Kept the independently reserved navigation gutter and continuous landing-page container.
- Sidebar remains fixed during scrolling; hidden rail starts inert; active landing section is highlighted. Reduced-motion settings apply to animations and scroll behavior.
- Stage geometry, mouse orbit, drag and selection code remain in place. Staircase renderer avoids unnecessary canvas resets and recalculates face palettes once per stage instead of per step. Removed per-face blur for less drawing overhead.
- Dashboard chart expansion reserves its original grid space; tooltip coordinates now use the SVG transformation matrix. Chart background and progress bars use solid colors.
- Assessment results now carry the selected role into the roadmap and navigate to the stable section anchor. Dialogs lock background scrolling, with a stable scrollbar gutter. Scroll-driven roadmap auto-switching is disabled when its panel is not sticky at narrow widths.
- All direct-file preview bundles were rebuilt from the ES modules to keep them in sync. No API endpoints or authentication services added.

### Verification and limitations

- All JavaScript files passed `node --check`; local HTML asset and link targets exist.
- Isolated Chromium with embedded project CSS, images and generated preview scripts: landing stage switching (zero page-height change), mouse rotation, navbar collapse/restoration, one complete frontend assessment with roadmap role handoff, dashboard chart expansion/restoration (938px page height before and during expansion at 1366×768), period filter, course search, task toggle, and sample submissions in all four authentication forms. No page errors in that run.
- Landing, dashboard and register checked for horizontal overflow at 1920×1080, 1024×600, 768×900 and 390×844; also reviewed desktop previews at 1366×768.
- Additional isolated browser checks verified mouse dragging without accidental stage switching, and all four stage selections via synthetic pointer events at visible projected step coordinates. Direct file and HTTP navigation are blocked in the test environment. Cross-page navigation, external font rendering, physical touch devices, and other browser engines were not independently verified this release. No claim is made that every possible bug has been resolved. Authentication and assessment remain frontend demonstrations.


## v1.6.2 — Shared content width and sidebar clearance

The landing page and dashboard now use the same content edges and maximum container width (1800px). The desktop gutter is reserved in both navigation states: at least 84px on large desktops and 70px on smaller desktop/tablet widths, leaving at least 20px between the visible sidebar and content. Full-width section backgrounds are retained, while inner content, the footer and product preview align with the dashboard. At 651–900px the product preview stacks above its chapters to avoid squeezing the text. Mobile uses the existing bottom rail and a common 16px gutter. The navigation transition, staircase source, page content and directory structure are unchanged.

**Verification:** Isolated Chromium with embedded project CSS and local preview scripts at 1366×768, 1024×600, 768×900, 1920×1080 and 390×844 confirmed matching landing and dashboard content edges, unchanged landing page dimensions when switching navigation states and all four staircase stages, sidebar restoration at the top, and no landing horizontal overflow or JavaScript errors. Desktop sidebar clearance was at least 20px. Direct file navigation was blocked; external fonts, Live Server, full mouse rotation and other browser engines were not retested.

## v1.6.1 — Content cleanup

This complete release retains every v1.6 page, original directory structure, pastel design, interactive staircase, scroll-responsive navigation, authentication forms, dashboard, and sample assessment. Repetitive promotional copy, decorative section labels, redundant form instructions and dashboard panel subtitles have been removed or shortened. The footer retains copyright and working links. Sample-data disclosures, validation messages, assessment limitations, accessibility labels and functional controls remain. Matching text in ES modules and local-file preview bundles has been updated together. No API or real authentication has been added.

**Run:** extract the ZIP, open `job-readiness-platform` in VS Code and start Live Server from `index.html` (or `python -m http.server 8000`). The existing local-file fallbacks remain available.

**Verification for v1.6.1:** all six pages loaded in isolated Chromium with embedded local styles/assets and classic preview scripts at 1366 × 768. Four staircase stage changes preserved document height; landing navigation collapsed/restored on scroll; a complete sample assessment, dashboard chart period, skill filter, task completion, and all four sample authentication form submissions passed without JavaScript errors or horizontal overflow. Direct file navigation was blocked by the browser policy; Live Server, external fonts and full rotation/drag regression were not tested in this release.


An interactive landing page and authentication interface for the AI-powered job readiness platform. v1.4.0 adds four authentication screens while preserving the existing landing page and staircase. Authentication is an explicitly labeled frontend demonstration, not a real account or session system.

## Run locally

1. Extract the ZIP and open `job-readiness-platform/` in VS Code.
2. Open `index.html` using the Live Server extension, or run `python -m http.server 8000` from the project root and visit `http://localhost:8000`.
3. No npm, framework, API key or backend is needed. Internet access is only used for the Google Fonts stylesheet; Arial fallbacks are provided.

The source uses ES6 `import` / `export`, exactly as specified in the original project brief. The recommended method remains Live Server with the ES6 module entry point. When opened via `file://`, `index.html` instead loads the generated classic script `src/js/utils/localPreview.js`. It contains the same module logic, without imports/exports. A separate self-contained HTML review file is supplied outside the ZIP; it uses the same Google Fonts stylesheet with system fallback fonts. Actual file/HTTP navigation could not be tested in the restricted browser environment.

## v1.6.0 — Shared scroll-responsive navigation and dashboard refinement

**Desktop-first design.** All six implemented pages (`index.html`, `login.html`, `register.html`, `forgot-password.html`, `reset-password.html`, `dashboard.html`) now share the same brand, header, core destinations, Take Assessment button, icon rail, typography tokens and interaction controller. The dashboard retains its course column, striped chart, homework and skill-score panels from the reference. Dashboard-only search, notifications, profile and settings remain available in context.

### Scroll behavior

- At the top of a page, the full horizontal navbar is shown and the compact rail is hidden.
- Leaving the top by more than 12 CSS pixels fades the header and slides in the left icon rail. On return, the rail stays visible until the scroll position is at or below 4 pixels. The tiny hysteresis prevents flicker around zero. The behavior is position-based, independent of wheel direction (scrolling content upward or returning to the top).
- The header keeps its original space in document flow; the rail is fixed in the page gutter. Neither state changes document height or shifts the content. Short authentication pages need no artificial scrolling. Narrow screens use a compact horizontal bottom rail; desktop is the primary design target.
- The inactive navigation is inert and hidden from assistive technology. Focus moves to the equivalent destination when switching navigation states, where possible. Reduced-motion preferences suppress CSS transitions. Native links work without JavaScript, but the collapsing behavior requires it.
- Dashboard, The journey, Experience, Progress, Courses and FAQ are the common destinations. The dashboard's Progress and Courses controls use the existing preview dialogs; the corresponding links on other pages open the dashboard with an allowlisted `view` query. Take Assessment uses the existing sample assessment flow. Auth and public pages retain the login link; the dashboard has demo profile actions instead. No unimplemented routes or API endpoints were created.

### Visual consistency

Both landing and dashboard load Space Grotesk for headings and Manrope for body/UI text, using `--font-display` and `--font-body` in `src/css/variables.css`. Charcoal CTAs, lavender selected states, pastel course surfaces, white panels and shared border colours come from the existing design system. Dashboard panel padding, card radii, gaps, icon sizing, headings, inputs and chart spacing have been revised. The dashboard intentionally allows natural vertical scroll on a typical laptop rather than compressing all content into one viewport. The original reference-inspired panel order remains. The landing staircase geometry, animation, hover/drag logic, stage data, assessment questions and authentication forms have not been redesigned.

### Implementation and maintenance

- `src/css/components/navbar.css` and `sidebar.css`: shared navigation styling. The old dashboard-only rail is replaced.
- `src/js/components/navbar.js`: single ES6 controller used by every page; idempotent initialization. The landing module already imports it. For file-protocol previews regenerate `src/js/utils/navigationPreview.js` (strip the export and wrap in an IIFE) and update the navbar function in the existing `localPreview.js` bundle.
- All six HTML pages contain the same semantic navigation structure with page-relative native links. For new pages copy this markup, adapt relative links and include the shared CSS and controller. The native markup is retained to support no-JavaScript navigation; there is no separate runtime HTML fetch or backend dependency.
- `src/css/pages/dashboard.css`: shared typography, colours and spacing; `src/js/pages/dashboard.js` and its generated `dashboardPreview.js` accept the allowlisted view query. The existing original folder hierarchy is preserved. Only one helper file is added inside the existing `utils/` directory.

### Verification for v1.6.0

Isolated Chromium at 1366 × 768: dashboard document height 986px, landing document height 4600px, no horizontal overflow. All six pages passed scroll-away, scroll-back (before reaching zero), restore-at-top and stable document-height assertions; auth scroll was exercised using a 440px-high viewport. The dashboard rail Course, Assessment and Search controls, course filtering, chart period and expansion, task completion/undo and skill filter passed. Landing rail Assessment opens the sample dialog; next-stage selection and unchanged document height passed. Login sample completion still links to `dashboard.html`. Dashboard horizontal overflow checks passed at 1440, 1024, 768, 390 and 320px widths. All shared native link targets and fragments were checked against the packaged source. No JavaScript errors were detected during these checks.

**Limits:** Chromium preview used injected HTML, embedded CSS, local assets and classic fallback scripts with system fallback fonts. A direct HTTP navigation attempt returned `ERR_BLOCKED_BY_ADMINISTRATOR`; Live Server, cross-page navigation, external web font rendering, actual backend authentication, physical touch and other browser engines remain unverified. Full mouse drag/direct step hit detection was not repeated; staircase source remains byte-for-byte unchanged. The standalone dashboard preview is for UI review only; use the full project for cross-page links. Sample data is illustrative, not a validated readiness score. The shared navigation destinations and spacing refinements are design decisions made for this release.

## Module 4 — Desktop dashboard (v1.5.0 baseline; superseded visually by v1.6.0)

The new dashboard deliberately follows the user-provided dashboard screenshot: full-width soft pastel gradient, centered floating pill navigation, narrow left icon rail, tall course-selection panel, wide striped performance chart and two compact lower panels. No laptop frame or perspective distortion is reproduced; this is the flat browser UI. Labels and mock data are adapted to TRAJEX: Assessment replaces Speaking, Assessment replaces Lexicon in the chart, and Skill Score replaces Friends Score. The profile illustration and initials are original placeholders rather than reference portraits. Urbanist is requested from Google Fonts; existing/system fonts are fallbacks. Exact font, unshown content and original design tokens cannot be recovered from a perspective screenshot.

### Open the dashboard

- Use Live Server at the project root and visit `src/pages/dashboard.html`, or choose **Preview dashboard** in the landing page footer.
- Log in using the existing sample details button. The completed frontend demo offers **Open demo dashboard**. Login with the assessment return intent still points to the existing assessment. This is navigation only, not an authenticated session or an access control mechanism.
- A file:// fallback loads `src/js/utils/dashboardPreview.js`, generated from the data and ES6 module. Keep the files together if using this mode.

### Dashboard source files

| File | Responsibility |
|---|---|
| `src/pages/dashboard.html` | Reference-inspired dashboard markup and inline SVG icon definitions |
| `src/css/pages/dashboard.css` | Desktop-first gradient, panel grid, chart, form controls and responsive styles |
| `src/css/components/sidebar.css` | Floating icon navigation, scoped to the dashboard |
| `src/js/pages/dashboard.js` | UI events, data rendering, SVG performance chart and dialogs |
| `src/js/data/mockData.js` | Illustrative courses, tasks, skills and performance history (appended to existing data) |
| `src/js/utils/dashboardPreview.js` | Generated classic-script file preview |
| `public/images/dashboard-avatar.svg` | Local illustrative avatar |

Existing project structure remains intact. Only the footer dashboard link and the normal demo login completion destination change in the previous modules. The staircase geometry, landing styles, authentication forms and assessment-return path are unchanged.

### Interactions and data

Course search and course-topic dialogs, weekly/monthly chart switching, legend series toggles, pointer inspection, expanded chart dialog, daily/weekly homework filter, reversible task completion, skill filtering and preview dialogs for assessments, notifications and profile are implemented. The assessment shortcut opens the existing sample assessment. Future full pages are not implemented as part of this module. All scores, dates, progress and tasks are local mock data; task changes are in memory only and reset on reload. No API endpoints, accounts, backend calls or persistent credentials are introduced.

### Verification

Isolated Chromium preview with inlined source styles/scripts and fallback fonts: desktop layout fits 1366 × 768 (document width 1366, height 768). No horizontal overflow at 1440 × 900, 1920 × 1080, 1024 × 768 and 390 × 844. Course search and detail, weekly/monthly controls, legend toggle, expanded chart and restoration, task completion/undo, task filter, skill filter, assessment link, profile/notification/course/settings dialogs and normal login completion target passed assertions. No JS runtime errors in those checks. Local-file navigation was blocked by browser policy; HTTP/Live Server, actual cross-page navigation, external font rendering, other browsers and visual pixel equivalence remain unverified. The standalone review file only previews the dashboard; use the integrated ZIP for page-to-page links.

## Module 2 — Authentication (v1.4.1)

Open **Log in** in the landing navbar or footer. The footer also links to registration. The sample assessment remains available to guests. Its role-selection dialog offers a login link with an allowlisted `next=assessment` return intent; completing the demo or choosing to continue without an account returns to the sample assessment. No login gate or authentication state is simulated.

| Screen | Source | Purpose |
|---|---|---|
| Login | `src/pages/login.html` | Email, password, visibility toggle, validation and demo completion |
| Registration | `src/pages/register.html` | Name, email, password, confirmation and demo completion |
| Forgot password | `src/pages/forgot-password.html` | Email validation and reset-request preview |
| Reset password | `src/pages/reset-password.html` | New password and confirmation validation |

Use **Use sample details** on any form to fill fictional values. No actual account, reset email, password change, identity verification or authenticated session occurs. Inputs are cleared after successful demo completion. No credentials are written to localStorage/sessionStorage, transmitted by the demo, or included in query strings. Forms have no named credential controls and submit buttons are initially disabled until the controller is initialized. The 420ms loading state is illustrative, not a network request. The real backend must validate credentials, issue sessions, verify reset tokens, apply rate limits and enforce authorization; do not use client validation as a security boundary. No API endpoints or request/response contract have been invented. Replace demo completion with the backend team's documented API integration when available, through the planned `src/js/services/api.js` and `endpoints.js` files.

### Source changes

- `index.html`, `src/css/components/navbar.css`, `src/css/components/modals.css`: login/register entry links, responsive navigation, guest assessment login link.
- `src/js/pages/assessment.js`: allowlisted return-to-sample-assessment intent only.
- `src/css/components/forms.css`, `src/css/pages/auth.css`: reusable form controls and responsive auth-specific layout; shared `variables.css` and fonts are reused unchanged. The auth artwork was removed in v1.4.1.
- `src/js/utils/validation.js`, `src/js/pages/register.js`, `src/js/pages/login.js`: input validation, confirmation validation, shared auth controller and demo feedback.
- `src/pages/login.html`, `register.html`, `forgot-password.html`, `reset-password.html`: distinct pages, retaining the original directory hierarchy. The last two filenames extend the original file list to cover the explicitly required reset interfaces.
- `src/js/utils/authPreview.js`: generated classic-script fallback for direct file reviews. Regenerate by concatenating validation.js, register.js and login.js in that order with top-level import/export syntax removed, wrapping in an IIFE. Existing landing `localPreview.js` was regenerated after its assessment module change.

### Verification for v1.4.0

Isolated Chromium preview with embedded CSS, SVG assets and generated classic scripts, fallback fonts and reduced motion: all four forms tested for their completion paths, login invalid email/empty form, registration mismatch, visibility toggle, clearing password after completion, and reset flow messages; no page runtime errors. Landing and login checked for horizontal overflow at 390×844, 320×700 and 768×900. Login and registration visual previews captured at 1366px. Assessment dialog entry and allowlisted return intent tested using injected query strings, not actual page navigation. Link paths checked; direct localhost navigation was attempted and blocked by the browser environment. Actual cross-page navigation, ES module loading over HTTP, file-protocol loader, external fonts, physical touch and other browser engines remain unverified. Existing staircase rendering/rotation source was not changed; full staircase interaction regression was not repeated in this release.

### Verification for v1.4.1

Desktop previews at 1366×768 were visually reviewed. All four demo form completion paths, empty form and password mismatch errors, password visibility, clearing passwords, assessment return intent, landing entry links, and horizontal overflow checks at 390, 320 and 768 px passed in isolated Chromium using embedded CSS and the existing classic-script preview. No runtime errors. HTTP/file navigation, external fonts and real backend authentication were not tested. Landing source and controllers are byte-for-byte unchanged from v1.4.0.

## What changed

- v1.3.0: Dashboard-inspired light theme: pastel lavender, powder blue, mint and peach; charcoal typography and assessment buttons. The four staircase sections now use distinct pastel highlights. The geometry, stage transition logic, original folder structure and functionality are retained.

- v1.2.2: Professional ink navy, royal indigo action buttons, cool steel staircase and porcelain-blue product section. No layout, geometry, content or interaction changes.

- v1.2.1: Mineral charcoal, celadon and porcelain palette; the hero and staircase now share one background with transparent scene borders and a soft grid mask. No geometry, timing, content, or interaction logic changed.

- Larger architectural staircase alongside the headline and primary assessment CTA; visible without scrolling at the tested sizes.
- Seamless pastel hero background, porcelain steps and four pastel stage highlights. Light product section, pastel assessment banner and charcoal calls to action. Space Grotesk and Manrope remain the design fonts; meaningful text is high contrast.
- Original 44-step geometry retained. An orthographic camera calculates a conservative envelope over all orbit angles and stage elevations; a single viewport-dependent scale fits it within reserved margins. Direct hit detection, hover rotation, 360-degree drag and four clickable stage groups remain intact. The static SVG fallback matches the revised sculpture.
- Stage change animations use transforms and reserved layout space; all four descriptions are measured in a shared grid so content cannot shift the page vertically.
- Lower-page product lab uses a sticky viewport on desktop. As each chapter crosses the centre of the screen, the visual changes from assessment to skill gap, roadmap and reassessment. Role selector, manual stage buttons, bar animations and progress indicator are functional. On mobile and with reduced motion, the lab is manually controlled to avoid scroll hijacking.
- The assessment section includes an animated trajectory illustration. FAQ, footer and all assessment entry points remain functional.

## Files implemented or modified in this module

```
job-readiness-platform/
├── index.html
├── public/
│   ├── images/staircase-fallback.svg
│   ├── icons/
│   └── favicon.svg
├── src/
│   ├── assets/{images,illustrations,fonts}/
│   ├── css/
│   │   ├── variables.css
│   │   ├── style.css
│   │   ├── responsive.css
│   │   ├── components/{navbar,buttons,modals}.css
│   │   └── pages/landing.css
│   ├── js/
│   │   ├── components/{navbar,staircase}.js
│   │   ├── pages/{landing,landingPreview,assessment}.js
│   │   ├── data/{questions,mockData,landingStages}.js
│   │   ├── services/
│   │   ├── utils/localPreview.js
│   │   └── main.js
│   └── pages/
├── .gitignore
└── README.md
```

The original directory hierarchy and planned filenames are maintained. The only new source names beyond the initial plan are `landing.css`, `landing.js`, `landingPreview.js`, `staircase.js`, `landingStages.js` and the SVG asset, necessary for this landing-page module. The sample question data lives in the originally specified `questions.js`, preview data in `mockData.js`, and the assessment entry logic in `pages/assessment.js`. The generated local-preview helper is the only additional source filename in v1.2. The existing directory hierarchy is unchanged. No standalone HTML, framework-specific folders or unrelated module files are added to the ZIP. Empty directories are retained. Future module files will be created when those modules are developed rather than filled with nonfunctional placeholders.

## Original project structure (planned, copied from the initial brief)

```
job-readiness-platform/
│
├── index.html
│
├── public/
│   ├── images/
│   ├── icons/
│   └── favicon.svg
│
├── src/
│   │
│   ├── assets/
│   │   ├── images/
│   │   ├── illustrations/
│   │   └── fonts/
│   │
│   ├── css/
│   │   ├── variables.css
│   │   ├── style.css
│   │   ├── responsive.css
│   │   │
│   │   ├── components/
│   │   │   ├── navbar.css
│   │   │   ├── sidebar.css
│   │   │   ├── buttons.css
│   │   │   ├── cards.css
│   │   │   ├── forms.css
│   │   │   ├── modals.css
│   │   │   └── progressBar.css
│   │   │
│   │   └── pages/
│   │       ├── auth.css
│   │       ├── dashboard.css
│   │       ├── assessment.css
│   │       ├── roadmap.css
│   │       ├── resources.css
│   │       └── analytics.css
│   │
│   ├── js/
│   │   │
│   │   ├── components/
│   │   │   ├── navbar.js
│   │   │   ├── sidebar.js
│   │   │   ├── modal.js
│   │   │   ├── loader.js
│   │   │   ├── progressBar.js
│   │   │   └── notification.js
│   │   │
│   │   ├── pages/
│   │   │   ├── login.js
│   │   │   ├── register.js
│   │   │   ├── onboarding.js
│   │   │   ├── dashboard.js
│   │   │   ├── assessment.js
│   │   │   ├── assessmentResult.js
│   │   │   ├── skillGap.js
│   │   │   ├── roadmap.js
│   │   │   ├── resources.js
│   │   │   ├── aiAssistant.js
│   │   │   ├── analytics.js
│   │   │   ├── notifications.js
│   │   │   └── settings.js
│   │   │
│   │   ├── services/
│   │   │   ├── api.js
│   │   │   └── endpoints.js
│   │   │
│   │   ├── utils/
│   │   │   ├── helpers.js
│   │   │   ├── validation.js
│   │   │   └── constants.js
│   │   │
│   │   ├── data/
│   │   │   ├── questions.js
│   │   │   ├── skills.js
│   │   │   ├── resources.js
│   │   │   └── mockData.js
│   │   │
│   │   └── main.js
│   │
│   └── pages/
│       ├── login.html
│       ├── register.html
│       ├── onboarding.html
│       ├── dashboard.html
│       ├── assessment.html
│       ├── assessment-result.html
│       ├── skill-gap.html
│       ├── roadmap.html
│       ├── resources.html
│       ├── ai-assistant.html
│       ├── analytics.html
│       ├── notifications.html
│       └── settings.html
│
├── .gitignore
└── README.md
```

## Design system

| Token | Value | Purpose |
|---|---|---|
| background | #f7f9fc | Soft white |
| surface | #ffffff | Card white |
| text | #22242b | Charcoal primary text |
| body | #414650 | Readable secondary text |
| accent / CTA indicator | #50489a | Deep lavender for active text and controls |
| action | #24252b | Charcoal button with white text |
| action hover | #40414b | Hover state |
| border | #cbd0dc | Structural lines |
| lavender | #d8d4fa | Assessment inspiration |
| powder blue | #cfe8fa | Analysis inspiration |
| mint | #def2d4 | Roadmap inspiration |
| peach | #f7ded8 | Reassessment inspiration |

Space Grotesk for display typography; Manrope for body text. Pastels are used as surfaces and sculpture highlights, not as low-contrast body text. The shared hero has no vertical divider. The Canvas module, local-file bundle and static SVG fallback use the same revised ceramic colour direction.

## Interaction and content maintenance

- `landingStages.js`: four stage titles, body copy, outputs.
- `staircase.js`: 44-step geometry and projection, animation, mouse/touch interaction and fallback. Canvas 2D projection, not WebGL. Hover-driven rotation is disabled by OS reduced-motion preference; deliberate drag and selection remain supported.
- `landing.js`: tabs, arrow controls, stage selection, ARIA state, content-height reservation and stage animation.
- `mockData.js`: fictional preview skills, values and milestone topics for five roles. The 85% illustrative target and example improvements are not actual hiring thresholds or predictions.
- `landingPreview.js`: sticky scroll narrative and manual stage selection, animation, role selector.
- `questions.js`: three sample questions per role, answer keys and explanations.
- `assessment.js`: native dialog, role selection, question flow, scoring, feedback, close and retry controls. No data leaves the browser. The result is only a three-question sample, not a validated readiness result. Real assessment, authentication and personalized roadmap generation remain future modules.

## Local preview maintenance

`src/js/utils/localPreview.js` is a generated convenience copy, not the primary source. Whenever any source JS changes, regenerate it from the listed ES modules, stripping top-level imports and exports and wrapping the concatenated code in a DOM-ready function. The order is `data/landingStages.js`, `data/questions.js`, `data/mockData.js`, `components/navbar.js`, `components/staircase.js`, `pages/landing.js`, `pages/assessment.js`, `pages/landingPreview.js`, `main.js`. The standalone review embeds the same classic script, CSS and SVG fallback. On a server `index.html` loads `main.js` directly.

## Verification

v1.3.0 was checked in an isolated Chromium page at 1366×768 and 390×844: staircase canvas rendered, all four tabs selected successfully, page height stayed constant (4510px desktop, 4973px mobile), scene stayed inside the first viewport, no horizontal overflow or page errors, and Java assessment entry and first question worked. Desktop mouse movement changed the canvas image. Drag, direct step selection, scroll-driven lab transitions, and physical touch were not independently retested in this patch; their existing logic is retained. Direct file navigation was blocked and the tests used HTML injection and fallback fonts. The attempted wider four-resolution run timed out after the first successful resolution; no claim is made for the other sizes in this release.

The following v1.2.0 checks describe the baseline.

In isolated Chromium, the standalone preview passed at 1366×768, 1024×600, 390×844 and 320×700. The scene was contained in the initial viewport, rendered geometry was inside its canvas margins for each of the four stage selections, document height remained constant, and no horizontal overflow or runtime errors were detected. Desktop tests also exercised actual mouse hover rotation, drag rotation, visible-face selection for all four stages, and the assessment dialog. The projection envelope is computed across 360 sampled angles and the two extreme elevations; browser pixel checks sampled the four stage angles and a drag, not every possible orbit position.

**Limitations:** Top-level local-file and HTTP navigation were blocked by the environment, so the source entry loader could not be tested end-to-end. The standalone tests used fallback fonts. External fonts, other browsers and physical touchscreens are unverified. Automatic hover rotation respects OS reduced-motion preferences; deliberate drag and selection still work. The assessment and product lab retain illustrative frontend data; no backend integration exists. The staircase remains Canvas 2D projection, not WebGL.

## v1.6.3 — Landing-page content boundary

The landing page now uses a single rounded desktop content shell containing the main sections and footer. Its outer width equals the dashboard content grid width; the fixed sidebar sits in a separate, uninterrupted pastel gutter. Section backgrounds and borders stop at the shell edge. The shell stays the same size at the top and while scrolling. Desktop inner padding and headline sizing were adjusted to fit the shell. Mobile retains the full-width layout. Existing navigation, assessment, dashboard and staircase scripts are unchanged. `overflow: clip` avoids creating a new scrolling container for the sticky roadmap.

Verification: isolated Chromium with inline local styles/scripts and fallback fonts at 1366×768, 1024×768, 768×900 and 390×844. Navbar collapse/restore, stage advance, stable page height, stable shell width, no horizontal overflow and no runtime errors passed; desktop sidebar clearance was 20 CSS pixels. Sticky roadmap held at 24px from the top at 1366px. HTTP navigation was blocked by the environment; external fonts, live server, full drag/click staircase regression and other browsers were not retested.

## Version history

- v1.6.3 — separate landing content shell and uninterrupted outer navigation gutter.

- v1.6.2 — shared content width, stable sidebar clearance and responsive layout alignment.

- v1.6.0 — shared navbar that collapses into a fixed sidebar when scrolled away from top and returns at the top; consistent navigation across all six pages, landing-aligned dashboard design tokens and spacing. No backend changes.

- v1.4.1 — simplify all four authentication screens to a centered desktop-first form, with a plain background, compact header and footer, and no staircase illustration or split-screen design. Landing page, form controllers, fallback scripts and navigation unchanged.

- v1.4.0 — add the authentication module, landing navigation links and sample assessment return path. Preserve existing staircase source and visual theme. See Module 2 verification for test scope.

- v1.3.2 — replace the staircase navigation arrow characters with mirrored, geometrically centered inline SVG icons. No changes to button dimensions, stage logic, palette or folder structure. Isolated Chromium preview checks at 1366×768, 390×844 and 320×700 confirmed zero horizontal/vertical icon center offset, working previous/next controls, unchanged document height and no runtime errors. Other visual details and browser engines were not audited.

- v1.3.1 — hide only the two decorative hero annotations (stage number/caption and sculpture label). CSS-only visual change; existing markup remains for the stage script.

- v1.3.0 — dashboard-inspired light theme, distinct pastel staircase highlights and charcoal CTAs; original layout and folder structure retained. See Verification for current checks and limitations.

- v1.2.2 — colour-only professional navy/indigo refresh; unchanged folder structure and behaviour. Isolated Chromium regression checks passed at 1366×768, 1024×600, 390×844 and 320×700: all four stages, unchanged document height, canvas bounds, no horizontal overflow and assessment entry. Desktop hover rotation, drag and direct selection of all four stages passed. Live-server and local-file navigation, external fonts and physical touch devices were not retested.

- v1.2.1 — palette correction, seamless hero background, unchanged structure and interaction logic. Isolated Chromium regression checks passed at 1366×768, 1024×600, 390×844 and 320×700: four stage selections, constant document height, canvas bounds, horizontal overflow and assessment dialog. Desktop mouse hover, drag and all four direct step selections also passed. Direct local-file and HTTP navigation and external font rendering were not retested.

- v1.2.0 — fixed camera envelope, warm architectural palette, bright product section and file-protocol preview helper.

- v1.1.0 — architectural hero, new palette, scroll-linked lab, animated trajectory CTA, original ES6 project architecture restored.
- v1.0.4 — lower landing sections, FAQ/footer, sample assessment.
- v1.0.3 — first-viewport sculpture and stable stage dimensions.
- v1.0.2 — direct mouse rotation, drag, hover and clickable stages.
- v1.0.1 — static fallback and browser-compatible review build.
- v1.0.0 — initial Ascent design.
