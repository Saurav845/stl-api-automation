const currentTestEl = document.getElementById("current-test");
const suiteNameEl = document.getElementById("suite-name");
const executionStatusEl = document.getElementById("execution-status");
const testsCountEl = document.getElementById("tests-count");
const passedCountEl = document.getElementById("passed-count");
const failedCountEl = document.getElementById("failed-count");
const skippedCountEl = document.getElementById("skipped-count");
const totalCountEl = document.getElementById("total-count");
const runningCountEl = document.getElementById("running-count");
const latestFailureEl = document.getElementById("latest-failure");
const livePillEl = document.getElementById("live-pill");
const fitbotEl = document.getElementById("fitbot");
const fitbotMoodEl = document.getElementById("fitbot-mood");
const fitbotMessageEl = document.getElementById("fitbot-message");
const progressSummaryEl = document.getElementById("progress-summary");
const progressPercentEl = document.getElementById("progress-percent");
const progressFillEl = document.getElementById("progress-fill");
const progressRingEl = document.getElementById("fitbot-ring");
const envBadgeEl = document.getElementById("env-badge");
const elapsedTimeEl = document.getElementById("elapsed-time");
const etaTimeEl = document.getElementById("eta-time");
const currentRuntimeEl = document.getElementById("current-runtime");
const averageDurationEl = document.getElementById("average-duration");
const slowestDurationEl = document.getElementById("slowest-duration");
const slowestNameEl = document.getElementById("slowest-name");
const currentEndpointEl = document.getElementById("current-endpoint");
const slowestEndpointDurationEl = document.getElementById("slowest-endpoint-duration");
const slowestEndpointNameEl = document.getElementById("slowest-endpoint-name");
const http2xxCountEl = document.getElementById("http-2xx-count");
const http4xxCountEl = document.getElementById("http-4xx-count");
const http5xxCountEl = document.getElementById("http-5xx-count");
const slaBreachCountEl = document.getElementById("sla-breach-count");
const activityStripEl = document.getElementById("activity-strip");
const healthScoreEl = document.getElementById("health-score");
const durationBarsEl = document.getElementById("duration-bars");
const sparklineSummaryEl = document.getElementById("sparkline-summary");
const hotspotsListEl = document.getElementById("hotspots-list");
const endpointHotspotsListEl = document.getElementById("endpoint-hotspots-list");
const fitbotSpeechEl = document.getElementById("fitbot-speech");
const latestSlaWarningEl = document.getElementById("latest-sla-warning");
const reportLinksEl = document.getElementById("report-links");
const tokenReportLinkEl = document.getElementById("token-report-link");
const tokenBugReportLinkEl = document.getElementById("token-bug-report-link");
const tabButtons = Array.from(document.querySelectorAll(".tab-button"));
const tabPanels = Array.from(document.querySelectorAll(".tab-panel"));

const body = document.body;
const statusClasses = ["idle", "running", "passed", "failed", "skipped", "finished"];

// Enhancement: tracks previous visual state so confetti fires only on transition
let _prevVisualState = null;
let _dashboardSettings = {
    voiceEnabled: false,
    voiceName: "FitBot",
    greetingUser: "",
    preferredReport: "custom-html"
};
let _lastSpokenText = "";

const moods = {
    IDLE: {
        badge: "Idle",
        mood: "Calm and ready",
        message: "Standing by for your next API test run.",
        speech: "Ready when you are. I’ll watch the suite in real time."
    },
    RUNNING: {
        badge: "Running",
        mood: "Focused and working",
        message: "Fitbot is tracking live execution with a steady pulse and focused glow.",
        speech: "I’m watching the run live. Performance looks active."
    },
    PASSED: {
        badge: "Passed",
        mood: "Cheerful victory mode",
        message: "That test landed cleanly. Fitbot is celebrating with a bright happy bounce.",
        speech: "Nice one. That test finished cleanly."
    },
    FAILED: {
        badge: "Failed",
        mood: "Concerned and alert",
        message: "A failure just appeared. Fitbot is slowing down and surfacing the latest issue.",
        speech: "I found a failure. Check the latest message and hotspots."
    },
    SKIPPED: {
        badge: "Skipped",
        mood: "Neutral and thoughtful",
        message: "This test was skipped, so Fitbot is staying calm and observant.",
        speech: "This one was skipped. I’m keeping the run steady."
    },
    FINISHED_ALL_PASS: {
        badge: "Complete",
        mood: "Suite complete and proud",
        message: "All tracked tests passed. Fitbot is finishing on a bright celebratory note.",
        speech: "Mission complete. Everything I tracked passed."
    },
    FINISHED_WITH_FAILURES: {
        badge: "Complete",
        mood: "Suite complete with caution",
        message: "Execution has finished with failures. Fitbot is calm, collected, and ready for triage.",
        speech: "Run complete with issues. Let’s inspect the hotspots next."
    }
};

