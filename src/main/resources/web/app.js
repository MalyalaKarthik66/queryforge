/**
 * QueryForge — Pure Black + Emerald Terminal Frontend (Vanilla JS)
 *
 * Key UX guarantees:
 * - Instant 0ms chapter sidebar toggle (CSS-only, zero black flash, zero API refetch)
 * - Switching sections/problems inside the same chapter preserves sidebar DOM & scroll position
 * - Opening any chapter always opens the sidebar by default
 * - Synchronized live SQL syntax highlighting using the Pure Black + Emerald token palette
 * - Full PostgreSQL SQL Compiler / Playground tab (#code)
 * - Focused Home page: crisp Progress Card, live Timetable Countdown Reminder,
 *   auto-rotating 60s Motivational Quotes & SQL Facts, and compact >50%-shorter Syllabus
 */

const ICONS = {
    book: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>`,
    trophy: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9H4.5a2.5 2.5 0 0 1 0-5H6"/><path d="M18 9h1.5a2.5 2.5 0 0 0 0-5H18"/><path d="M4 22h16"/><path d="M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22"/><path d="M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22"/><path d="M18 2H6v7a6 6 0 0 0 12 0V2Z"/></svg>`,
    doc: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>`,
    bulb: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18h6"/><path d="M10 22h4"/><path d="M12 2a7 7 0 0 0-4 12.7V17h8v-2.3A7 7 0 0 0 12 2z"/></svg>`,
    code: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg>`,
    history: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>`,
    play: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polygon points="5 3 19 12 5 21 5 3"/></svg>`,
    reset: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/></svg>`,
    calendar: `<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`
};

const HOME_QUOTES = [
    { tag: "Mindset", text: "Consistency at 1 AM beats talent that only shows up when it feels convenient. One more problem, one step closer.", author: "Late-Night Hustle" },
    { tag: "Discipline", text: "You don't rise to the level of your target offer — you fall to the level of your daily practice.", author: "Placement Mindset" },
    { tag: "Craft", text: "Don't practice until you get it right once. Practice until you can't get it wrong under interview pressure.", author: "Engineering Excellence" },
    { tag: "Focus", text: "The best engineers don't memorize 100 solutions; they master core patterns well enough to solve any unseen problem calmly.", author: "Problem Solving" },
    { tag: "Persistence", text: "Hard problems only feel heavy before you break them into smaller steps. Solve one clean piece at a time.", author: "Deep Work" },
    { tag: "Growth", text: "Every bug you debug today is a trap you will walk straight past in your technical round.", author: "Interview Readiness" },
    { tag: "Execution", text: "Small daily checkpoints compound faster than last-minute marathons. Finish today's target before closing the tab.", author: "30-Day Sprint" },
    { tag: "Grit", text: "Confidence in a 45-minute OA is not born in the interview room — it is earned in quiet, focused practice sessions.", author: "High-Bar Prep" },
    { tag: "Clarity", text: "When a query feels complex, slow down, name the grain of the output, and build step by step.", author: "Structured Thinking" },
    { tag: "Ambition", text: "Dream roles aren't handed to people who watched tutorials — they go to people who wrote the code themselves.", author: "Build & Ship" }
];

const COMPACT_SYLLABUS = [
    { part: "PART 01", title: "SQL Foundations, Filtering & NULL Logic", topics: "Command families (DDL/DML/DQL/TCL), logical evaluation order, CASE WHEN, dates/intervals (DATE_TRUNC, EXTRACT), integer division & three-valued NULL traps." },
    { part: "PART 02", title: "Joins, Aggregation, Set Ops & CTEs", topics: "INNER/LEFT/FULL/Self/Anti joins, LEFT JOIN filter trap, GROUP BY/HAVING, relational division, UNION/INTERSECT/EXCEPT, correlated subqueries & recursive CTEs." },
    { part: "PART 03", title: "Window Functions & Analytical SQL", topics: "OVER/PARTITION BY & frame clauses, ROW_NUMBER/RANK/DENSE_RANK, Top-N per group, deduplication, LAG/LEAD, LAST_VALUE trap, Gaps & Islands, retention & sessionization." },
    { part: "PART 04", title: "Transactions, Concurrency & Schema Design", topics: "Atomic upserts (ON CONFLICT DO UPDATE), DML RETURNING, FOR UPDATE SKIP LOCKED, optimistic locking, booking overlaps, append-only ledgers & PostgreSQL vs MySQL." },
    { part: "PART 05", title: "Performance, Indexing & Optimization", topics: "SARGable predicates, composite/covering/partial indexes, EXPLAIN plans, Hash/Merge/Nested-Loop joins, keyset vs OFFSET pagination, partitioning & materialized views." },
    { part: "PART 06", title: "SQL in Java, JDBC, JPA & Hibernate", topics: "PreparedStatement & SQL injection, N+1 fixes (JOIN FETCH, @BatchSize, DTO projections), two-query pagination, OSIV, @Transactional boundaries, @Version & HikariCP." },
    { part: "PART 07", title: "Company-Tagged Placement & OA Bank (35 Qs)", topics: "Curated 40–50 LPA SWE/SDE questions from Amazon, Google, Meta, Microsoft, JPMorgan, Goldman Sachs, Stripe, Uber, Juspay, Flipkart, PhonePe, Razorpay, Oracle & more." },
    { part: "CONTESTS", title: "14 Timed Contests (30–40 Min Mocks)", topics: "6 Chapter Mastery Contests, 2 Combined Grand Tests (Ch 1–3 & Ch 4–6), plus 6 FAANG, FinTech & India High-Tech OA mocks with clickable chapter topic links." }
];

const state = {
    summary: null,
    chapters: [],
    mountedChapterId: null,     // Tracks currently mounted chapter DOM so sidebar NEVER flashes or resets scroll
    currentChapter: null,
    currentProblem: null,
    currentSectionId: null,
    currentProblemTab: "description",
    sidebarCollapsed: false,
    collapsedGroups: {},
    lastExecResult: null,
    activeTestIndex: 0,
    courseTab: "chapters",
    activeContest: null,
    contestTimerHandle: null,
    contestRemainingSec: 0,
    quoteTimerHandle: null,
    quoteIndex: Math.floor(Math.random() * HOME_QUOTES.length),
    problemsCache: null,
    playgroundPresets: null,
    playgroundSql: null
};

// ==================== API HELPER ====================
async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
        throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
}

function escapeHtml(str) {
    return window.QueryForgeMarkdown.escapeHtml(str == null ? "" : String(str));
}

function showToast(message, type = "success") {
    const box = document.getElementById("toastContainer");
    const el = document.createElement("div");
    el.className = `toast ${type}`;
    el.textContent = message;
    box.appendChild(el);
    setTimeout(() => el.remove(), 3000);
}

// ==================== LIVE SQL SYNTAX HIGHLIGHTER ====================
const SQL_KEYWORDS = new Set([
    "SELECT", "FROM", "WHERE", "JOIN", "INNER", "LEFT", "RIGHT", "FULL", "OUTER", "CROSS", "ON",
    "GROUP", "BY", "HAVING", "ORDER", "ASC", "DESC", "LIMIT", "OFFSET", "DISTINCT", "ALL",
    "AS", "AND", "OR", "NOT", "IN", "IS", "NULL", "TRUE", "FALSE", "BETWEEN", "LIKE", "ILIKE",
    "CASE", "WHEN", "THEN", "ELSE", "END", "WITH", "RECURSIVE", "UNION", "INTERSECT", "EXCEPT",
    "OVER", "PARTITION", "ROWS", "RANGE", "UNBOUNDED", "PRECEDING", "FOLLOWING", "CURRENT", "ROW",
    "FILTER", "EXISTS", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CONFLICT", "DO",
    "NOTHING", "RETURNING", "FOR", "SKIP", "LOCKED", "NULLS", "FIRST", "LAST", "CREATE", "TABLE",
    "INDEX", "PRIMARY", "KEY", "REFERENCES", "CHECK", "DEFAULT", "UNIQUE", "EXPLAIN", "ANALYZE",
    "INTERVAL", "DATE", "TIMESTAMP", "INT", "INTEGER", "NUMERIC", "VARCHAR", "TEXT", "BOOLEAN",
    "SERIAL", "CAST", "WITHIN", "EXCLUDED"
]);

const SQL_FUNCTIONS = new Set([
    "COUNT", "SUM", "AVG", "MIN", "MAX", "ROUND", "FLOOR", "CEIL", "ABS", "COALESCE", "NULLIF",
    "ROW_NUMBER", "RANK", "DENSE_RANK", "NTILE", "PERCENT_RANK", "LAG", "LEAD", "FIRST_VALUE",
    "LAST_VALUE", "EXTRACT", "DATE_TRUNC", "DATE_PART", "MAKE_DATE", "TO_CHAR", "LOWER", "UPPER",
    "LENGTH", "TRIM", "SUBSTRING", "CONCAT", "LEAST", "GREATEST", "BOOL_OR", "BOOL_AND",
    "PERCENTILE_CONT", "GENERATE_SERIES", "VERSION", "CURRENT_DATE", "NOW"
]);

function highlightSql(code) {
    if (!code) return "\n";
    // Tokenize comments, strings, numbers, identifiers/keywords cleanly in a single regex pass
    const regex = /(--[^\n]*|\/\*[\s\S]*?\*\/|'(?:''|[^'])*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_][A-Za-z0-9_]*\b)/g;
    let out = "";
    let lastIdx = 0;
    let m;

    while ((m = regex.exec(code)) !== null) {
        if (m.index > lastIdx) {
            out += escapeHtml(code.slice(lastIdx, m.index));
        }
        const tok = m[0];
        if (tok.startsWith("--") || tok.startsWith("/*")) {
            out += `<span class="tok-cmt">${escapeHtml(tok)}</span>`;
        } else if (tok.startsWith("'")) {
            out += `<span class="tok-str">${escapeHtml(tok)}</span>`;
        } else if (/^\d/.test(tok)) {
            out += `<span class="tok-num">${escapeHtml(tok)}</span>`;
        } else {
            const up = tok.toUpperCase();
            if (SQL_FUNCTIONS.has(up)) {
                out += `<span class="tok-fn">${escapeHtml(tok)}</span>`;
            } else if (SQL_KEYWORDS.has(up)) {
                out += `<span class="tok-kw">${escapeHtml(tok)}</span>`;
            } else {
                out += escapeHtml(tok);
            }
        }
        lastIdx = regex.lastIndex;
    }
    if (lastIdx < code.length) {
        out += escapeHtml(code.slice(lastIdx));
    }
    // Trailing newline keeps highlight <pre> height synced with textarea when ending on empty line
    return out + "\n";
}

// ==================== TOP PROGRESS BAR ====================
async function refreshTopProgress() {
    try {
        const s = await api("/api/progress/summary");
        state.summary = s;
        const el = document.getElementById("topProgressText");
        if (el) el.textContent = `${s.completedItems} / ${s.totalItems} (${s.percent}%)`;
    } catch (e) {
        console.error("Failed to load summary:", e);
    }
}

// ==================== ROUTER ====================
function navigate(hashPath) {
    window.location.hash = "#" + hashPath.replace(/^#/, "");
}

function setActiveNav(routeName) {
    document.querySelectorAll("#mainNav .nav-link, #mobileNavDrawer .mobile-nav-link").forEach(a => {
        a.classList.toggle("active", a.dataset.route === routeName);
    });
}

function toggleMobileNav() {
    document.getElementById("mobileNavDrawer")?.classList.toggle("hidden");
}

function closeMobileNav() {
    document.getElementById("mobileNavDrawer")?.classList.add("hidden");
}

function isMobileViewport() {
    return window.innerWidth <= 960;
}

function stopBackgroundTimers() {
    if (state.contestTimerHandle) {
        clearInterval(state.contestTimerHandle);
        state.contestTimerHandle = null;
    }
    if (state.quoteTimerHandle) {
        clearInterval(state.quoteTimerHandle);
        state.quoteTimerHandle = null;
    }
}

async function handleRoute() {
    stopBackgroundTimers();
    closeMobileNav();
    const raw = (window.location.hash || "#home").replace(/^#/, "");
    const parts = raw.split("/").filter(Boolean);
    const root = parts[0] || "home";

    // Reset mountedChapterId whenever leaving chapter workspace so re-entry opens sidebar cleanly
    if (root !== "chapter") {
        state.mountedChapterId = null;
    }

    try {
        if (root === "home") {
            setActiveNav("home");
            await renderHome();
        } else if (root === "course") {
            setActiveNav("course");
            state.courseTab = parts[1] === "contests" ? "contests" : "chapters";
            await renderCoursePage();
        } else if (root === "chapter" && parts[1]) {
            setActiveNav("course");
            const chapterId = parts[1];
            const itemType = parts[2] || null;
            const itemId = parts[3] || null;
            await renderChapterWorkspace(chapterId, itemType, itemId);
        } else if (root === "problems") {
            setActiveNav("problems");
            await renderProblemsDirectory();
        } else if (root === "contests") {
            setActiveNav("contests");
            state.courseTab = "contests";
            await renderCoursePage();
        } else if (root === "contest" && parts[1]) {
            setActiveNav("contests");
            const contestId = parts[1];
            const problemId = (parts[2] === "problem" && parts[3]) ? parts[3] : null;
            await renderContestArena(contestId, problemId);
        } else if (root === "code") {
            setActiveNav("code");
            await renderSqlPlayground();
        } else if (root === "submissions") {
            setActiveNav("submissions");
            await renderSubmissionsPage();
        } else {
            setActiveNav("home");
            await renderHome();
        }
    } catch (err) {
        document.getElementById("appRoot").innerHTML = `
            <div class="container">
                <div class="error-box">Error loading view: ${escapeHtml(err.message)}</div>
                <button class="btn btn-primary" onclick="navigate('home')">Back to Home</button>
            </div>`;
    }
}

// ==================== 1. HOMEPAGE (PANEL 01 + REMINDER + QUOTES + COMPACT SYLLABUS) ====================
async function renderHome() {
    const root = document.getElementById("appRoot");
    const [summary, timetable] = await Promise.all([
        api("/api/progress/summary"),
        api("/api/timetable")
    ]);
    state.summary = summary;
    const elTop = document.getElementById("topProgressText");
    if (elTop) elTop.textContent = `${summary.completedItems} / ${summary.totalItems} (${summary.percent}%)`;

    const reminderHtml = buildDeadlineReminderHtml(timetable);
    const q = HOME_QUOTES[state.quoteIndex % HOME_QUOTES.length];

    root.innerHTML = `
        <div class="home-container">
            <section class="hero-grid">
                <div>
                    <div class="hero-eyebrow">GUIDED SQL PREPARATION FOR HIGH-PACKAGE SWE / SDE INTERVIEWS</div>
                    <h1 class="hero-title">
                        Master SQL.
                        <span class="accent">Crack the Interview.</span>
                    </h1>
                    <p class="hero-subtitle">
                        Practice real PostgreSQL queries across 6 core study chapters + 1 company-tagged placement chapter,
                        287 judged SQL problems, and 14 timed contests
                        &mdash; all persisted locally in PostgreSQL.
                    </p>
                    <div class="hero-actions">
                        <button class="btn btn-primary" onclick="navigate('course')">
                            Start Learning &mdash; Go to SQL Course &rarr;
                        </button>
                        <button class="btn btn-secondary" onclick="navigate('contests')">
                            View Contests (${summary.totalContests})
                        </button>
                    </div>
                </div>

                <!-- Clean, Crisp Progress Card -->
                <div class="progress-summary-card">
                    <div class="progress-summary-header">
                        <h3>Your Persisted Progress</h3>
                        <span class="pg-live-tag"><span class="dot-emerald"></span> PostgreSQL Live</span>
                    </div>
                    <div class="stats-grid">
                        <div class="stat-tile">
                            <div class="stat-value emerald">${summary.solvedProblems} / ${summary.totalProblems}</div>
                            <div class="stat-label">SQL Problems Solved</div>
                        </div>
                        <div class="stat-tile">
                            <div class="stat-value">${summary.readSections} / ${summary.totalSections}</div>
                            <div class="stat-label">Theory Sections Read</div>
                        </div>
                        <div class="stat-tile">
                            <div class="stat-value amber">${summary.completedContests} / ${summary.totalContests}</div>
                            <div class="stat-label">Timed Contests</div>
                        </div>
                        <div class="stat-tile">
                            <div class="stat-value">${summary.percent}%</div>
                            <div class="stat-label">Overall Track Completion</div>
                        </div>
                    </div>
                    <div class="progress-bar-track" style="margin-bottom:12px;">
                        <div class="progress-bar-fill" style="width:${summary.percent}%"></div>
                    </div>
                    <div class="progress-summary-foot">
                        Progress automatically persists across every restart inside PostgreSQL.
                    </div>
                </div>
            </section>

            <!-- Live Timetable Deadline Reminder Strip -->
            <section class="home-section-block">
                ${reminderHtml}
            </section>

            <!-- Full-Width Centered Rotating Motivational Quote (Updates every 60s) -->
            <section class="home-section-block">
                <div class="quote-banner" id="quoteBanner">
                    <span class="quote-tag" id="quoteTag">${escapeHtml(q.tag)}</span>
                    <p class="quote-text" id="quoteText">&ldquo;${escapeHtml(q.text)}&rdquo;</p>
                    <div class="quote-meta">
                        <span id="quoteAuthor">&mdash; ${escapeHtml(q.author)}</span>
                        <button class="quote-next-btn" onclick="rotateQuote(true)">Next &rarr;</button>
                    </div>
                </div>
            </section>

            <!-- Compact, Crisp SQL Syllabus -->
            <section class="home-section-block">
                <div class="compact-syllabus">
                    <div class="compact-syllabus-header">
                        <div>
                            <h2>SQL Master Preparation Syllabus</h2>
                            <p class="muted-text">PostgreSQL primary dialect &bull; Structured 30-day roadmap for SDE-1 / SDE-2 interviews</p>
                        </div>
                        <button class="btn btn-primary" onclick="navigate('course')">Open Chapters &rarr;</button>
                    </div>
                    <div class="compact-syllabus-grid">
                        ${COMPACT_SYLLABUS.map(item => `
                            <div class="syllabus-row-item">
                                <span class="syllabus-part-tag">${item.part}</span>
                                <div class="syllabus-row-title">${escapeHtml(item.title)}</div>
                                <div class="syllabus-row-topics">${escapeHtml(item.topics)}</div>
                            </div>
                        `).join("")}
                    </div>
                </div>
            </section>
        </div>
    `;

    // Rotate motivational quote / SQL fact every 60 seconds
    state.quoteTimerHandle = setInterval(() => rotateQuote(false), 60_000);
}

function buildDeadlineReminderHtml(timetable) {
    const items = timetable?.items || [];
    const nextPending = items.find(i => !i.completed);
    if (!nextPending) {
        return `
            <div class="deadline-reminder-bar on-track">
                <div class="reminder-left">
                    <span class="reminder-badge">ALL CLEAR</span>
                    <div class="reminder-text">
                        <strong>All 30-Day SQL Timetable milestones completed!</strong>
                        <span>Keep sharpening with timed contests or the SQL Compiler.</span>
                    </div>
                </div>
                <button class="btn btn-secondary btn-sm" onclick="openTimetableModal()">View Timetable</button>
            </div>
        `;
    }

    // Calculate hours left until end of targetDate (23:59:59 local time)
    const [y, m, d] = nextPending.targetDate.split("-").map(Number);
    const deadlineMs = new Date(y, m - 1, d, 23, 59, 59).getTime();
    const diffMs = deadlineMs - Date.now();
    const isOverdue = diffMs < 0;
    const absHours = Math.floor(Math.abs(diffMs) / 3_600_000);
    const absMins = Math.floor((Math.abs(diffMs) % 3_600_000) / 60_000);

    let timeLabel;
    if (isOverdue) {
        timeLabel = `${absHours}h overdue (target was ${nextPending.targetDate})`;
    } else if (absHours >= 48) {
        const days = Math.floor(absHours / 24);
        const remH = absHours % 24;
        timeLabel = `${days}d ${remH}h left (deadline ${nextPending.targetDate})`;
    } else {
        timeLabel = `${absHours}h ${absMins}m left today (deadline ${nextPending.targetDate})`;
    }

    const actionBtn = nextPending.linkedChapterId
        ? `<button class="btn btn-primary btn-sm" onclick="navigate('chapter/${nextPending.linkedChapterId}')">Continue &rarr;</button>`
        : (nextPending.linkedContestId
            ? `<button class="btn btn-primary btn-sm" onclick="navigate('contest/${nextPending.linkedContestId}')">Open Contest &rarr;</button>`
            : `<button class="btn btn-secondary btn-sm" onclick="openTimetableModal()">View Timetable</button>`);

    return `
        <div class="deadline-reminder-bar ${(!isOverdue && absHours > 24) ? 'on-track' : ''}">
            <div class="reminder-left">
                <span class="reminder-badge">${isOverdue ? 'DEADLINE DUE' : 'TIMETABLE REMINDER'}</span>
                <div class="reminder-text">
                    <strong>${escapeHtml(nextPending.title)}</strong>
                    &nbsp;&mdash;&nbsp;<span>${escapeHtml(timeLabel)} &bull; ${nextPending.completedCount}/${nextPending.totalCount} done</span>
                </div>
            </div>
            <div style="display:flex; gap:8px;">
                <button class="btn btn-secondary btn-sm" onclick="openTimetableModal()">Schedule</button>
                ${actionBtn}
            </div>
        </div>
    `;
}

function rotateQuote(manual) {
    state.quoteIndex = (state.quoteIndex + 1) % HOME_QUOTES.length;
    const q = HOME_QUOTES[state.quoteIndex];
    const tagEl = document.getElementById("quoteTag");
    const txtEl = document.getElementById("quoteText");
    const authEl = document.getElementById("quoteAuthor");
    if (tagEl && txtEl && authEl) {
        tagEl.textContent = q.tag;
        txtEl.innerHTML = `&ldquo;${escapeHtml(q.text)}&rdquo;`;
        authEl.innerHTML = `&mdash; ${escapeHtml(q.author)}`;
    }
    if (manual && state.quoteTimerHandle) {
        clearInterval(state.quoteTimerHandle);
        state.quoteTimerHandle = setInterval(() => rotateQuote(false), 60_000);
    }
}

// ==================== 2. COURSE TRACK PAGE (PANEL 02) ====================
async function renderCoursePage() {
    const root = document.getElementById("appRoot");
    const [summary, chapters, contests] = await Promise.all([
        api("/api/progress/summary"),
        api("/api/chapters"),
        api("/api/contests")
    ]);
    state.summary = summary;
    state.chapters = chapters;

    root.innerHTML = `
        <div class="container">
            <div class="course-banner">
                <div class="course-banner-top">
                    <div>
                        <h1>QueryForge &mdash; SQL Interview Track</h1>
                        <div class="banner-sub">${summary.completedItems} of ${summary.totalItems} Complete (${summary.percent}%)</div>
                    </div>
                    <button class="btn btn-secondary btn-sm" onclick="openTimetableModal()">
                        ${ICONS.calendar} 30-Day Timetable
                    </button>
                </div>
                <div class="progress-bar-track">
                    <div class="progress-bar-fill" style="width:${summary.percent}%"></div>
                </div>
            </div>

            <div class="course-tabs-bar">
                <button class="course-tab ${state.courseTab === 'chapters' ? 'active' : ''}"
                        onclick="switchCourseTab('chapters')">
                    ${ICONS.book} Chapters (${chapters.length})
                </button>
                <button class="course-tab ${state.courseTab === 'contests' ? 'active' : ''}"
                        onclick="switchCourseTab('contests')">
                    ${ICONS.trophy} Contests (${contests.length})
                </button>
            </div>

            <div id="courseTabContent">
                ${state.courseTab === "chapters"
                    ? renderChaptersListHtml(chapters)
                    : renderContestsListHtml(contests)}
            </div>
        </div>
    `;
}

function switchCourseTab(tab) {
    state.courseTab = tab;
    navigate(tab === "contests" ? "contests" : "course");
}

/* Clean Chapter List: Main Title + Progress ONLY (subtopics description removed!) */
function renderChaptersListHtml(chapters) {
    return `
        <div class="chapter-list">
            ${chapters.map(ch => {
                const isComplete = ch.totalItems > 0 && ch.completedItems >= ch.totalItems;
                return `
                    <div class="chapter-box ${isComplete ? 'completed' : ''}" onclick="navigate('chapter/${ch.id}')">
                        <div class="chapter-box-left">
                            <span class="chapter-num-circle">${isComplete ? "&#10003;" : ch.number}</span>
                            <div class="chapter-box-info">
                                <div class="chapter-box-title">${escapeHtml(ch.title)}</div>
                                <div class="chapter-progress-inline">
                                    <div class="chapter-mini-bar"><div style="width:${ch.percent}%"></div></div>
                                    <span class="chapter-meta-count">
                                        ${ch.completedItems} / ${ch.totalItems} Items (${ch.percent}%)
                                        &bull; Theory: ${ch.readSections}/${ch.sectionCount}
                                        &bull; Problems: ${ch.solvedProblems}/${ch.problemCount}
                                    </span>
                                </div>
                            </div>
                        </div>
                        <span class="badge-soft">${escapeHtml(ch.badge)}</span>
                    </div>
                `;
            }).join("")}
        </div>
    `;
}

function renderContestsListHtml(contests) {
    window._allContests = contests;
    return `
        <div class="filter-bar">
            <input type="text" class="input-control" id="contestSearchInput"
                   placeholder="Search contests by title or company (Amazon, Google, JPMorgan, Juspay...)"
                   oninput="filterContestsTable()">
            <select class="select-control" id="contestCatFilter" onchange="filterContestsTable()">
                <option value="">All Categories</option>
                <option value="CHAPTER_CONTEST">Chapter Mastery Contests</option>
                <option value="GRAND_TEST">Grand Tests (Combined)</option>
                <option value="PLACEMENT_OA">FAANG / FinTech / India OA Mocks</option>
            </select>
        </div>

        <div class="qf-table-card">
            <table class="qf-table">
                <thead>
                    <tr>
                        <th>No.</th>
                        <th>Contest Name</th>
                        <th>Focus Companies</th>
                        <th>Duration</th>
                        <th>Solved</th>
                        <th>Status</th>
                    </tr>
                </thead>
                <tbody id="contestsTableBody">
                    ${renderContestRows(contests)}
                </tbody>
            </table>
        </div>
    `;
}

function renderContestRows(list) {
    return list.map(c => `
        <tr style="cursor:pointer;" onclick="navigate('contest/${c.id}')">
            <td style="font-family:var(--font-mono); color:var(--text-primary);"><strong>${c.number}</strong></td>
            <td>
                <a href="#contest/${c.id}" onclick="event.stopPropagation(); navigate('contest/${c.id}'); return false;"
                   style="font-weight:600; color:var(--text-primary);">${escapeHtml(c.title)}</a>
                <div class="muted-text" style="font-size:12px; margin-top:2px;">${escapeHtml(c.description)}</div>
            </td>
            <td>
                <div style="display:flex; flex-wrap:wrap; gap:4px;">
                    ${(c.targetCompanies || []).map(co => `<span class="company-tag">${escapeHtml(co)}</span>`).join("")}
                </div>
            </td>
            <td style="white-space:nowrap; font-family:var(--font-mono);">${c.durationMinutes}m</td>
            <td style="white-space:nowrap; font-family:var(--font-mono); color:var(--text-primary);"><strong>${c.solvedCount} / ${c.totalProblems}</strong></td>
            <td><span class="status-pill status-${c.status}">${c.status.replace("_", " ")}</span></td>
        </tr>
    `).join("");
}

function filterContestsTable() {
    const q = (document.getElementById("contestSearchInput")?.value || "").toLowerCase();
    const cat = document.getElementById("contestCatFilter")?.value || "";
    const filtered = (window._allContests || []).filter(c => {
        if (cat && c.category !== cat) return false;
        if (q) {
            const hay = `${c.title} ${c.description} ${(c.targetCompanies || []).join(" ")}`.toLowerCase();
            if (!hay.includes(q)) return false;
        }
        return true;
    });
    const tbody = document.getElementById("contestsTableBody");
    if (tbody) tbody.innerHTML = renderContestRows(filtered);
}

// ==================== 3. CHAPTER WORKSPACE (INSTANT SWITCHING & ZERO FLICKER!) ====================
async function renderChapterWorkspace(chapterId, itemType, itemId) {
    const isSameMountedChapter =
        state.mountedChapterId === chapterId &&
        state.currentChapter &&
        state.currentChapter.id === chapterId &&
        document.getElementById("chapterSidebar") !== null;

    let ch = state.currentChapter;

    if (!isSameMountedChapter) {
        // Desktop: always open sidebar by default; Mobile: start closed as slide-over drawer so content is full-screen
        state.sidebarCollapsed = isMobileViewport();
        state.collapsedGroups = {};
        ch = await api(`/api/chapters/${chapterId}`);
        state.currentChapter = ch;
        state.mountedChapterId = chapterId;

        // Default all problem groups to collapsed; if opening a specific problem directly, expand only its group
        const activeProblemObj = (itemType === "problem" && itemId)
            ? (ch.problems || []).find(p => p.id === itemId)
            : null;
        for (const p of (ch.problems || [])) {
            const grpKey = `${ch.id}::${p.groupName}`;
            if (!(grpKey in state.collapsedGroups)) {
                state.collapsedGroups[grpKey] = !(activeProblemObj && activeProblemObj.groupName === p.groupName);
            }
        }
    }

    // Default first item when none specified in hash
    if (!itemType || !itemId) {
        if (ch.sections && ch.sections.length > 0) {
            itemType = "section";
            itemId = ch.sections[0].id;
        } else if (ch.problems && ch.problems.length > 0) {
            itemType = "problem";
            itemId = ch.problems[0].id;
        }
    }

    state.currentSectionId = itemType === "section" ? itemId : null;
    const navSequence = buildChapterSequence(ch);
    const curIndex = navSequence.findIndex(x => x.type === itemType && x.id === itemId);
    const prevItem = curIndex > 0 ? navSequence[curIndex - 1] : null;
    const nextItem = (curIndex >= 0 && curIndex + 1 < navSequence.length) ? navSequence[curIndex + 1] : null;

    if (!isSameMountedChapter) {
        // Mount shell + sidebar ONCE for this chapter
        const root = document.getElementById("appRoot");
        const startCollapsed = state.sidebarCollapsed;
        root.innerHTML = `
            <div class="workspace-shell ${startCollapsed ? 'sidebar-is-collapsed' : ''}" id="workspaceShell">
                <div class="sidebar-backdrop ${!startCollapsed ? 'visible' : ''}" id="sidebarBackdrop" onclick="toggleSidebar()"></div>
                <aside class="chapter-sidebar ${startCollapsed ? 'collapsed' : ''}" id="chapterSidebar">
                    <div class="sidebar-header">
                        <div class="sidebar-title-row">
                            <div class="sidebar-chapter-title">${escapeHtml(ch.title)}</div>
                            <button class="sidebar-toggle-btn" onclick="toggleSidebar()" title="Collapse Sidebar">&laquo;</button>
                        </div>
                        <div class="sidebar-progress-text" id="sidebarProgressText">
                            ${ch.completedItems} of ${ch.totalItems} Complete (${ch.percent}%)
                        </div>
                        <div class="progress-bar-track" style="height:6px;">
                            <div class="progress-bar-fill" id="sidebarProgressBar" style="width:${ch.percent}%"></div>
                        </div>
                    </div>
                    <div class="sidebar-scroll" id="sidebarScroll">
                        ${renderSidebarTreeHtml(ch, itemType, itemId)}
                    </div>
                </aside>

                <div class="workspace-main">
                    <div class="workspace-topbar">
                        <div style="display:flex; align-items:center; gap:12px; min-width:0;">
                            <button class="sidebar-toggle-btn sidebar-reopen-btn ${startCollapsed ? 'visible' : ''}" id="sidebarReopenBtn"
                                    onclick="toggleSidebar()" title="Open Chapter Sidebar">&raquo;</button>
                            ${ch.prevChapter
                                ? `<span class="ws-link" onclick="navigate('chapter/${ch.prevChapter.id}')">&larr; ${escapeHtml(ch.prevChapter.title)}</span>`
                                : `<span class="muted-text" style="font-size:13.5px;">First Chapter</span>`}
                        </div>

                        <div class="workspace-nav-center">
                            <button class="ws-pill-btn ws-pill-arrow" id="wsPrevBtn" title="Previous item">&laquo;</button>
                            <button class="ws-pill-btn ws-pill-course" onclick="navigate('course')">&#9776; Course</button>
                            <button class="ws-pill-btn ws-pill-arrow" id="wsNextBtn" title="Next item">&raquo;</button>
                        </div>

                        <div>
                            ${ch.nextChapter
                                ? `<span class="ws-link" onclick="navigate('chapter/${ch.nextChapter.id}')">${escapeHtml(ch.nextChapter.title)} &rarr;</span>`
                                : `<span class="muted-text" style="font-size:13.5px;">Final Chapter</span>`}
                        </div>
                    </div>

                    <div id="workspaceBody" style="flex:1; display:flex; min-height:0; overflow:hidden;"></div>
                </div>
            </div>
        `;
    } else {
        // SAME CHAPTER: Do NOT touch #sidebarScroll DOM or scrollTop!
        // Only flip the active highlight + emerald dot in place!
        updateSidebarActiveHighlight(itemType, itemId);
        // On mobile/tablet, auto-close slide-over drawer when user picks an item
        if (isMobileViewport() && !state.sidebarCollapsed) {
            toggleSidebar();
        }
    }

    // When navigating to a problem via Next/Prev arrows, auto-expand its parent group if collapsed
    if (itemType === "problem" && itemId && isSameMountedChapter) {
        const targetProb = (ch.problems || []).find(p => p.id === itemId);
        if (targetProb) {
            const grpKey = `${ch.id}::${targetProb.groupName}`;
            if (state.collapsedGroups[grpKey]) {
                toggleSidebarGroup(grpKey);
            }
        }
    }

    // Update Prev/Next topbar button handlers in place
    const prevBtn = document.getElementById("wsPrevBtn");
    const nextBtn = document.getElementById("wsNextBtn");
    if (prevBtn) {
        prevBtn.disabled = !prevItem;
        prevBtn.onclick = prevItem ? () => navigate(`chapter/${ch.id}/${prevItem.type}/${prevItem.id}`) : null;
    }
    if (nextBtn) {
        nextBtn.disabled = !nextItem;
        nextBtn.onclick = nextItem ? () => navigate(`chapter/${ch.id}/${nextItem.type}/${nextItem.id}`) : null;
    }

    // Render right-side item body cleanly without touching sidebar
    if (itemType === "section") {
        const sec = ch.sections.find(s => s.id === itemId);
        if (sec) renderTheoryView(sec, nextItem);
    } else if (itemType === "problem" && itemId) {
        await loadAndRenderProblemSplitView(itemId, null);
    }
}

/* Instant 0ms CSS-only sidebar toggle — ZERO network calls, ZERO DOM rebuild, ZERO flicker! */
function toggleSidebar() {
    state.sidebarCollapsed = !state.sidebarCollapsed;
    const shell = document.getElementById("workspaceShell");
    const sb = document.getElementById("chapterSidebar");
    const reopenBtn = document.getElementById("sidebarReopenBtn");
    const backdrop = document.getElementById("sidebarBackdrop");
    if (shell) shell.classList.toggle("sidebar-is-collapsed", state.sidebarCollapsed);
    if (sb) sb.classList.toggle("collapsed", state.sidebarCollapsed);
    if (reopenBtn) reopenBtn.classList.toggle("visible", state.sidebarCollapsed);
    if (backdrop) backdrop.classList.toggle("visible", !state.sidebarCollapsed);
}

function updateSidebarActiveHighlight(itemType, itemId) {
    const key = `${itemType}:${itemId}`;
    document.querySelectorAll("#sidebarScroll .sidebar-item").forEach(el => {
        el.classList.toggle("active", el.dataset.navKey === key);
    });
}

function updateSidebarProgressUi(ch) {
    ch.percent = ch.totalItems === 0 ? 0 : Math.round(100 * ch.completedItems / ch.totalItems);
    const sbTxt = document.getElementById("sidebarProgressText");
    const sbBar = document.getElementById("sidebarProgressBar");
    if (sbTxt) sbTxt.textContent = `${ch.completedItems} of ${ch.totalItems} Complete (${ch.percent}%)`;
    if (sbBar) sbBar.style.width = `${ch.percent}%`;
}

function buildChapterSequence(ch) {
    const seq = [];
    const usedProblemIds = new Set();
    for (const sec of ch.sections) {
        seq.push({ type: "section", id: sec.id });
        const secProblems = ch.problems.filter(p => p.sectionId === sec.id && !p.groupName.includes("Question Bank"));
        for (const p of secProblems) {
            seq.push({ type: "problem", id: p.id });
            usedProblemIds.add(p.id);
        }
    }
    for (const p of ch.problems) {
        if (!usedProblemIds.has(p.id)) seq.push({ type: "problem", id: p.id });
    }
    return seq;
}

function renderSidebarTreeHtml(ch, activeType, activeId) {
    const html = [];
    const usedProblemIds = new Set();

    for (const sec of ch.sections) {
        const isActive = activeType === "section" && activeId === sec.id;
        html.push(`
            <div class="sidebar-item sidebar-theory-item ${isActive ? 'active' : ''}"
                 data-nav-key="section:${sec.id}"
                 onclick="navigate('chapter/${ch.id}/section/${sec.id}')">
                <div class="sidebar-item-left">
                    <span class="sidebar-active-dot"></span>
                    <span class="sidebar-section-icon">${ICONS.doc}</span>
                    <span class="sidebar-item-label" title="${escapeHtml(sec.title)}">${escapeHtml(sec.title)}</span>
                </div>
                <span class="tick-circle ${sec.read ? 'done' : 'pending'}" data-tick="section:${sec.id}">&#10003;</span>
            </div>
        `);

        const secProblems = ch.problems.filter(p => p.sectionId === sec.id && !p.groupName.includes("Question Bank"));
        if (secProblems.length > 0) {
            const grpKey = `${ch.id}::${secProblems[0].groupName}`;
            html.push(renderProblemGroupSidebar(ch.id, secProblems[0].groupName, grpKey, secProblems, activeType, activeId));
            secProblems.forEach(p => usedProblemIds.add(p.id));
        }
    }

    const remainingGroups = new Map();
    for (const p of ch.problems) {
        if (usedProblemIds.has(p.id)) continue;
        if (!remainingGroups.has(p.groupName)) remainingGroups.set(p.groupName, []);
        remainingGroups.get(p.groupName).push(p);
    }
    for (const [grpName, probs] of remainingGroups.entries()) {
        const grpKey = `${ch.id}::${grpName}`;
        html.push(renderProblemGroupSidebar(ch.id, grpName, grpKey, probs, activeType, activeId));
    }

    return html.join("");
}

function renderProblemGroupSidebar(chapterId, groupName, grpKey, probs, activeType, activeId) {
    const solvedCnt = probs.filter(p => p.solved).length;
    const isCollapsed = state.collapsedGroups[grpKey] !== false;
    const safeKey = escapeHtml(grpKey);
    return `
        <div class="sidebar-group-header" data-grp-header="${safeKey}" onclick="toggleSidebarGroup('${safeKey}')">
            <span class="sidebar-group-title" data-grp-count="${safeKey}">
                <span class="sidebar-group-icon">${ICONS.code}</span>
                <span>${escapeHtml(groupName)} (${solvedCnt}/${probs.length})</span>
            </span>
            <span data-grp-arrow="${safeKey}">${isCollapsed ? "&#9656;" : "&#9662;"}</span>
        </div>
        <div class="sidebar-group-items ${isCollapsed ? 'hidden' : ''}" data-grp-body="${safeKey}">
            ${probs.map(p => {
                const isActive = activeType === "problem" && activeId === p.id;
                return `
                    <div class="sidebar-item ${isActive ? 'active' : ''}"
                         data-nav-key="problem:${p.id}"
                         onclick="navigate('chapter/${chapterId}/problem/${p.id}')">
                        <div class="sidebar-item-left">
                            <span class="sidebar-active-dot"></span>
                            <span class="sidebar-item-label" title="${escapeHtml(p.title)}">${escapeHtml(p.title)}</span>
                        </div>
                        <span class="tick-circle ${p.solved ? 'done' : 'pending'}" data-tick="problem:${p.id}">&#10003;</span>
                    </div>
                `;
            }).join("")}
        </div>
    `;
}

/* Toggle sidebar group WITHOUT re-rendering #sidebarScroll (preserves scroll position 100%) */
function toggleSidebarGroup(grpKey) {
    state.collapsedGroups[grpKey] = !state.collapsedGroups[grpKey];
    const body = document.querySelector(`[data-grp-body="${CSS.escape(grpKey)}"]`);
    const arrow = document.querySelector(`[data-grp-arrow="${CSS.escape(grpKey)}"]`);
    if (body) body.classList.toggle("hidden", !!state.collapsedGroups[grpKey]);
    if (arrow) arrow.innerHTML = state.collapsedGroups[grpKey] ? "&#9656;" : "&#9662;";
}

// ==================== THEORY READER VIEW (MENTORPICK FULL-WIDTH SCROLL + COMFORTABLE PADDING) ====================
function renderTheoryView(sec, nextItem) {
    const body = document.getElementById("workspaceBody");
    body.innerHTML = `
        <div class="theory-scroll-wrapper" id="theoryScrollPane">
            <div class="theory-pane">
                <div class="md-body">
                    ${window.QueryForgeMarkdown.render(sec.markdownContent)}
                </div>
                <div class="theory-footer">
                    <button class="btn ${sec.read ? 'btn-secondary' : 'btn-primary'}"
                            id="markReadBtn"
                            onclick="toggleSectionRead('${sec.id}', ${!sec.read})">
                        ${sec.read ? "&#10003; Marked as Read (Mark as Unread)" : "Mark as Read"}
                    </button>
                    ${nextItem ? `
                        <button class="btn btn-secondary"
                                onclick="navigate('chapter/${state.currentChapter.id}/${nextItem.type}/${nextItem.id}')">
                            Next: ${nextItem.type === "problem" ? "Practice Problem" : "Next Section"} &rarr;
                        </button>
                    ` : ""}
                </div>
            </div>
        </div>
    `;
}

async function toggleSectionRead(sectionId, nextReadState) {
    try {
        await api(`/api/sections/${sectionId}/read`, {
            method: "POST",
            body: JSON.stringify({ read: nextReadState })
        });
        const ch = state.currentChapter;
        if (ch) {
            const sec = ch.sections.find(s => s.id === sectionId);
            if (sec && sec.read !== nextReadState) {
                sec.read = nextReadState;
                ch.completedItems += nextReadState ? 1 : -1;
                updateSidebarProgressUi(ch);
                // Update sidebar tick in place — ZERO scroll reset!
                const tick = document.querySelector(`[data-tick="section:${CSS.escape(sectionId)}"]`);
                if (tick) {
                    tick.classList.toggle("done", nextReadState);
                    tick.classList.toggle("pending", !nextReadState);
                }
            }
            const btn = document.getElementById("markReadBtn");
            if (btn) {
                btn.className = `btn ${nextReadState ? 'btn-secondary' : 'btn-primary'}`;
                btn.innerHTML = nextReadState ? "&#10003; Marked as Read (Mark as Unread)" : "Mark as Read";
                btn.onclick = () => toggleSectionRead(sectionId, !nextReadState);
            }
        }
        await refreshTopProgress();
        showToast(nextReadState ? "Section marked as read!" : "Marked as unread.");
    } catch (e) {
        showToast(e.message, "error");
    }
}

// ==================== 4. PROBLEM SPLIT VIEW (PANEL 04) ====================
async function loadAndRenderProblemSplitView(problemId, contestId) {
    const targetContainer = document.getElementById("workspaceBody");
    const p = await api(`/api/problems/${problemId}`);
    state.currentProblem = p;
    state.currentProblemTab = "description";
    state.lastExecResult = null;
    state.activeTestIndex = 0;

    const initialSql = (p.savedSql && p.savedSql.trim().length > 0) ? p.savedSql : (p.starterSql || "");

    targetContainer.innerHTML = `
        <div class="split-view" id="problemSplitView" data-mobile-pane="problem">
            <!-- Mobile/Tablet Full-Screen Pane Switcher -->
            <div class="mobile-pane-switcher">
                <button class="mobile-pane-btn active" id="mobBtnProblem" onclick="switchMobileProblemPane('problem')">&#128196; Problem</button>
                <button class="mobile-pane-btn" id="mobBtnCode" onclick="switchMobileProblemPane('code')">&lt;/&gt; Code &amp; Output</button>
            </div>
            <!-- LEFT PANE -->
            <div class="problem-left">
                <div class="problem-tabs">
                    <button class="ptab active" data-ptab="description" onclick="switchProblemTab('description')">${ICONS.doc} Description</button>
                    <button class="ptab" data-ptab="hints" onclick="switchProblemTab('hints')">${ICONS.bulb} Hints (${(p.hints || []).length})</button>
                    <button class="ptab" data-ptab="editorial" onclick="switchProblemTab('editorial')">${ICONS.code} Editorial</button>
                    <button class="ptab" data-ptab="submissions" onclick="switchProblemTab('submissions')">${ICONS.history} Submissions</button>
                </div>
                <div class="problem-left-scroll" id="problemLeftContent">
                    ${renderProblemDescriptionHtml(p)}
                </div>
            </div>

            <!-- RIGHT PANE: Syntax-Highlighted PostgreSQL Editor + Results -->
            <div class="problem-right">
                <div class="editor-toolbar">
                    <div style="display:flex; align-items:center; gap:8px;">
                        <span class="dialect-pill">PostgreSQL</span>
                        ${p.allowDml ? `<span class="badge-soft" style="color:var(--accent-amber);">DML Enabled</span>` : ""}
                        <span class="muted-text" style="font-size:11.5px;">Ctrl+Enter: Run &bull; Ctrl+Shift+Enter: Submit</span>
                    </div>
                    <button class="btn btn-secondary btn-sm" onclick="resetStarterSql()">${ICONS.reset} Reset SQL</button>
                </div>

                <div class="editor-container">
                    <div class="line-numbers" id="sqlLineNumbers">1</div>
                    <div class="editor-stage">
                        <pre class="sql-highlight-layer" id="sqlHighlightLayer" aria-hidden="true"></pre>
                        <textarea id="sqlEditor" class="sql-textarea" spellcheck="false" autocomplete="off" autocorrect="off" autocapitalize="off"
                                  placeholder="-- Write your PostgreSQL query here...">${escapeHtml(initialSql)}</textarea>
                    </div>
                </div>

                <div class="action-bar">
                    <div class="action-bar-left">
                        <button class="btn btn-secondary btn-sm" id="runSqlBtn"
                                onclick="executeProblemSql(false, ${contestId ? `'${contestId}'` : 'null'})">
                            ${ICONS.play} Run
                        </button>
                        <span style="font-family:var(--font-mono); font-size:11.5px; color:var(--text-muted);">
                            ${p.totalTestCases} Test Cases
                        </span>
                    </div>
                    <div class="action-bar-right">
                        <button class="btn btn-primary btn-sm" id="submitSqlBtn"
                                onclick="executeProblemSql(true, ${contestId ? `'${contestId}'` : 'null'})">
                            Submit
                        </button>
                    </div>
                </div>

                <div class="results-panel" id="resultsPanel">
                    ${renderInitialTestPreviewHtml(p)}
                </div>
            </div>
        </div>
    `;

    wireSyntaxEditor("sqlEditor", "sqlHighlightLayer", "sqlLineNumbers", (shiftKey) => {
        executeProblemSql(shiftKey, contestId || null);
    });
}

function switchMobileProblemPane(pane) {
    const split = document.getElementById("problemSplitView");
    if (split) split.setAttribute("data-mobile-pane", pane);
    document.getElementById("mobBtnProblem")?.classList.toggle("active", pane === "problem");
    document.getElementById("mobBtnCode")?.classList.toggle("active", pane === "code");
}

function renderProblemDescriptionHtml(p) {
    const targetChapter = (p.sectionId || "").split("-")[0] || p.chapterId;
    return `
        <div class="problem-title-row">
            <h2>${escapeHtml(p.title)}</h2>
            ${p.solved ? `<span class="status-pill status-COMPLETED">&#10003; SOLVED</span>` : ""}
        </div>

        <div class="badge-row">
            <span class="diff-badge diff-${p.difficulty}">${escapeHtml(p.difficulty.replace("_", "-"))}</span>
            ${(p.companyTags || []).map(co => `<span class="company-tag">${escapeHtml(co)}</span>`).join("")}
            ${(p.topicTags || []).map(t => `<span class="badge-soft">${escapeHtml(t)}</span>`).join("")}
        </div>

        <div class="topic-ref-box">
            <div>
                <span class="muted-text">Related Topic:</span>
                <strong> ${escapeHtml(p.sectionLabel)}</strong>
            </div>
            <button class="topic-ref-link"
                    onclick="navigate('chapter/${targetChapter}/section/${p.sectionId}')">
                Review Theory &rarr;
            </button>
        </div>

        <div class="md-body">
            ${window.QueryForgeMarkdown.render(p.description)}
        </div>

        <div class="schema-block">
            <div class="block-label">Table Schema</div>
            <pre style="background:var(--bg-surface); border:1px solid var(--border-default); padding:10px 12px; border-radius:6px; font-family:var(--font-mono); font-size:12px; overflow-x:auto; color:var(--text-secondary); margin-bottom:14px;">${escapeHtml(p.schemaDisplay)}</pre>

            ${(p.sampleInputTables || []).length > 0 ? `
                <div class="block-label">Sample Input Tables (Test 1)</div>
                ${p.sampleInputTables.map(tbl => renderDataTableHtml(tbl.tableName, tbl.columns, tbl.rows)).join("")}
            ` : ""}

            ${(p.visibleTestCases || []).length > 0 ? `
                <div class="block-label" style="margin-top:14px;">Expected Output (Test 1)</div>
                ${renderDataTableHtml("expected_output", p.visibleTestCases[0].expectedColumns, p.visibleTestCases[0].expectedRows)}
            ` : ""}
        </div>
    `;
}

function renderDataTableHtml(caption, columns, rows) {
    if (!columns || columns.length === 0) {
        return `<div class="muted-text" style="margin-bottom:10px;">(No columns returned)</div>`;
    }
    return `
        <div class="data-table-wrap">
            ${caption ? `<div class="data-table-caption">${escapeHtml(caption)}</div>` : ""}
            <table class="data-table">
                <thead>
                    <tr>${columns.map(c => `<th>${escapeHtml(c)}</th>`).join("")}</tr>
                </thead>
                <tbody>
                    ${(!rows || rows.length === 0)
                        ? `<tr><td colspan="${columns.length}" class="null-val">(0 rows)</td></tr>`
                        : rows.map(r => `<tr>${r.map(v =>
                            `<td class="${v === 'NULL' ? 'null-val' : ''}">${escapeHtml(v)}</td>`
                        ).join("")}</tr>`).join("")}
                </tbody>
            </table>
        </div>
    `;
}

function renderInitialTestPreviewHtml(p) {
    const vis = p.visibleTestCases || [];
    if (vis.length === 0) {
        return `<p class="muted-text">Click <strong>Run</strong> to test your PostgreSQL query or <strong>Submit</strong> to grade all test cases.</p>`;
    }
    return `
        <div class="muted-text" style="margin-bottom:10px; font-size:12.5px;">
            Isolated PostgreSQL sandbox ready. Press <strong>Run</strong> (Ctrl+Enter) or <strong>Submit</strong> (Ctrl+Shift+Enter).
        </div>
        <div class="block-label">Expected Output (Test 1)</div>
        ${renderDataTableHtml("", vis[0].expectedColumns, vis[0].expectedRows)}
    `;
}

async function switchProblemTab(tab) {
    state.currentProblemTab = tab;
    document.querySelectorAll(".problem-tabs .ptab").forEach(btn => {
        btn.classList.toggle("active", btn.dataset.ptab === tab);
    });
    const box = document.getElementById("problemLeftContent");
    const p = state.currentProblem;
    if (!box || !p) return;

    if (tab === "description") {
        box.innerHTML = renderProblemDescriptionHtml(p);
    } else if (tab === "hints") {
        box.innerHTML = `
            <h3 style="margin-bottom:12px;">Hints for ${escapeHtml(p.title)}</h3>
            ${(p.hints || []).map((h, idx) => `
                <div class="hint-card">
                    <div class="block-label">Hint ${idx + 1}</div>
                    <div class="md-body">${window.QueryForgeMarkdown.render(h)}</div>
                </div>
            `).join("")}
        `;
    } else if (tab === "editorial") {
        box.innerHTML = `
            <h3 style="margin-bottom:12px;">Editorial &amp; Reference PostgreSQL Solution</h3>
            <div class="md-body" style="margin-bottom:16px;">
                ${window.QueryForgeMarkdown.render(p.editorial)}
            </div>
            <div class="block-label">Reference PostgreSQL Query</div>
            <div class="md-body">
                ${window.QueryForgeMarkdown.render("```sql\n" + p.referenceSql + "\n```")}
            </div>
            <button class="btn btn-secondary btn-sm" onclick="loadSqlIntoEditor(${JSON.stringify(p.referenceSql).replace(/"/g, '&quot;')})">
                Load Reference Solution into Editor
            </button>
        `;
    } else if (tab === "submissions") {
        box.innerHTML = `<div class="muted-text">Loading persisted submissions...</div>`;
        const subs = await api(`/api/problems/${p.id}/submissions`);
        if (subs.length === 0) {
            box.innerHTML = `<p class="muted-text">No submissions yet for this problem. Click <strong>Submit</strong> to record your first attempt!</p>`;
            return;
        }
        box.innerHTML = `
            <h3 style="margin-bottom:12px;">Submissions for: ${escapeHtml(p.title)}</h3>
            ${subs.map(s => `
                <div class="hint-card" style="cursor:pointer;" onclick='openSubmissionCodeModal(${JSON.stringify(s).replace(/'/g, "&#39;")})'>
                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:5px;">
                        <strong style="color:${s.verdict === 'ACCEPTED' ? 'var(--status-pass)' : 'var(--status-fail)'}; font-family:var(--font-mono);">
                            ${escapeHtml(s.verdict.replace(/_/g, " "))}
                        </strong>
                        <span class="badge-soft">${s.passedTests}/${s.totalTests} tests &bull; ${s.executionMs} ms</span>
                    </div>
                    <div class="muted-text" style="font-size:12px;">${escapeHtml(s.submittedAt)} &bull; ID #${s.submissionId}</div>
                </div>
            `).join("")}
        `;
    }
}

function loadSqlIntoEditor(sql) {
    const ed = document.getElementById("sqlEditor");
    if (ed) {
        ed.value = sql;
        syncSyntaxEditor("sqlEditor", "sqlHighlightLayer", "sqlLineNumbers");
        showToast("Loaded SQL into editor.");
    }
}

function resetStarterSql() {
    if (!state.currentProblem) return;
    loadSqlIntoEditor(state.currentProblem.starterSql || "");
}

function wireSyntaxEditor(textareaId, highlightId, gutterId, onCtrlEnter) {
    const editor = document.getElementById(textareaId);
    const hl = document.getElementById(highlightId);
    const gutter = document.getElementById(gutterId);
    if (!editor || !hl || !gutter) return;

    const sync = () => syncSyntaxEditor(textareaId, highlightId, gutterId);
    sync();

    editor.addEventListener("input", sync);
    editor.addEventListener("scroll", () => {
        hl.scrollTop = editor.scrollTop;
        hl.scrollLeft = editor.scrollLeft;
        gutter.scrollTop = editor.scrollTop;
    });

    editor.addEventListener("keydown", (e) => {
        if (e.key === "Tab") {
            e.preventDefault();
            const start = editor.selectionStart;
            const end = editor.selectionEnd;
            editor.value = editor.value.substring(0, start) + "  " + editor.value.substring(end);
            editor.selectionStart = editor.selectionEnd = start + 2;
            sync();
        } else if (e.key === "Enter" && (e.ctrlKey || e.metaKey)) {
            e.preventDefault();
            if (onCtrlEnter) onCtrlEnter(e.shiftKey);
        }
    });
}

function syncSyntaxEditor(textareaId, highlightId, gutterId) {
    const editor = document.getElementById(textareaId);
    const hl = document.getElementById(highlightId);
    const gutter = document.getElementById(gutterId);
    if (!editor || !hl || !gutter) return;

    hl.innerHTML = highlightSql(editor.value);
    const count = Math.max(1, editor.value.split("\n").length);
    let nums = "";
    for (let i = 1; i <= count; i++) nums += i + "\n";
    gutter.textContent = nums;
}

// ==================== RUN & SUBMIT AGAINST POSTGRESQL ====================
async function executeProblemSql(isSubmit, contestId) {
    const p = state.currentProblem;
    const editor = document.getElementById("sqlEditor");
    if (!p || !editor) return;

    const runBtn = document.getElementById("runSqlBtn");
    const subBtn = document.getElementById("submitSqlBtn");
    const panel = document.getElementById("resultsPanel");
    const sql = editor.value;

    runBtn.disabled = true;
    subBtn.disabled = true;
    panel.innerHTML = `<div class="muted-text">Executing in isolated PostgreSQL sandbox...</div>`;

    try {
        const endpoint = isSubmit ? `/api/problems/${p.id}/submit` : `/api/problems/${p.id}/run`;
        const res = await api(endpoint, {
            method: "POST",
            body: JSON.stringify({ sql, contestId: contestId || null })
        });
        state.lastExecResult = res;
        state.activeTestIndex = 0;
        renderExecutionResult(res);
        // Smoothly bring results into view inside the right pane (just like MentorPick)
        panel.scrollIntoView({ behavior: "smooth", block: "nearest" });

        if (isSubmit) {
            openVerdictModal(res, p, sql);
            if (res.verdict === "ACCEPTED") {
                p.solved = true;
                await refreshTopProgress();
                // Update sidebar tick & group count IN PLACE — ZERO scroll jump!
                if (state.currentChapter) {
                    const chProb = state.currentChapter.problems.find(x => x.id === p.id);
                    if (chProb && !chProb.solved) {
                        chProb.solved = true;
                        state.currentChapter.completedItems += 1;
                        updateSidebarProgressUi(state.currentChapter);

                        const tick = document.querySelector(`[data-tick="problem:${CSS.escape(p.id)}"]`);
                        if (tick) {
                            tick.classList.add("done");
                            tick.classList.remove("pending");
                        }
                        const grpKey = `${state.currentChapter.id}::${chProb.groupName}`;
                        const grpProbs = state.currentChapter.problems.filter(x => x.groupName === chProb.groupName);
                        const solvedInGrp = grpProbs.filter(x => x.solved).length;
                        const grpLbl = document.querySelector(`[data-grp-count="${CSS.escape(grpKey)}"]`);
                        if (grpLbl) grpLbl.innerHTML = `<span class="sidebar-group-icon">${ICONS.code}</span><span>${escapeHtml(chProb.groupName)} (${solvedInGrp}/${grpProbs.length})</span>`;
                    }
                }
                if (state.currentProblemTab === "description") {
                    const left = document.getElementById("problemLeftContent");
                    if (left) left.innerHTML = renderProblemDescriptionHtml(p);
                }
                showToast("ACCEPTED! Problem marked as solved in PostgreSQL.");
            } else {
                showToast(`Verdict: ${res.verdict.replace(/_/g, " ")} (${res.passedTests}/${res.totalTests})`, "error");
            }
        }
    } catch (e) {
        panel.innerHTML = `<div class="error-box">${escapeHtml(e.message)}</div>`;
    } finally {
        runBtn.disabled = false;
        subBtn.disabled = false;
    }
}

function renderExecutionResult(res) {
    const panel = document.getElementById("resultsPanel");
    if (!panel) return;

    const tests = res.testResults || [];
    const cur = tests[state.activeTestIndex] || tests[0];
    const verdictLabel = (!res.submission && res.verdict === "ACCEPTED")
        ? "PASSED"
        : res.verdict.replace(/_/g, " ");

    panel.innerHTML = `
        <div class="verdict-banner verdict-${res.verdict}">
            <span>${res.submission ? "Submission" : "Run"}: ${escapeHtml(verdictLabel)} (${res.passedTests}/${res.totalTests} passed)</span>
            <span style="font-family:var(--font-mono); font-size:12px;">${res.totalExecutionMs} ms</span>
        </div>

        ${res.errorMessage && tests.length === 0 ? `<div class="error-box">${escapeHtml(res.errorMessage)}</div>` : ""}

        ${tests.length > 0 ? `
            <div class="tc-tabs">
                ${tests.map((t, idx) => `
                    <button class="tc-tab ${idx === state.activeTestIndex ? 'active' : ''} ${t.passed ? 'pass' : 'fail'}"
                            onclick="selectTestResultTab(${idx})">
                        ${t.passed ? "&#10003;" : "&#10007;"} ${escapeHtml(t.name)}${t.hidden ? " (Hidden)" : ""}
                    </button>
                `).join("")}
            </div>
            ${cur ? renderSingleTestDetail(cur) : ""}
        ` : ""}
    `;
}

function selectTestResultTab(idx) {
    state.activeTestIndex = idx;
    if (state.lastExecResult) renderExecutionResult(state.lastExecResult);
}

function renderSingleTestDetail(tc) {
    if (tc.errorMessage) {
        return `<div class="error-box">${escapeHtml(tc.errorMessage)}</div>`;
    }
    if (tc.hidden && tc.passed) {
        return `<p style="color:var(--status-pass); font-weight:600; font-size:13px;">&#10003; Hidden edge-case test passed in ${tc.executionMs} ms.</p>`;
    }
    return `
        <div style="display:grid; grid-template-columns:minmax(0,1fr) minmax(0,1fr); gap:12px;">
            <div style="min-width:0;">
                <div class="block-label">Actual (${(tc.actualRows || []).length} rows)</div>
                ${renderDataTableHtml("", tc.actualColumns, tc.actualRows)}
            </div>
            <div style="min-width:0;">
                <div class="block-label">Expected (${(tc.expectedRows || []).length} rows)</div>
                ${renderDataTableHtml("", tc.expectedColumns, tc.expectedRows)}
            </div>
        </div>
    `;
}