function resolveVisualState(snapshot) {
    const status = snapshot.status || "IDLE";
    if (status === "FINISHED") {
        return snapshot.failedCount > 0 ? "FINISHED_WITH_FAILURES" : "FINISHED_ALL_PASS";
    }
    return status;
}

function formatDuration(ms) {
    const value = Number(ms || 0);
    if (value < 1000) return `${value} ms`;
    if (value < 60000) return `${(value / 1000).toFixed(value >= 10000 ? 0 : 1)} s`;
    const minutes = Math.floor(value / 60000);
    const seconds = Math.round((value % 60000) / 1000);
    return `${minutes}m ${seconds}s`;
}

function formatElapsed(ms) {
    const value = Number(ms || 0);
    if (value < 1000) return "Elapsed 0s";
    const seconds = Math.floor(value / 1000);
    if (seconds < 60) return `Elapsed ${seconds}s`;
    const minutes = Math.floor(seconds / 60);
    const remaining = seconds % 60;
    return `Elapsed ${minutes}m ${remaining}s`;
}

function formatEta(ms) {
    const value = Number(ms || 0);
    if (!value) return "ETA --";
    const seconds = Math.ceil(value / 1000);
    if (seconds < 60) return `ETA ${seconds}s`;
    const minutes = Math.floor(seconds / 60);
    const remaining = seconds % 60;
    return `ETA ${minutes}m ${remaining}s`;
}

function applyStatus(snapshot) {
    const status = snapshot.status || "IDLE";
    const visualState = resolveVisualState(snapshot);
    const state = moods[visualState] || moods.IDLE;

    executionStatusEl.textContent = status === "FINISHED" ? "SUITE COMPLETE" : status;
    livePillEl.textContent = state.badge;
    _fbUpdateText(fitbotMoodEl, state.mood);
    _fbUpdateText(fitbotMessageEl, state.message);
    _fbUpdateSpeech(resolveSpeech(snapshot, state));

    fitbotEl.classList.remove(...statusClasses);
    fitbotEl.classList.add(status.toLowerCase());

    body.className = "";
    if (visualState === "FINISHED_ALL_PASS") {
        body.classList.add("status-finished-passed");
    } else if (visualState === "FINISHED_WITH_FAILURES") {
        body.classList.add("status-finished-mixed");
    } else {
        body.classList.add(`status-${status.toLowerCase()}`);
    }

    // Enhancement: trigger confetti only when entering a pass state
    const _isPassState = visualState === "FINISHED_ALL_PASS" || visualState === "PASSED";
    if (_isPassState && _prevVisualState !== visualState) {
        _fbConfettiTrigger();
    } else if (!_isPassState) {
        _fbConfettiClear();
    }
    _prevVisualState = visualState;
}

function resolveSpeech(snapshot, state) {
    if (snapshot.status === "RUNNING" && snapshot.currentEndpoint) {
        return `Watching ${snapshot.currentEndpoint} in real time.`;
    }
    if ((snapshot.slaBreachCount ?? 0) > 0 && snapshot.latestSlaWarning) {
        return "I spotted an SLA breach. Check the warning and endpoint cards.";
    }
    if (snapshot.status === "FAILED" && snapshot.latestFailureMessage) {
        return "I found a failure. Check the latest message and hotspots.";
    }
    return state.speech;
}