// ==================== 5. INTERACTIVE SQL COMPILER / PLAYGROUND (#code) ====================
async function renderSqlPlayground() {
    if (!state.playgroundPresets) {
        state.playgroundPresets = await api("/api/playground/presets");
    }
    if (state.playgroundSql === null && state.playgroundPresets.length > 0) {
        state.playgroundSql = state.playgroundPresets[0].sql;
    }

    const root = document.getElementById("appRoot");
    root.innerHTML = `
        <div class="playground-shell">
            <div class="playground-left">
                <div class="editor-toolbar">
                    <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
                        <span class="dialect-pill">PostgreSQL Compiler</span>
                        <select class="select-control" id="pgPresetSelect" style="padding:4px 8px; font-size:12px;"
                                onchange="loadPlaygroundPreset(this.value)">
                            ${state.playgroundPresets.map(p => `<option value="${escapeHtml(p.id)}">${escapeHtml(p.name)}</option>`).join("")}
                        </select>
                    </div>
                    <div style="display:flex; gap:8px;">
                        <button class="btn btn-secondary btn-sm" onclick="clearPlaygroundEditor()">Clear</button>
                        <button class="btn btn-primary btn-sm" id="pgRunBtn" onclick="runPlaygroundSql()">
                            ${ICONS.play} Run SQL (Ctrl+Enter)
                        </button>
                    </div>
                </div>

                <div class="editor-container">
                    <div class="line-numbers" id="pgLineNumbers">1</div>
                    <div class="editor-stage">
                        <pre class="sql-highlight-layer" id="pgHighlightLayer" aria-hidden="true"></pre>
                        <textarea id="pgEditor" class="sql-textarea" spellcheck="false" autocomplete="off"
                                  placeholder="-- Write any multi-statement PostgreSQL script (CREATE TABLE, INSERT, SELECT, EXPLAIN...)&#10;-- Runs inside an isolated rolled-back schema.">${escapeHtml(state.playgroundSql || "")}</textarea>
                    </div>
                </div>
            </div>

            <div class="playground-right">
                <div class="editor-toolbar">
                    <span style="font-weight:600; color:var(--text-primary);">Execution Output</span>
                    <span class="muted-text" id="pgMetaStatus" style="font-family:var(--font-mono); font-size:11.5px;">Isolated sandbox &bull; Auto-rollback</span>
                </div>
                <div class="playground-output-scroll" id="pgOutput">
                    <p class="muted-text">
                        Write any PostgreSQL script (<code>CREATE TABLE</code>, <code>INSERT</code>, <code>SELECT</code>, <code>WITH</code>, window functions, <code>ON CONFLICT ... RETURNING</code>, or <code>EXPLAIN</code>) and press <strong>Run SQL (Ctrl+Enter)</strong>.
                    </p>
                </div>
            </div>
        </div>
    `;

    wireSyntaxEditor("pgEditor", "pgHighlightLayer", "pgLineNumbers", () => runPlaygroundSql());
}

function loadPlaygroundPreset(presetId) {
    const preset = (state.playgroundPresets || []).find(p => p.id === presetId);
    const ed = document.getElementById("pgEditor");
    if (preset && ed) {
        ed.value = preset.sql;
        state.playgroundSql = preset.sql;
        syncSyntaxEditor("pgEditor", "pgHighlightLayer", "pgLineNumbers");
    }
}

function clearPlaygroundEditor() {
    const ed = document.getElementById("pgEditor");
    if (ed) {
        ed.value = "";
        state.playgroundSql = "";
        syncSyntaxEditor("pgEditor", "pgHighlightLayer", "pgLineNumbers");
    }
}

async function runPlaygroundSql() {
    const ed = document.getElementById("pgEditor");
    const btn = document.getElementById("pgRunBtn");
    const outBox = document.getElementById("pgOutput");
    const meta = document.getElementById("pgMetaStatus");
    if (!ed || !outBox) return;

    state.playgroundSql = ed.value;
    btn.disabled = true;
    outBox.innerHTML = `<div class="muted-text">Running PostgreSQL script in isolated sandbox...</div>`;

    try {
        const res = await api("/api/playground/run", {
            method: "POST",
            body: JSON.stringify({ sql: ed.value })
        });
        if (meta) {
            meta.textContent = res.success
                ? `Executed ${(res.statements || []).length} statement(s) in ${res.totalExecutionMs} ms`
                : `Failed (${res.totalExecutionMs} ms)`;
        }
        if (!res.success) {
            outBox.innerHTML = `<div class="error-box">${escapeHtml(res.errorMessage || "Execution failed")}</div>`;
            return;
        }
        outBox.innerHTML = (res.statements || []).map(st => `
            <div class="stmt-card">
                <div class="stmt-card-head">
                    <span>Statement #${st.index} &mdash; <strong style="color:var(--accent-primary);">${escapeHtml(st.message)}</strong></span>
                    <span>${st.executionMs} ms</span>
                </div>
                <div style="font-family:var(--font-mono); font-size:11.5px; color:var(--text-muted); margin-bottom:${st.hasResultSet ? '10px' : '0'}; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">
                    ${escapeHtml(st.sqlPreview)}
                </div>
                ${st.hasResultSet ? renderDataTableHtml("", st.columns, st.rows) : ""}
            </div>
        `).join("");
    } catch (e) {
        outBox.innerHTML = `<div class="error-box">${escapeHtml(e.message)}</div>`;
    } finally {
        btn.disabled = false;
    }
}