function renderProgress(snapshot) {
    const totalTests = snapshot.totalTests ?? 0;
    const totalExecuted = snapshot.totalExecuted ?? 0;
    const percent = totalTests > 0 ? Math.min(100, Math.round((totalExecuted / totalTests) * 100)) : 0;

    progressSummaryEl.textContent = `${totalExecuted} / ${totalTests} tests`;
    progressPercentEl.textContent = `${percent}%`;
    progressFillEl.style.width = `${percent}%`;
    progressRingEl.style.setProperty("--fitbot-progress", `${Math.round((percent / 100) * 360)}deg`);
}

function renderActivityStrip(activities = []) {
    activityStripEl.innerHTML = "";
    if (!activities.length) {
        const pill = document.createElement("div");
        pill.className = "activity-pill";
        pill.innerHTML = `
            <div class="activity-pill-header">
                <span class="activity-status-dot status-running"></span>
                <span class="activity-pill-name">Waiting</span>
            </div>
            <span>No completed tests yet</span>
        `;
        activityStripEl.appendChild(pill);
        return;
    }

    activities.forEach((activity) => {
        const fullTestName = activity.testName || "Unknown test";
        const lastDotIndex = fullTestName.lastIndexOf(".");
        const className = lastDotIndex > 0 ? fullTestName.slice(0, lastDotIndex) : fullTestName;
        const statusClass = (activity.status || "").toLowerCase();
        const pill = document.createElement("div");
        pill.className = `activity-pill activity-${statusClass}`;
        pill.title = fullTestName;
        pill.setAttribute("aria-label", fullTestName);
        pill.innerHTML = `
            <div class="activity-pill-header">
                <span class="activity-status-dot status-${statusClass}"></span>
                <span class="activity-pill-name">${className}</span>
            </div>
            <span>${formatDuration(activity.durationMillis)}</span>
        `;
        activityStripEl.appendChild(pill);
    });
}

function renderDurations(durations = []) {
    durationBarsEl.innerHTML = "";
    if (!durations.length) {
        const placeholder = document.createElement("div");
        placeholder.className = "hotspot-empty";
        placeholder.textContent = "No duration data yet.";
        durationBarsEl.appendChild(placeholder);
        sparklineSummaryEl.textContent = "Recent durations";
        return;
    }

    const max = Math.max(...durations, 1);
    const avg = Math.round(durations.reduce((sum, value) => sum + value, 0) / durations.length);
    sparklineSummaryEl.textContent = `Recent durations · avg ${formatDuration(avg)}`;

    durations.forEach((duration) => {
        const bar = document.createElement("div");
        bar.className = "duration-bar";
        bar.style.height = `${Math.max(16, Math.round((duration / max) * 76))}px`;
        bar.title = formatDuration(duration);
        durationBarsEl.appendChild(bar);
    });
}

function renderHotspots(hotspots = []) {
    renderChipList(hotspotsListEl, hotspots, "No hotspots yet.");
}

function renderEndpointHotspots(hotspots = []) {
    renderChipList(endpointHotspotsListEl, hotspots, "No endpoints yet.");
}

function renderChipList(container, items, emptyText) {
    container.innerHTML = "";
    if (!items.length) {
        const empty = document.createElement("span");
        empty.className = "hotspot-empty";
        empty.textContent = emptyText;
        container.appendChild(empty);
        return;
    }

    items.forEach((hotspot) => {
        const chip = document.createElement("span");
        chip.className = "hotspot-chip";
        chip.textContent = hotspot;
        container.appendChild(chip);
    });
}