// ==================== SUBMISSION VERDICT MODAL ====================
function openVerdictModal(res, problem, sql) {
    const body = document.getElementById("verdictModalBody");
    const isOk = res.verdict === "ACCEPTED";
    body.innerHTML = `
        <div class="qf-table-card" style="margin-bottom:16px;">
            <table class="qf-table">
                <thead>
                    <tr>
                        <th>Verdict</th>
                        <th>Dialect</th>
                        <th>Test Cases</th>
                        <th>Runtime</th>
                        <th>Submission ID</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td style="font-weight:700; font-family:var(--font-mono); color:${isOk ? 'var(--status-pass)' : 'var(--status-fail)'};">
                            ${escapeHtml(res.verdict.replace(/_/g, " "))}
                        </td>
                        <td>PostgreSQL</td>
                        <td style="font-family:var(--font-mono); color:var(--text-primary);"><strong>${res.passedTests} / ${res.totalTests}</strong></td>
                        <td style="font-family:var(--font-mono);">${res.totalExecutionMs} ms</td>
                        <td style="font-family:var(--font-mono);">#${res.submissionId}</td>
                    </tr>
                </tbody>
            </table>
        </div>
        ${res.errorMessage ? `<div class="error-box">${escapeHtml(res.errorMessage)}</div>` : ""}
        <div class="block-label">Submitted SQL</div>
        <div class="md-body">${window.QueryForgeMarkdown.render("```sql\n" + sql + "\n```")}</div>
    `;
    document.getElementById("verdictModal").classList.remove("hidden");
}

function openSubmissionCodeModal(sub) {
    const body = document.getElementById("verdictModalBody");
    const isOk = sub.verdict === "ACCEPTED";
    body.innerHTML = `
        <div class="qf-table-card" style="margin-bottom:16px;">
            <table class="qf-table">
                <thead>
                    <tr>
                        <th>Problem</th>
                        <th>Verdict</th>
                        <th>Tests</th>
                        <th>Runtime</th>
                        <th>Submitted At</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td style="color:var(--text-primary);"><strong>${escapeHtml(sub.problemTitle)}</strong></td>
                        <td style="font-weight:700; font-family:var(--font-mono); color:${isOk ? 'var(--status-pass)' : 'var(--status-fail)'};">${escapeHtml(sub.verdict.replace(/_/g, " "))}</td>
                        <td style="font-family:var(--font-mono);">${sub.passedTests} / ${sub.totalTests}</td>
                        <td style="font-family:var(--font-mono);">${sub.executionMs} ms</td>
                        <td>${escapeHtml(sub.submittedAt)}</td>
                    </tr>
                </tbody>
            </table>
        </div>
        ${sub.errorMessage ? `<div class="error-box">${escapeHtml(sub.errorMessage)}</div>` : ""}
        <div class="block-label">Submitted SQL</div>
        <div class="md-body">${window.QueryForgeMarkdown.render("```sql\n" + sub.submittedSql + "\n```")}</div>
        <div style="margin-top:14px;">
            <button class="btn btn-primary btn-sm"
                    onclick="closeModal('verdictModal'); navigate('chapter/${sub.chapterId}/problem/${sub.problemId}')">
                Open Problem in Editor &rarr;
            </button>
        </div>
    `;
    document.getElementById("verdictModal").classList.remove("hidden");
}