function render(snapshot) {
    suiteNameEl.textContent = snapshot.suiteName || "JUnit Test Run";
    currentTestEl.textContent = snapshot.currentTest || "Waiting for tests...";
    envBadgeEl.textContent = snapshot.environment || "DEV";
    testsCountEl.textContent = snapshot.totalTests ?? 0;
    passedCountEl.textContent = snapshot.passedCount ?? 0;
    failedCountEl.textContent = snapshot.failedCount ?? 0;
    skippedCountEl.textContent = snapshot.skippedCount ?? 0;
    totalCountEl.textContent = snapshot.totalExecuted ?? 0;
    runningCountEl.textContent = snapshot.runningCount ?? 0;
    latestFailureEl.textContent = snapshot.latestFailureMessage || "No failures so far.";
    elapsedTimeEl.textContent = formatElapsed(snapshot.elapsedMillis);
    etaTimeEl.textContent = formatEta(snapshot.estimatedRemainingMillis);
    currentRuntimeEl.textContent = formatDuration(snapshot.currentTestDurationMillis);
    averageDurationEl.textContent = formatDuration(snapshot.averageDurationMillis);
    slowestDurationEl.textContent = formatDuration(snapshot.slowestTestDurationMillis);
    slowestNameEl.textContent = snapshot.slowestTestName || "No completed tests";
    currentEndpointEl.textContent = snapshot.currentEndpoint || "Waiting for API calls...";
    slowestEndpointDurationEl.textContent = formatDuration(snapshot.slowestEndpointDurationMillis);
    slowestEndpointNameEl.textContent = snapshot.slowestEndpointName || "No API calls yet";
    http2xxCountEl.textContent = snapshot.http2xxCount ?? 0;
    http4xxCountEl.textContent = snapshot.http4xxCount ?? 0;
    http5xxCountEl.textContent = snapshot.http5xxCount ?? 0;
    slaBreachCountEl.textContent = snapshot.slaBreachCount ?? 0;
    latestSlaWarningEl.textContent = snapshot.latestSlaWarning || "No SLA breaches so far.";
    healthScoreEl.textContent = `Health ${snapshot.suiteHealthScore ?? 100}`;

    renderProgress(snapshot);
    renderActivityStrip(snapshot.recentActivities || []);
    renderDurations(snapshot.recentDurations || []);
    renderHotspots(snapshot.failureHotspots || []);
    renderEndpointHotspots(snapshot.endpointHotspots || []);
    renderReportLinks(snapshot);
    applyStatus(snapshot);
}

function renderReportLinks(snapshot) {
    const reportUrl = snapshot.reportUrl || "";
    const bugReportUrl = snapshot.bugReportUrl || "";
    const hasLinks = Boolean(reportUrl || bugReportUrl);
    reportLinksEl.hidden = !hasLinks;
    if (reportUrl) {
        tokenReportLinkEl.href = reportUrl;
        tokenReportLinkEl.hidden = false;
    } else {
        tokenReportLinkEl.hidden = true;
    }
    if (bugReportUrl) {
        tokenBugReportLinkEl.href = bugReportUrl;
        tokenBugReportLinkEl.hidden = false;
    } else {
        tokenBugReportLinkEl.hidden = true;
    }
}

function activateTab(tabName) {
    tabButtons.forEach((button) => {
        button.classList.toggle("active", button.dataset.tab === tabName);
    });
    tabPanels.forEach((panel) => {
        panel.classList.toggle("active", panel.dataset.panel === tabName);
    });
}

function connect() {
    const source = new EventSource("/events");
    source.onmessage = (event) => {
        try {
            render(JSON.parse(event.data));
        } catch (error) {
            console.error("Failed to parse dashboard event", error);
        }
    };
    source.onerror = () => {
        source.close();
        setTimeout(connect, 1500);
    };
}

tabButtons.forEach((button) => {
    button.addEventListener("click", () => activateTab(button.dataset.tab));
});

/* ================================================================
   FITBOT ENHANCEMENT HELPERS
   Non-breaking additions — no existing logic is modified here.
   ================================================================ */

// --- Speech bubble smooth fade-swap ---
let _fbSpeechTimer = null;
function _fbUpdateSpeech(text) {
    if (fitbotSpeechEl.textContent === text) return;
    fitbotSpeechEl.classList.add("speech-updating");
    clearTimeout(_fbSpeechTimer);
    _fbSpeechTimer = setTimeout(() => {
        fitbotSpeechEl.textContent = text;
        fitbotSpeechEl.classList.remove("speech-updating");
        _fbSpeak(text);
    }, 215);
}

function _fbSpeak(text) {
    if (!_dashboardSettings.voiceEnabled || !("speechSynthesis" in window) || !text || text === _lastSpokenText) {
        return;
    }
    _lastSpokenText = text;
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.rate = 1;
    utterance.pitch = 1;
    const voices = window.speechSynthesis.getVoices();
    const preferredVoice = voices.find((voice) =>
        voice.name.toLowerCase().includes((_dashboardSettings.voiceName || "").toLowerCase()));
    if (preferredVoice) {
        utterance.voice = preferredVoice;
    }
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(utterance);
}

// --- Mood / message text fade-swap ---
const _fbTextTimers = new WeakMap();
function _fbUpdateText(el, text) {
    if (!el || el.textContent === text) return;
    el.classList.add("text-fade");
    clearTimeout(_fbTextTimers.get(el));
    _fbTextTimers.set(el, setTimeout(() => {
        el.textContent = text;
        el.classList.remove("text-fade");
    }, 180));
}

// --- Confetti burst on PASS state ---
let _fbConfettiEl = null;
const _FB_COLORS = [
    "#2fd39b", "#4abfff", "#ffb85e", "#ff7c86",
    "#a78bfa", "#7ff3ff", "#fbbf24", "#6ee7b7"
];

function _fbConfettiTrigger() {
    const stage = document.querySelector(".fitbot-stage");
    if (!stage) return;
    _fbConfettiClear();

    _fbConfettiEl = document.createElement("div");
    _fbConfettiEl.className = "fitbot-confetti";
    stage.appendChild(_fbConfettiEl);

    for (let i = 0; i < 28; i++) {
        const d = document.createElement("div");
        d.className = "fitbot-confetti-dot";
        const size = 5 + Math.random() * 8;
        const isSquare = Math.random() > 0.45;
        d.style.cssText = [
            `left:${8 + Math.random() * 84}%`,
            `top:${4 + Math.random() * 38}%`,
            `width:${size}px`,
            `height:${size}px`,
            `background:${_FB_COLORS[Math.floor(Math.random() * _FB_COLORS.length)]}`,
            `border-radius:${isSquare ? "3px" : "50%"}`,
            `animation-delay:${(Math.random() * 0.85).toFixed(2)}s`,
            `animation-duration:${(1.6 + Math.random() * 0.9).toFixed(2)}s`
        ].join(";");
        _fbConfettiEl.appendChild(d);
    }

    // Auto-clean after animation completes
    setTimeout(_fbConfettiClear, 3800);
}

function _fbConfettiClear() {
    if (_fbConfettiEl) {
        _fbConfettiEl.remove();
        _fbConfettiEl = null;
    }
}

/* ================================================================ */

render({
    suiteName: "JUnit Test Run",
    currentTest: "Waiting for tests...",
    environment: "DEV",
    currentEndpoint: "Waiting for API calls...",
    totalTests: 0,
    passedCount: 0,
    failedCount: 0,
    skippedCount: 0,
    totalExecuted: 0,
    runningCount: 0,
    http2xxCount: 0,
    http4xxCount: 0,
    http5xxCount: 0,
    slaBreachCount: 0,
    elapsedMillis: 0,
    estimatedRemainingMillis: 0,
    currentTestDurationMillis: 0,
    averageDurationMillis: 0,
    slowestTestName: "No completed tests",
    slowestTestDurationMillis: 0,
    slowestEndpointName: "No API calls yet",
    slowestEndpointDurationMillis: 0,
    suiteHealthScore: 100,
    recentActivities: [],
    recentDurations: [],
    failureHotspots: [],
    endpointHotspots: [],
    latestSlaWarning: "",
    latestFailureMessage: "",
    status: "IDLE"
});
activateTab("overview");
fetch("/settings")
    .then((response) => response.json())
    .then((settings) => {
        _dashboardSettings = { ..._dashboardSettings, ...settings };
        if (_dashboardSettings.greetingUser) {
            _fbUpdateSpeech(`Hi ${_dashboardSettings.greetingUser}. FitBot is ready to watch the run.`);
        }
    })
    .catch(() => {});
connect();