// ==================== 6. CONTEST ARENA ====================
async function renderContestArena(contestId, activeProblemId) {
    const c = await api(`/api/contests/${contestId}`);
    state.activeContest = c;
    const root = document.getElementById("appRoot");

    if (c.status === "NOT_STARTED" && !activeProblemId) {
        root.innerHTML = `
            <div class="container">
                <div class="contest-intro-card">
                    <button class="btn btn-secondary btn-sm" onclick="navigate('contests')">&larr; Back to Contests</button>
                    <h1>${escapeHtml(c.title)}</h1>
                    <p class="muted-text" style="margin-bottom:16px;">${escapeHtml(c.description)}</p>
                    <div class="badge-row">
                        <span class="badge-soft">${ICONS.history} ${c.durationMinutes} Minutes</span>
                        <span class="badge-soft">${c.totalProblems} SQL Problems</span>
                        ${(c.targetCompanies || []).map(co => `<span class="company-tag">${escapeHtml(co)}</span>`).join("")}
                    </div>
                    <p class="muted-text" style="margin:14px 0 22px;">
                        Every contest problem includes a <strong>Related Topic Box</strong> linking straight to its chapter section for instant review.
                    </p>
                    <button class="btn btn-primary" style="width:100%;" onclick="startContest('${c.id}')">
                        Start Contest (${c.durationMinutes} mins) &rarr;
                    </button>
                </div>
            </div>
        `;
        return;
    }

    state.contestRemainingSec = c.status === "IN_PROGRESS" ? (c.remainingSeconds || 0) : 0;

    root.innerHTML = `
        <div style="display:flex; flex-direction:column; height:calc(100vh - var(--topbar-h));">
            <div class="contest-timer-bar">
                <div style="display:flex; align-items:center; gap:12px;">
                    <button class="btn btn-secondary btn-sm" onclick="navigate('contests')">&larr; Contests</button>
                    <div>
                        <div style="font-weight:700; font-size:14.5px;">${escapeHtml(c.title)}</div>
                        <div class="muted-text" style="font-size:12px;">
                            Solved: <strong style="color:var(--text-primary);">${c.solvedCount} / ${c.totalProblems}</strong>
                            &bull; Status: <strong>${c.status.replace("_", " ")}</strong>
                        </div>
                    </div>
                </div>
                <div style="display:flex; align-items:center; gap:10px;">
                    ${c.status === "IN_PROGRESS"
                        ? `<div class="timer-clock" id="contestClock">${formatTimer(state.contestRemainingSec)}</div>
                           <button class="btn btn-danger btn-sm" onclick="finishContest('${c.id}')">Finish Contest</button>`
                        : `<button class="btn btn-primary btn-sm" onclick="startContest('${c.id}')">Retake Timed Contest</button>`}
                    ${activeProblemId
                        ? `<button class="btn btn-secondary btn-sm" onclick="navigate('contest/${c.id}')">All Questions</button>`
                        : ""}
                </div>
            </div>

            <div id="workspaceBody" style="flex:1; display:flex; min-height:0; overflow:auto;">
                ${activeProblemId ? "" : renderContestQuestionsTable(c)}
            </div>
        </div>
    `;

    if (c.status === "IN_PROGRESS") startCountdownTick();
    if (activeProblemId) await loadAndRenderProblemSplitView(activeProblemId, c.id);
}

function renderContestQuestionsTable(c) {
    return `
        <div class="container" style="padding-top:22px;">
            <div class="qf-table-card">
                <table class="qf-table">
                    <thead>
                        <tr>
                            <th>No.</th>
                            <th>Status</th>
                            <th>Problem Name</th>
                            <th>Related Chapter Topic</th>
                            <th>Company Tags</th>
                            <th>Difficulty</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${(c.problems || []).map(p => {
                            const targetCh = (p.sectionId || "").split("-")[0] || p.chapterId;
                            return `
                                <tr style="cursor:pointer;" onclick="navigate('contest/${c.id}/problem/${p.id}')">
                                    <td style="font-family:var(--font-mono);"><strong>${p.number}</strong></td>
                                    <td><span class="tick-circle ${p.solved ? 'done' : 'pending'}">&#10003;</span></td>
                                    <td>
                                        <a href="#contest/${c.id}/problem/${p.id}"
                                           onclick="event.stopPropagation(); navigate('contest/${c.id}/problem/${p.id}'); return false;"
                                           style="font-weight:600; color:var(--text-primary);">${escapeHtml(p.title)}</a>
                                    </td>
                                    <td>
                                        <span class="badge-soft" style="cursor:pointer; border-color:rgba(16,185,129,0.35); color:var(--accent-primary);"
                                              title="Open this theory section"
                                              onclick="event.stopPropagation(); navigate('chapter/${targetCh}/section/${p.sectionId}')">
                                            ${escapeHtml(p.sectionLabel)}
                                        </span>
                                    </td>
                                    <td>
                                        <div style="display:flex; flex-wrap:wrap; gap:4px;">
                                            ${(p.companyTags || []).length > 0
                                                ? p.companyTags.map(co => `<span class="company-tag">${escapeHtml(co)}</span>`).join("")
                                                : `<span class="muted-text">&mdash;</span>`}
                                        </div>
                                    </td>
                                    <td><span class="diff-badge diff-${p.difficulty}">${escapeHtml(p.difficulty.replace("_", "-"))}</span></td>
                                </tr>
                            `;
                        }).join("")}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

async function startContest(contestId) {
    try {
        await api(`/api/contests/${contestId}/start`, { method: "POST" });
        showToast("Contest timer started! Good luck!");
        await renderContestArena(contestId, null);
    } catch (e) {
        showToast(e.message, "error");
    }
}

async function finishContest(contestId) {
    try {
        await api(`/api/contests/${contestId}/finish`, { method: "POST" });
        stopBackgroundTimers();
        await refreshTopProgress();
        showToast("Contest finished and score saved to PostgreSQL!");
        await renderContestArena(contestId, null);
    } catch (e) {
        showToast(e.message, "error");
    }
}

function startCountdownTick() {
    if (state.contestTimerHandle) clearInterval(state.contestTimerHandle);
    state.contestTimerHandle = setInterval(() => {
        if (state.contestRemainingSec > 0) state.contestRemainingSec--;
        const el = document.getElementById("contestClock");
        if (el) {
            el.textContent = formatTimer(state.contestRemainingSec);
            el.classList.toggle("warn", state.contestRemainingSec <= 300);
        }
        if (state.contestRemainingSec <= 0) {
            clearInterval(state.contestTimerHandle);
            state.contestTimerHandle = null;
        }
    }, 1000);
}

function formatTimer(totalSec) {
    const mins = Math.floor(totalSec / 60);
    const secs = totalSec % 60;
    return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

// ==================== 7. GLOBAL PROBLEMS DIRECTORY ====================
async function renderProblemsDirectory() {
    const root = document.getElementById("appRoot");
    const problems = await api("/api/problems");
    state.problemsCache = problems;
    const companies = [...new Set(problems.flatMap(p => p.companyTags || []))].sort();

    root.innerHTML = `
        <div class="container">
            <h1 style="font-size:22px; font-weight:700; margin-bottom:4px;">All SQL Problems (${problems.length})</h1>
            <p class="muted-text" style="margin-bottom:18px;">Filter by chapter, difficulty, company tag, or solved status.</p>

            <div class="filter-bar">
                <input type="text" class="input-control" id="probSearch" placeholder="Search by title, topic, or company..." oninput="applyProblemsFilter()">
                <select class="select-control" id="probChapter" onchange="applyProblemsFilter()">
                    <option value="">All Chapters</option>
                    <option value="ch1">Chapter 1: Foundations &amp; NULLs</option>
                    <option value="ch2">Chapter 2: Joins &amp; CTEs</option>
                    <option value="ch3">Chapter 3: Window Functions</option>
                    <option value="ch4">Chapter 4: Transactions &amp; Schemas</option>
                    <option value="ch5">Chapter 5: Performance &amp; Indexes</option>
                    <option value="ch6">Chapter 6: Java / JDBC / JPA SQL</option>
                    <option value="ch7">Chapter 7: Placement Bank (35)</option>
                </select>
                <select class="select-control" id="probDiff" onchange="applyProblemsFilter()">
                    <option value="">All Difficulties</option>
                    <option value="EASY">Easy</option>
                    <option value="EASY_MEDIUM">Easy-Medium</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="MEDIUM_HARD">Medium-Hard</option>
                </select>
                <select class="select-control" id="probCompany" onchange="applyProblemsFilter()">
                    <option value="">All Companies</option>
                    ${companies.map(c => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join("")}
                </select>
                <select class="select-control" id="probStatus" onchange="applyProblemsFilter()">
                    <option value="">All Status</option>
                    <option value="solved">Solved</option>
                    <option value="unsolved">Unsolved</option>
                </select>
            </div>

            <div class="qf-table-card">
                <table class="qf-table">
                    <thead>
                        <tr>
                            <th>Status</th>
                            <th>Problem</th>
                            <th>Chapter / Section</th>
                            <th>Companies</th>
                            <th>Difficulty</th>
                        </tr>
                    </thead>
                    <tbody id="problemsTableBody">
                        ${renderProblemsTableRows(problems)}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

function renderProblemsTableRows(list) {
    if (list.length === 0) {
        return `<tr><td colspan="5" class="muted-text" style="text-align:center; padding:24px;">No matching SQL problems found.</td></tr>`;
    }
    return list.map(p => `
        <tr style="cursor:pointer;" onclick="navigate('chapter/${p.chapterId}/problem/${p.id}')">
            <td><span class="tick-circle ${p.solved ? 'done' : 'pending'}">&#10003;</span></td>
            <td style="color:var(--text-primary);"><strong>${escapeHtml(p.title)}</strong></td>
            <td style="font-size:12.5px;">${escapeHtml(p.sectionLabel)}</td>
            <td>
                <div style="display:flex; flex-wrap:wrap; gap:4px;">
                    ${(p.companyTags || []).map(c => `<span class="company-tag">${escapeHtml(c)}</span>`).join("")}
                </div>
            </td>
            <td><span class="diff-badge diff-${p.difficulty}">${escapeHtml(p.difficulty.replace("_", "-"))}</span></td>
        </tr>
    `).join("");
}

function applyProblemsFilter() {
    const q = (document.getElementById("probSearch")?.value || "").toLowerCase();
    const ch = document.getElementById("probChapter")?.value || "";
    const diff = document.getElementById("probDiff")?.value || "";
    const co = document.getElementById("probCompany")?.value || "";
    const st = document.getElementById("probStatus")?.value || "";

    const filtered = (state.problemsCache || []).filter(p => {
        if (ch && p.chapterId !== ch) return false;
        if (diff && p.difficulty !== diff) return false;
        if (co && !(p.companyTags || []).includes(co)) return false;
        if (st === "solved" && !p.solved) return false;
        if (st === "unsolved" && p.solved) return false;
        if (q) {
            const hay = `${p.title} ${p.sectionLabel} ${(p.companyTags || []).join(" ")} ${(p.topicTags || []).join(" ")}`.toLowerCase();
            if (!hay.includes(q)) return false;
        }
        return true;
    });
    const tbody = document.getElementById("problemsTableBody");
    if (tbody) tbody.innerHTML = renderProblemsTableRows(filtered);
}

// ==================== 8. GLOBAL SUBMISSIONS PAGE ====================
async function renderSubmissionsPage() {
    const root = document.getElementById("appRoot");
    const subs = await api("/api/submissions");

    root.innerHTML = `
        <div class="container">
            <h1 style="font-size:22px; font-weight:700; margin-bottom:4px;">Submission History</h1>
            <p class="muted-text" style="margin-bottom:18px;">All judged SQL submissions persisted in PostgreSQL (<code>qf_app.submissions</code>).</p>

            <div class="qf-table-card">
                <table class="qf-table">
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Problem</th>
                            <th>Verdict</th>
                            <th>Test Cases</th>
                            <th>Runtime</th>
                            <th>Submitted At</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${subs.length === 0
                            ? `<tr><td colspan="6" class="muted-text" style="text-align:center; padding:26px;">No submissions yet. Solve a problem and click Submit!</td></tr>`
                            : subs.map(s => `
                                <tr style="cursor:pointer;" onclick='openSubmissionCodeModal(${JSON.stringify(s).replace(/'/g, "&#39;")})'>
                                    <td style="font-family:var(--font-mono);">#${s.submissionId}</td>
                                    <td style="color:var(--text-primary);"><strong>${escapeHtml(s.problemTitle)}</strong></td>
                                    <td style="font-weight:700; font-family:var(--font-mono); color:${s.verdict === 'ACCEPTED' ? 'var(--status-pass)' : 'var(--status-fail)'};">
                                        ${escapeHtml(s.verdict.replace(/_/g, " "))}
                                    </td>
                                    <td style="font-family:var(--font-mono);">${s.passedTests} / ${s.totalTests}</td>
                                    <td style="font-family:var(--font-mono);">${s.executionMs} ms</td>
                                    <td>${escapeHtml(s.submittedAt)}</td>
                                </tr>
                            `).join("")}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

// ==================== 9. 30-DAY TIMETABLE MODAL ====================
async function openTimetableModal() {
    const modal = document.getElementById("timetableModal");
    const body = document.getElementById("timetableModalBody");
    modal.classList.remove("hidden");
    body.innerHTML = `<div class="muted-text">Loading 30-day timetable...</div>`;

    try {
        const data = await api("/api/timetable");
        renderTimetableBody(data);
    } catch (e) {
        body.innerHTML = `<div class="error-box">${escapeHtml(e.message)}</div>`;
    }
}

function renderTimetableBody(data) {
    const body = document.getElementById("timetableModalBody");
    body.innerHTML = `
        <div class="timetable-controls">
            <div>
                <div style="font-weight:600;">Plan Start Date: <span style="color:var(--accent-primary); font-family:var(--font-mono);">${escapeHtml(data.startDate)}</span></div>
                <div class="muted-text" style="font-size:12px;">
                    Course Target Finish (Day 26): <strong>${escapeHtml(data.targetFinishDate)}</strong> &bull;
                    Revision Ends (Day 30): <strong>${escapeHtml(data.revisionEndDate)}</strong>
                </div>
            </div>
            <div style="display:flex; align-items:center; gap:8px;">
                <input type="date" id="ttStartDateInput" class="input-control" style="min-width:150px;" value="${escapeHtml(data.startDate)}">
                <button class="btn btn-primary btn-sm" onclick="updateTimetableStartDate()">Update Start</button>
            </div>
        </div>

        ${(data.items || []).map(item => `
            <div class="tt-row ${item.completed ? 'done' : (item.overdue ? 'overdue' : '')}">
                <div style="display:flex; align-items:flex-start; gap:12px; flex:1;">
                    <span class="tick-circle ${item.completed ? 'done' : 'pending'}" style="margin-top:3px;">&#10003;</span>
                    <div>
                        <div class="tt-day">${escapeHtml(item.dayRange)} &bull; Target: <span class="tt-deadline">${escapeHtml(item.targetDate)}</span>
                            ${item.overdue ? `<span class="status-pill status-IN_PROGRESS" style="margin-left:6px;">DUE</span>` : ""}
                        </div>
                        <div style="font-weight:600; font-size:14px; margin:2px 0; color:var(--text-primary);">${escapeHtml(item.title)}</div>
                        <div class="muted-text" style="font-size:12px;">${escapeHtml(item.subtitle)}</div>
                        <div class="chapter-meta-count" style="margin-top:4px;">Progress: ${item.completedCount} / ${item.totalCount}</div>
                    </div>
                </div>
                <div style="display:flex; gap:6px; flex-shrink:0;">
                    ${item.linkedChapterId
                        ? `<button class="btn btn-secondary btn-sm" onclick="closeModal('timetableModal'); navigate('chapter/${item.linkedChapterId}')">Chapter</button>`
                        : ""}
                    ${item.linkedContestId
                        ? `<button class="btn btn-primary btn-sm" onclick="closeModal('timetableModal'); navigate('contest/${item.linkedContestId}')">Contest</button>`
                        : ""}
                </div>
            </div>
        `).join("")}
    `;
}

async function updateTimetableStartDate() {
    const val = document.getElementById("ttStartDateInput")?.value;
    if (!val) return;
    try {
        const updated = await api("/api/timetable/start-date", {
            method: "POST",
            body: JSON.stringify({ startDate: val })
        });
        renderTimetableBody(updated);
        showToast("30-Day Timetable start date updated and saved to PostgreSQL!");
        // Refresh Home reminder banner if currently on Home
        if ((window.location.hash || "#home").startsWith("#home")) {
            await renderHome();
        }
    } catch (e) {
        showToast(e.message, "error");
    }
}

function closeModal(id) {
    document.getElementById(id)?.classList.add("hidden");
}

function closeModalIfOverlay(event, id) {
    if (event.target && event.target.id === id) closeModal(id);
}

// ==================== BOOTSTRAP ====================
window.addEventListener("hashchange", handleRoute);
window.addEventListener("DOMContentLoaded", async () => {
    await refreshTopProgress();
    await handleRoute();
});
