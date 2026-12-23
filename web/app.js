/* Savoir Web PWA — Application autonome (hors-ligne, sans dépendance externe) */
(() => {
  "use strict";

  const STORAGE_KEY = "savoir_web_state_v1";
  const DATA = window.SAVOIR_DATA;
  const CLOUD = window.SAVOIR_CLOUD || null;
  const PASS_THRESHOLD = 60;
  let cloudState = CLOUD
    ? CLOUD.getState()
    : {
        configured: false,
        initializing: false,
        connected: false,
        error: "",
        user: null,
        isAdmin: false,
        remoteProfile: null,
        invitations: [],
        activities: [],
        adminUsers: [],
        quizResultsCount: 0,
        configSource: "none"
      };
  let hydratedUid = null;

  // ---------- Utilitaires ----------
  function escapeHtml(value) {
    return String(value ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function safeHttpUrl(url) {
    try {
      const parsed = new URL(String(url || ""));
      return parsed.protocol === "https:" || parsed.protocol === "http:" ? parsed.href : "";
    } catch {
      return "";
    }
  }

  function formatDate(ts) {
    if (!ts) return "—";
    try {
      return new Intl.DateTimeFormat("fr-FR", {
        day: "2-digit",
        month: "long",
        year: "numeric"
      }).format(new Date(ts));
    } catch {
      return new Date(ts).toLocaleDateString("fr-FR");
    }
  }

  function formatTimer(seconds) {
    const s = Math.max(0, Math.floor(seconds));
    const m = Math.floor(s / 60);
    const r = s % 60;
    return `${String(m).padStart(2, "0")}:${String(r).padStart(2, "0")}`;
  }

  function generateStudyCode() {
    const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    let code = "ETUD-";
    for (let i = 0; i < 5; i += 1) {
      code += alphabet[Math.floor(Math.random() * alphabet.length)];
    }
    return code;
  }

  function normalizeRoomCode(raw) {
    return String(raw || "")
      .trim()
      .toUpperCase()
      .replace(/[^A-Z0-9-]/g, "")
      .slice(0, 24);
  }

  function buildJitsiUrl(code) {
    const safe = normalizeRoomCode(code) || "ETUD-SAVOIR";
    return `https://meet.jit.si/Savoir-Etude-${safe}`;
  }

  function getDefaultState() {
    return {
      profile: {
        fullName: "",
        age: "",
        city: "",
        neighborhood: "",
        employmentStatus: "Étudiant(e)",
        profession: "",
        maritalStatus: "Célibataire",
        role: "Élève",
        itSpecialty: "Programmation",
        mathLevel: "Débutant",
        physicsLevel: "Débutant",
        privacyConsent: true,
        location: null
      },
      themeMode: "system",
      forceOffline: false,
      fontScale: 1,
      xp: 120,
      downloadedIds: DATA.courses.filter((c) => c.defaultDownloaded).map((c) => c.id),
      bookmarkedIds: DATA.courses.filter((c) => c.defaultBookmarked).map((c) => c.id),
      completedLessonIds: DATA.lessons.filter((l) => l.defaultCompleted).map((l) => l.id),
      quizAttempts: {},
      notesByLesson: {},
      invitations: []
    };
  }

  function loadState() {
    const fallback = getDefaultState();
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return fallback;
      const parsed = JSON.parse(raw);
      return {
        ...fallback,
        ...parsed,
        profile: { ...fallback.profile, ...(parsed.profile || {}) },
        downloadedIds: Array.isArray(parsed.downloadedIds) ? parsed.downloadedIds : fallback.downloadedIds,
        bookmarkedIds: Array.isArray(parsed.bookmarkedIds) ? parsed.bookmarkedIds : fallback.bookmarkedIds,
        completedLessonIds: Array.isArray(parsed.completedLessonIds) ? parsed.completedLessonIds : fallback.completedLessonIds,
        quizAttempts: parsed.quizAttempts && typeof parsed.quizAttempts === "object" ? parsed.quizAttempts : {},
        notesByLesson: parsed.notesByLesson && typeof parsed.notesByLesson === "object" ? parsed.notesByLesson : {},
        invitations: Array.isArray(parsed.invitations) ? parsed.invitations : []
      };
    } catch {
      return fallback;
    }
  }

  let state = loadState();

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      showToast("Stockage local plein : exportez vos données.");
    }
  }

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", state.themeMode || "system");
  }

  // ---------- État de navigation éphémère ----------
  const ui = {
    tab: "home", // home | courses | invites | offline
    view: "tab", // tab | course | lesson | quiz | certificate
    selectedCourseId: null,
    selectedLessonId: null,
    search: "",
    category: "Tout",
    subSection: "Tout",
    level: "Tout",
    format: "Tout",
    onlyBookmarks: false,
    online: navigator.onLine,
    localMediaUrl: null,
    localMediaName: "",
    localMediaType: "",
    quiz: null, // { courseId, mode, questions, index, answers, finished, remainingSec, result }
    joinCodeInput: ""
  };

  let quizTimerHandle = null;
  let toastHandle = null;

  function stopQuizTimer() {
    if (quizTimerHandle !== null) {
      clearInterval(quizTimerHandle);
      quizTimerHandle = null;
    }
  }

  function clearLocalMedia() {
    if (ui.localMediaUrl) {
      URL.revokeObjectURL(ui.localMediaUrl);
      ui.localMediaUrl = null;
      ui.localMediaName = "";
      ui.localMediaType = "";
    }
  }

  function isOfflineActive() {
    return state.forceOffline || !ui.online;
  }

  function showToast(message) {
    const el = document.getElementById("toast");
    if (!el) return;
    el.textContent = message;
    el.classList.add("show");
    if (toastHandle) clearTimeout(toastHandle);
    toastHandle = setTimeout(() => el.classList.remove("show"), 2800);
  }

  function getCourse(courseId) {
    return DATA.courses.find((c) => c.id === courseId) || null;
  }

  function getLessons(courseId) {
    return DATA.lessons
      .filter((l) => l.courseId === courseId)
      .sort((a, b) => a.orderIndex - b.orderIndex);
  }

  function getQuestions(courseId) {
    return DATA.questions.filter((q) => q.courseId === courseId);
  }

  function getCourseProgress(courseId) {
    const lessons = getLessons(courseId);
    if (!lessons.length) return { done: 0, total: 0, pct: 0 };
    const done = lessons.filter((l) => state.completedLessonIds.includes(l.id)).length;
    return { done, total: lessons.length, pct: Math.round((done / lessons.length) * 100) };
  }

  function getGlobalStats() {
    const totalLessons = DATA.lessons.length;
    const doneLessons = DATA.lessons.filter((l) => state.completedLessonIds.includes(l.id)).length;
    const progressPct = totalLessons ? Math.round((doneLessons / totalLessons) * 100) : 0;
    const offlineCount = state.downloadedIds.filter((id) => Boolean(getCourse(id))).length;
    return { totalLessons, doneLessons, progressPct, offlineCount };
  }

  function getBestAttempt(courseId) {
    const entry = state.quizAttempts[courseId];
    return entry && typeof entry === "object" ? entry : null;
  }

  function isCertificateUnlocked(courseId) {
    const prog = getCourseProgress(courseId);
    const attempt = getBestAttempt(courseId);
    return prog.pct === 100 || (attempt && attempt.bestScore >= PASS_THRESHOLD);
  }

  function copyText(text, okMsg = "Copié dans le presse-papiers.") {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(
        () => showToast(okMsg),
        () => fallbackCopy(text, okMsg)
      );
    } else {
      fallbackCopy(text, okMsg);
    }
  }

  function fallbackCopy(text, okMsg) {
    const area = document.createElement("textarea");
    area.value = text;
    area.setAttribute("readonly", "");
    area.style.position = "fixed";
    area.style.opacity = "0";
    document.body.appendChild(area);
    area.select();
    try {
      document.execCommand("copy");
      showToast(okMsg);
    } catch {
      showToast("Impossible de copier automatiquement.");
    }
    document.body.removeChild(area);
  }

  // ---------- Navigation ----------
  function goTab(tab) {
    stopQuizTimer();
    ui.tab = tab;
    ui.view = "tab";
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function openCourse(courseId) {
    stopQuizTimer();
    if (ui.selectedCourseId !== courseId) clearLocalMedia();
    ui.selectedCourseId = courseId;
    ui.selectedLessonId = null;
    ui.view = "course";
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function openLesson(courseId, lessonId) {
    stopQuizTimer();
    ui.selectedCourseId = courseId;
    ui.selectedLessonId = lessonId;
    ui.view = "lesson";
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function startQuiz(courseId, mode) {
    const questions = getQuestions(courseId);
    if (!questions.length) {
      showToast("Aucune question disponible pour ce cours.");
      return;
    }
    const existing = getBestAttempt(courseId);
    if (mode === "exam" && existing && existing.examPassed) {
      showToast("Examen déjà validé : utilisez le mode Entraînement.");
      return;
    }
    stopQuizTimer();
    ui.selectedCourseId = courseId;
    ui.quiz = {
      courseId,
      mode,
      questions,
      index: 0,
      answers: {},
      finished: false,
      remainingSec: mode === "exam" ? questions.length * 60 : 0,
      result: null
    };
    ui.view = "quiz";

    if (mode === "exam") {
      quizTimerHandle = setInterval(() => {
        if (!ui.quiz || ui.quiz.finished || ui.view !== "quiz") {
          stopQuizTimer();
          return;
        }
        ui.quiz.remainingSec -= 1;
        const timerEl = document.getElementById("exam-timer");
        if (timerEl) timerEl.textContent = formatTimer(ui.quiz.remainingSec);
        if (ui.quiz.remainingSec <= 0) {
          finishQuiz(true);
        }
      }, 1000);
    }

    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function finishQuiz(autoSubmitted = false) {
    if (!ui.quiz || ui.quiz.finished) return;
    stopQuizTimer();
    const q = ui.quiz;
    let correctCount = 0;
    q.questions.forEach((item, idx) => {
      if (q.answers[idx] === item.correctIndex) correctCount += 1;
    });
    const score = Math.round((correctCount / q.questions.length) * 100);
    const passed = score >= PASS_THRESHOLD;
    const prev = getBestAttempt(q.courseId) || { bestScore: 0, attempts: 0, examPassed: false, lastMode: q.mode, lastDate: Date.now() };
    const bonusXp = q.mode === "exam" && passed && !prev.examPassed ? 50 : 0;
    const practiceXp = correctCount * 10;

    state.xp += practiceXp + bonusXp;
    state.quizAttempts[q.courseId] = {
      bestScore: Math.max(prev.bestScore || 0, score),
      lastScore: score,
      attempts: (prev.attempts || 0) + 1,
      examPassed: Boolean(prev.examPassed || (q.mode === "exam" && passed)),
      lastMode: q.mode,
      lastDate: Date.now()
    };
    saveState();

    if (CLOUD && cloudState.user) {
      const courseObj = getCourse(q.courseId);
      CLOUD.pushQuizResult(
        q.courseId,
        courseObj ? courseObj.title : q.courseId,
        correctCount,
        q.questions.length,
        score,
        practiceXp + bonusXp,
        q.mode === "exam"
      ).catch(() => {});
    }

    q.finished = true;
    q.result = { correctCount, total: q.questions.length, score, passed, xpEarned: practiceXp + bonusXp, autoSubmitted };
    if (autoSubmitted) {
      showToast("Temps écoulé : examen envoyé automatiquement.");
    }
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function openCertificate(courseId) {
    stopQuizTimer();
    ui.selectedCourseId = courseId;
    ui.view = "certificate";
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  // ---------- Rendu Navigation ----------
  function getCombinedInvitations() {
    const map = new Map();
    for (const inv of cloudState.invitations || []) {
      map.set(inv.code || inv.id, inv);
    }
    for (const inv of state.invitations || []) {
      const key = inv.code || inv.id;
      if (!map.has(key)) map.set(key, inv);
    }
    return Array.from(map.values()).sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  }

  function renderNavigation() {
    const sidebar = document.getElementById("sidebar");
    const bottom = document.getElementById("bottom-nav");
    const offlineCount = getGlobalStats().offlineCount;
    const totalInvites = getCombinedInvitations().length;
    const items = [
      { id: "home", label: "Accueil", icon: "🏠" },
      { id: "courses", label: "Catalogue", icon: "📚" },
      { id: "invites", label: "Amis & Visio", icon: "👥", badge: totalInvites || null },
      { id: "offline", label: "Hors-ligne & Profil", icon: "⚙️", shortLabel: "Profil", badge: offlineCount || null }
    ];
    if (cloudState.isAdmin) {
      items.push({ id: "admin", label: "Admin", icon: "🛡️", badge: cloudState.adminUsers.length || null });
    }

    if (sidebar) {
      const displayName = (cloudState.user && cloudState.user.displayName) || state.profile.fullName.trim() || "Apprenant Savoir";
      sidebar.innerHTML = `
        <div class="brand">
          <img src="./assets/ic_savoir_foreground.jpg" alt="Logo Savoir" />
          <div>
            <div class="brand-title">Savoir</div>
            <div class="brand-sub">Web PWA · ${cloudState.user ? "Cloud actif" : "Hors-ligne"}</div>
          </div>
        </div>
        ${items
          .map(
            (item) => `
          <button class="nav-btn ${ui.tab === item.id ? "active" : ""}" data-action="nav" data-tab="${item.id}" type="button">
            <span aria-hidden="true">${item.icon}</span>
            <span>${escapeHtml(item.label)}</span>
            ${item.badge ? `<span class="nav-badge">${item.badge}</span>` : ""}
          </button>`
          )
          .join("")}
        <div class="sidebar-footer">
          <div><strong>${escapeHtml(displayName)}</strong></div>
          <div>${escapeHtml(cloudState.isAdmin ? "Administrateur" : state.profile.role)} · ${state.xp} XP</div>
          <div class="row" style="margin-top:6px; gap:6px;">
            <span class="badge ${isOfflineActive() ? "secondary" : "success"}">
              ${isOfflineActive() ? "Hors-ligne" : "En ligne"}
            </span>
            ${cloudState.user ? `<span class="badge">☁️ Sync</span>` : ""}
          </div>
        </div>
      `;
    }

    if (bottom) {
      bottom.innerHTML = items
        .map(
          (item) => `
        <button class="${ui.tab === item.id ? "active" : ""}" data-action="nav" data-tab="${item.id}" type="button" aria-label="${escapeHtml(item.label)}">
          <span class="ico" aria-hidden="true">${item.icon}</span>
          <span>${escapeHtml(item.shortLabel || item.label)}</span>
        </button>`
        )
        .join("");
    }
  }

  // ---------- Composants ----------
  function renderCourseCard(course) {
    const cover = DATA.covers[course.coverKey] || DATA.covers.tech;
    const prog = getCourseProgress(course.id);
    const isDownloaded = state.downloadedIds.includes(course.id);
    const isBookmarked = state.bookmarkedIds.includes(course.id);
    const attempt = getBestAttempt(course.id);

    return `
      <article class="course-card">
        <img class="course-cover" src="${cover}" alt="${escapeHtml(course.title)}" loading="lazy" />
        <div class="course-body">
          <div class="row-between">
            <span class="badge">${escapeHtml(course.category)}</span>
            <span class="badge neutral">${escapeHtml(course.level)}</span>
          </div>
          <h3>${escapeHtml(course.title)}</h3>
          <p style="margin:0; font-size:0.86rem; color:var(--muted);">${escapeHtml(course.subtitle)}</p>
          <div class="course-meta">
            ${escapeHtml(course.subSection)} · ${course.durationMinutes} min · ${course.format === "video" ? "Vidéo" : "Audio groupé"} · ${course.sizeMb} Mo
          </div>
          <div class="row" style="gap:6px;">
            ${isDownloaded ? `<span class="badge success">Hors-ligne</span>` : ""}
            ${attempt ? `<span class="badge secondary">Meilleur : ${attempt.bestScore}%</span>` : ""}
            ${attempt && attempt.examPassed ? `<span class="badge success">Validé</span>` : ""}
          </div>
          <div style="margin-top:auto;">
            <div class="row-between" style="font-size:0.78rem; color:var(--muted); margin-bottom:4px;">
              <span>Progression</span>
              <span>${prog.done}/${prog.total} leçons (${prog.pct}%)</span>
            </div>
            <div class="progress"><div style="width:${prog.pct}%"></div></div>
            <div class="row" style="margin-top:12px;">
              <button class="btn sm" style="flex:1;" data-action="open-course" data-course-id="${course.id}" type="button">
                ${prog.done > 0 ? "Continuer" : "Ouvrir"}
              </button>
              <button class="btn sm outline" data-action="toggle-bookmark" data-course-id="${course.id}" type="button" aria-label="Favori" title="Favori">
                ${isBookmarked ? "★" : "☆"}
              </button>
              <button class="btn sm outline" data-action="toggle-offline" data-course-id="${course.id}" type="button" aria-label="Hors-ligne" title="Enregistrer hors-ligne">
                ${isDownloaded ? "✓" : "↓"}
              </button>
            </div>
          </div>
        </div>
      </article>
    `;
  }

  // ---------- Vues principales ----------
  function renderHome() {
    const stats = getGlobalStats();
    const userName = state.profile.fullName.trim();
    const resumeCourses = DATA.courses
      .filter((c) => {
        const p = getCourseProgress(c.id);
        return p.done > 0 && p.pct < 100;
      })
      .slice(0, 3);
    const featured = resumeCourses.length ? resumeCourses : DATA.courses.slice(0, 3);

    return `
      ${isOfflineActive() ? `<div class="notice" style="margin-bottom:16px;"><span>📡</span><div><strong>Mode hors-ligne actif.</strong> Tous vos cours enregistrés, notes et quiz restent accessibles localement.</div></div>` : ""}
      <section class="hero">
        <div>
          <span class="badge" style="background:rgba(255,255,255,0.2); color:#fff; margin-bottom:8px;">Plateforme éducative multiplateforme</span>
          <h1>Bonjour${userName ? `, ${escapeHtml(userName)}` : " sur Savoir"}</h1>
          <p>Formations en informatique (pentesting, programmation, hacking éthique), mathématiques et physique par niveau — accessibles sur Android, iPhone et ordinateur.</p>
          <div class="row">
            <button class="btn secondary" data-action="nav" data-tab="courses" type="button">Explorer le catalogue (${DATA.courses.length})</button>
            <button class="btn ghost" style="background:rgba(255,255,255,0.16); color:#fff;" data-action="nav" data-tab="invites" type="button">Étudier avec des amis</button>
          </div>
        </div>
        <div class="hero-stats">
          <div class="hero-stat"><strong>${stats.progressPct}%</strong><span>Progression</span></div>
          <div class="hero-stat"><strong>${state.xp}</strong><span>Points XP</span></div>
          <div class="hero-stat"><strong>${stats.offlineCount}</strong><span>Hors-ligne</span></div>
        </div>
      </section>

      <section style="margin-bottom:22px;">
        <h2>Accès rapide par domaine</h2>
        <div class="grid">
          <button class="card" style="text-align:left; cursor:pointer;" data-action="quick-filter" data-category="Informatique" type="button">
            <div class="row-between"><strong>💻 Informatique</strong><span class="badge">5 cours</span></div>
            <p class="course-meta" style="margin:6px 0 0;">Pentesting, Kotlin & Android, Hacking éthique, IA/Algo, Linux & Réseaux.</p>
          </button>
          <button class="card" style="text-align:left; cursor:pointer;" data-action="quick-filter" data-category="Mathématiques" type="button">
            <div class="row-between"><strong>📐 Mathématiques</strong><span class="badge">3 niveaux</span></div>
            <p class="course-meta" style="margin:6px 0 0;">Analyse (Débutant), Algèbre & Probabilités (Intermédiaire), Équations diff. (Avancé).</p>
          </button>
          <button class="card" style="text-align:left; cursor:pointer;" data-action="quick-filter" data-category="Physique" type="button">
            <div class="row-between"><strong>⚛️ Physique</strong><span class="badge">3 niveaux</span></div>
            <p class="course-meta" style="margin:6px 0 0;">Mécanique (Débutant), Thermodynamique (Intermédiaire), Électromagnétisme (Avancé).</p>
          </button>
        </div>
      </section>

      ${
        cloudState.activities && cloudState.activities.length
          ? `<section style="margin-bottom:22px;">
              <h2>📅 Activités programmées (${cloudState.activities.length})</h2>
              <div class="grid">
                ${cloudState.activities
                  .slice(0, 6)
                  .map((a) => {
                    const resUrl = safeHttpUrl(a.resourceUrl);
                    return `
                      <article class="card stack" style="gap:8px;">
                        <div class="row-between">
                          <span class="badge secondary">${escapeHtml(a.activityType.toUpperCase())}</span>
                          <span class="badge neutral">${escapeHtml(a.targetLevel)}</span>
                        </div>
                        <h3 style="margin:0;">${escapeHtml(a.title)}</h3>
                        <div class="course-meta">${escapeHtml(a.subject)} · ${escapeHtml(a.dateLabel)} · ${a.durationMinutes} min</div>
                        <p style="margin:0; font-size:0.88rem;">${escapeHtml(a.description)}</p>
                        ${resUrl ? `<a class="btn sm outline" href="${resUrl}" target="_blank" rel="noopener noreferrer">↗ Ouvrir la ressource</a>` : ""}
                      </article>
                    `;
                  })
                  .join("")}
              </div>
            </section>`
          : ""
      }

      <section>
        <div class="row-between" style="margin-bottom:10px;">
          <h2 style="margin:0;">${resumeCourses.length ? "Reprendre vos cours" : "Cours recommandés"}</h2>
          <button class="btn sm outline" data-action="nav" data-tab="courses" type="button">Tout voir</button>
        </div>
        <div class="grid">${featured.map(renderCourseCard).join("")}</div>
      </section>
    `;
  }

  function renderCourses() {
    const categories = ["Tout", "Informatique", "Mathématiques", "Physique"];
    const itSections = ["Tout", "Pentesting", "Programmation", "Hacking éthique", "Autres"];
    const levels = ["Tout", "Débutant", "Intermédiaire", "Avancé"];
    const formats = [
      { id: "Tout", label: "Tous formats" },
      { id: "video", label: "Vidéo" },
      { id: "audio_group", label: "Audio groupé" }
    ];

    const query = ui.search.trim().toLowerCase();
    const filtered = DATA.courses.filter((c) => {
      if (ui.category !== "Tout" && c.category !== ui.category) return false;
      if (ui.category === "Informatique" && ui.subSection !== "Tout" && c.subSection !== ui.subSection) return false;
      if (ui.level !== "Tout" && c.level !== ui.level) return false;
      if (ui.format !== "Tout" && c.format !== ui.format) return false;
      if (ui.onlyBookmarks && !state.bookmarkedIds.includes(c.id)) return false;
      if (query) {
        const hay = `${c.title} ${c.subtitle} ${c.category} ${c.subSection} ${c.instructor}`.toLowerCase();
        if (!hay.includes(query)) return false;
      }
      return true;
    });

    return `
      <h1>Catalogue de cours</h1>
      <p class="subtitle">${DATA.courses.length} cours · ${DATA.lessons.length} leçons · ${DATA.questions.length} questions de quiz disponibles hors-ligne.</p>

      <div class="card" style="margin-bottom:18px;">
        <div class="row" style="margin-bottom:12px;">
          <input id="course-search" type="text" placeholder="Rechercher un cours, un thème, un professeur..." value="${escapeHtml(ui.search)}" aria-label="Rechercher un cours" style="flex:1; min-width:220px;" />
          <button class="chip ${ui.onlyBookmarks ? "active" : ""}" data-action="toggle-filter-bookmarks" type="button">★ Favoris</button>
        </div>

        <div class="chip-row">
          ${categories
            .map((cat) => `<button class="chip ${ui.category === cat ? "active" : ""}" data-action="set-filter" data-key="category" data-value="${escapeHtml(cat)}" type="button">${escapeHtml(cat)}</button>`)
            .join("")}
        </div>

        ${
          ui.category === "Informatique"
            ? `<div class="chip-row">
                ${itSections
                  .map((s) => `<button class="chip ${ui.subSection === s ? "active" : ""}" data-action="set-filter" data-key="subSection" data-value="${escapeHtml(s)}" type="button">${escapeHtml(s)}</button>`)
                  .join("")}
              </div>`
            : ""
        }

        <div class="chip-row" style="margin-bottom:0;">
          ${levels
            .map((lv) => `<button class="chip ${ui.level === lv ? "active" : ""}" data-action="set-filter" data-key="level" data-value="${escapeHtml(lv)}" type="button">${escapeHtml(lv)}</button>`)
            .join("")}
          ${formats
            .map((f) => `<button class="chip ${ui.format === f.id ? "active" : ""}" data-action="set-filter" data-key="format" data-value="${f.id}" type="button">${escapeHtml(f.label)}</button>`)
            .join("")}
        </div>
      </div>

      ${
        filtered.length
          ? `<div class="grid">${filtered.map(renderCourseCard).join("")}</div>`
          : `<div class="card" style="text-align:center; padding:32px;">
              <h3>Aucun cours trouvé</h3>
              <p class="subtitle">Modifiez votre recherche ou réinitialisez les filtres.</p>
              <button class="btn outline" data-action="reset-filters" type="button">Réinitialiser les filtres</button>
            </div>`
      }
    `;
  }

  function renderCourseDetail() {
    const course = getCourse(ui.selectedCourseId);
    if (!course) {
      ui.view = "tab";
      return renderCourses();
    }
    const cover = DATA.covers[course.coverKey] || DATA.covers.tech;
    const lessons = getLessons(course.id);
    const prog = getCourseProgress(course.id);
    const isDownloaded = state.downloadedIds.includes(course.id);
    const isBookmarked = state.bookmarkedIds.includes(course.id);
    const attempt = getBestAttempt(course.id);
    const unlockedCert = isCertificateUnlocked(course.id);
    const externalUrl = safeHttpUrl(course.mediaUrl);

    return `
      <div class="row-between" style="margin-bottom:14px;">
        <button class="btn sm outline" data-action="back-to-tab" type="button">← Retour</button>
        <div class="row">
          <button class="btn sm outline" data-action="toggle-bookmark" data-course-id="${course.id}" type="button">${isBookmarked ? "★ Favori" : "☆ Ajouter aux favoris"}</button>
          <button class="btn sm ${isDownloaded ? "ghost" : ""}" data-action="toggle-offline" data-course-id="${course.id}" type="button">${isDownloaded ? "✓ Enregistré hors-ligne" : "↓ Sauver hors-ligne"}</button>
        </div>
      </div>

      <article class="card" style="padding:0; overflow:hidden; margin-bottom:18px;">
        <img src="${cover}" alt="${escapeHtml(course.title)}" style="width:100%; height:220px; object-fit:cover; display:block;" />
        <div style="padding:20px;">
          <div class="row" style="margin-bottom:8px;">
            <span class="badge">${escapeHtml(course.category)}</span>
            <span class="badge secondary">${escapeHtml(course.subSection)}</span>
            <span class="badge neutral">${escapeHtml(course.level)}</span>
            <span class="badge neutral">${course.durationMinutes} min · ${course.sizeMb} Mo</span>
          </div>
          <h1>${escapeHtml(course.title)}</h1>
          <p class="subtitle">${escapeHtml(course.instructor)} · Note ${course.rating}/5</p>
          <p>${escapeHtml(course.description)}</p>
          <div class="row-between" style="font-size:0.84rem; color:var(--muted); margin-bottom:6px;">
            <span>Progression du cours</span>
            <strong>${prog.done}/${prog.total} leçons (${prog.pct}%)</strong>
          </div>
          <div class="progress" style="margin-bottom:16px;"><div style="width:${prog.pct}%"></div></div>

          <div class="row">
            <button class="btn" data-action="start-quiz" data-course-id="${course.id}" data-mode="practice" type="button">🧠 Lancer le quiz</button>
            <button class="btn secondary" data-action="start-quiz" data-course-id="${course.id}" data-mode="exam" type="button" ${attempt && attempt.examPassed ? "disabled" : ""}>
              ${attempt && attempt.examPassed ? "✓ Examen validé" : "⏱️ Examen chronométré"}
            </button>
            ${
              unlockedCert
                ? `<button class="btn outline" data-action="open-certificate" data-course-id="${course.id}" type="button">🏆 Attestation PDF</button>`
                : ""
            }
            ${
              externalUrl
                ? `<a class="btn outline" href="${externalUrl}" target="_blank" rel="noopener noreferrer">↗ Ressource externe</a>`
                : ""
            }
          </div>
          ${attempt ? `<p class="course-meta" style="margin:10px 0 0;">Meilleur score : <strong>${attempt.bestScore}%</strong> (${attempt.attempts} tentative${attempt.attempts > 1 ? "s" : ""})${attempt.examPassed ? " · Examen officiel réussi." : ""}</p>` : ""}
        </div>
      </article>

      <section class="card" style="margin-bottom:18px;">
        <h2>Support vidéo / audio local</h2>
        <p class="course-meta" style="margin-top:0;">Chargez un fichier vidéo ou audio depuis votre appareil pour le lire directement dans le navigateur, même sans connexion.</p>
        <input id="local-media-input" type="file" accept="video/*,audio/*" aria-label="Choisir une vidéo ou un fichier audio" />
        ${
          ui.localMediaUrl
            ? `<div style="margin-top:12px;">
                <div class="course-meta" style="margin-bottom:6px;">Lecture : <strong>${escapeHtml(ui.localMediaName)}</strong></div>
                ${
                  ui.localMediaType.startsWith("video/")
                    ? `<video controls src="${ui.localMediaUrl}" style="width:100%; border-radius:12px; max-height:360px; background:#000;"></video>`
                    : `<audio controls src="${ui.localMediaUrl}" style="width:100%;"></audio>`
                }
              </div>`
            : ""
        }
      </section>

      <section class="stack">
        <h2>Leçons du module (${lessons.length})</h2>
        ${lessons
          .map((lesson) => {
            const done = state.completedLessonIds.includes(lesson.id);
            const hasNote = Boolean((state.notesByLesson[lesson.id] || "").trim());
            return `
              <div class="card row-between">
                <div style="flex:1; min-width:220px;">
                  <div class="row" style="gap:6px; margin-bottom:4px;">
                    <span class="badge ${done ? "success" : "neutral"}">${done ? "✓ Terminée" : `Leçon ${lesson.orderIndex}`}</span>
                    <span class="badge neutral">${lesson.durationMinutes} min</span>
                    ${hasNote ? `<span class="badge secondary">📝 Note</span>` : ""}
                  </div>
                  <h3>${escapeHtml(lesson.title)}</h3>
                  <p class="course-meta" style="margin:0;">${escapeHtml(lesson.summary)}</p>
                </div>
                <div class="row">
                  <button class="btn sm outline" data-action="toggle-lesson" data-lesson-id="${lesson.id}" type="button">${done ? "Annuler" : "Marquer faite"}</button>
                  <button class="btn sm" data-action="open-lesson" data-course-id="${course.id}" data-lesson-id="${lesson.id}" type="button">Lire</button>
                </div>
              </div>
            `;
          })
          .join("")}
      </section>
    `;
  }

  function renderLessonReader() {
    const course = getCourse(ui.selectedCourseId);
    const lessons = course ? getLessons(course.id) : [];
    const lesson = lessons.find((l) => l.id === ui.selectedLessonId);
    if (!course || !lesson) {
      return renderCourseDetail();
    }

    const done = state.completedLessonIds.includes(lesson.id);
    const currentIndex = lessons.findIndex((l) => l.id === lesson.id);
    const nextLesson = lessons[currentIndex + 1] || null;
    const note = state.notesByLesson[lesson.id] || "";
    const fontPx = Math.round(16 * (state.fontScale || 1));

    let exampleHtml = "";
    if (lesson.exampleBlock) {
      if (lesson.kind === "code") {
        exampleHtml = `
          <div class="code-block">
            <div class="code-header">
              <span>${escapeHtml(lesson.exampleTitle || "Exemple de code")}</span>
              <button class="btn sm ghost" style="min-height:28px; padding:2px 10px; font-size:0.75rem;" data-action="copy-code" data-lesson-id="${lesson.id}" type="button">Copier</button>
            </div>
            <pre><code>${escapeHtml(lesson.exampleBlock)}</code></pre>
          </div>
        `;
      } else if (lesson.kind === "formula") {
        exampleHtml = `
          <div class="formula-block">
            <strong>${escapeHtml(lesson.exampleTitle || "Formule clé")}</strong>
            <div class="math">${escapeHtml(lesson.exampleBlock)}</div>
          </div>
        `;
      } else {
        exampleHtml = `
          <div class="card" style="background:var(--surface-low); box-shadow:none;">
            <strong style="font-size:0.84rem; color:var(--primary);">${escapeHtml(lesson.exampleTitle || "Illustration")}</strong>
            <p style="margin:6px 0 0;">${escapeHtml(lesson.exampleBlock)}</p>
          </div>
        `;
      }
    }

    return `
      <div class="row-between" style="margin-bottom:14px;">
        <button class="btn sm outline" data-action="open-course" data-course-id="${course.id}" type="button">← ${escapeHtml(course.title)}</button>
        <div class="row">
          <button class="btn sm outline" data-action="font-scale" data-delta="-0.1" type="button" aria-label="Réduire la police">A-</button>
          <button class="btn sm outline" data-action="font-scale" data-delta="0.1" type="button" aria-label="Agrandir la police">A+</button>
        </div>
      </div>

      <article class="card stack" style="margin-bottom:18px;">
        <div class="row">
          <span class="badge">Leçon ${lesson.orderIndex}/${lessons.length}</span>
          <span class="badge neutral">${lesson.durationMinutes} min</span>
          ${done ? `<span class="badge success">✓ Terminée</span>` : ""}
        </div>
        <h1>${escapeHtml(lesson.title)}</h1>
        <p class="subtitle" style="margin-bottom:0;">${escapeHtml(lesson.summary)}</p>

        <div style="font-size:${fontPx}px; line-height:1.7;">
          <p style="margin:0;">${escapeHtml(lesson.content)}</p>
        </div>

        <div class="notice success">
          <span>💡</span>
          <div><strong>À retenir :</strong> ${escapeHtml(lesson.keyTakeaway)}</div>
        </div>

        ${exampleHtml}

        <div class="row-between" style="padding-top:8px; border-top:1px solid var(--outline);">
          <button class="btn ${done ? "outline" : ""}" data-action="toggle-lesson" data-lesson-id="${lesson.id}" type="button">
            ${done ? "✓ Leçon terminée" : "Marquer comme terminée"}
          </button>
          ${
            nextLesson
              ? `<button class="btn secondary" data-action="open-lesson" data-course-id="${course.id}" data-lesson-id="${nextLesson.id}" type="button">Leçon suivante →</button>`
              : `<button class="btn secondary" data-action="start-quiz" data-course-id="${course.id}" data-mode="practice" type="button">Passer au quiz →</button>`
          }
        </div>
      </article>

      <section class="card">
        <h3>Mes notes personnelles</h3>
        <p class="course-meta" style="margin-top:0;">Enregistrées automatiquement sur cet appareil (disponibles hors-ligne).</p>
        <textarea id="lesson-note-input" data-lesson-id="${lesson.id}" placeholder="Notez vos idées, formules ou questions à revoir...">${escapeHtml(note)}</textarea>
      </section>
    `;
  }

  function renderQuiz() {
    const q = ui.quiz;
    const course = q ? getCourse(q.courseId) : null;
    if (!q || !course) {
      ui.view = "tab";
      return renderCourses();
    }

    if (q.finished && q.result) {
      const r = q.result;
      return `
        <div class="card stack" style="max-width:760px; margin:0 auto;">
          <div class="row-between">
            <span class="badge ${r.passed ? "success" : "error"}">${q.mode === "exam" ? "Résultat d’examen" : "Résultat du quiz"}</span>
            <span class="badge secondary">+${r.xpEarned} XP</span>
          </div>
          <h1>${r.passed ? "Bravo, module réussi !" : "Continuez vos efforts"}</h1>
          <p class="subtitle">${escapeHtml(course.title)} · ${r.correctCount}/${r.total} bonnes réponses (${r.score}%)</p>
          <div class="progress"><div style="width:${r.score}%"></div></div>
          ${r.autoSubmitted ? `<div class="notice"><span>⏱️</span><div>Le temps imparti était écoulé : vos réponses ont été enregistrées automatiquement.</div></div>` : ""}

          <div class="stack">
            ${q.questions
              .map((item, idx) => {
                const chosen = q.answers[idx];
                const ok = chosen === item.correctIndex;
                return `
                  <div class="card" style="box-shadow:none; background:var(--surface-low);">
                    <div class="row-between" style="margin-bottom:6px;">
                      <strong>Question ${idx + 1}</strong>
                      <span class="badge ${ok ? "success" : "error"}">${ok ? "Correct" : "À revoir"}</span>
                    </div>
                    <p style="margin:0 0 6px;">${escapeHtml(item.question)}</p>
                    <p class="course-meta" style="margin:0;">Bonne réponse : <strong>${escapeHtml(item.options[item.correctIndex])}</strong></p>
                    <p class="course-meta" style="margin:4px 0 0;">${escapeHtml(item.explanation)}</p>
                  </div>
                `;
              })
              .join("")}
          </div>

          <div class="row">
            <button class="btn" data-action="open-course" data-course-id="${course.id}" type="button">Retour au cours</button>
            ${
              r.passed || isCertificateUnlocked(course.id)
                ? `<button class="btn secondary" data-action="open-certificate" data-course-id="${course.id}" type="button">🏆 Voir l’attestation</button>`
                : `<button class="btn outline" data-action="start-quiz" data-course-id="${course.id}" data-mode="practice" type="button">Réessayer</button>`
            }
          </div>
        </div>
      `;
    }

    const item = q.questions[q.index];
    const selected = q.answers[q.index];
    const showInstant = q.mode === "practice" && selected !== undefined;

    return `
      <div class="row-between" style="margin-bottom:14px;">
        <button class="btn sm outline" data-action="open-course" data-course-id="${course.id}" type="button">← Quitter</button>
        <div class="row">
          <span class="badge">${q.mode === "exam" ? "Examen chronométré" : "Entraînement"}</span>
          ${q.mode === "exam" ? `<span class="badge secondary">⏱️ <span id="exam-timer">${formatTimer(q.remainingSec)}</span></span>` : ""}
        </div>
      </div>

      <div class="card stack" style="max-width:760px; margin:0 auto;">
        <div class="row-between">
          <strong>Question ${q.index + 1} sur ${q.questions.length}</strong>
          <span class="course-meta">${escapeHtml(course.title)}</span>
        </div>
        <div class="progress"><div style="width:${Math.round(((q.index + 1) / q.questions.length) * 100)}%"></div></div>
        <h2 style="margin-top:8px;">${escapeHtml(item.question)}</h2>

        <div class="stack">
          ${item.options
            .map((opt, optIdx) => {
              let cls = "quiz-option";
              if (showInstant) {
                if (optIdx === item.correctIndex) cls += " correct";
                else if (optIdx === selected) cls += " wrong";
              } else if (optIdx === selected) {
                cls += " selected";
              }
              return `
                <button class="${cls}" data-action="answer-quiz" data-opt-index="${optIdx}" type="button" ${showInstant ? "disabled" : ""}>
                  <strong>${String.fromCharCode(65 + optIdx)}.</strong>
                  <span>${escapeHtml(opt)}</span>
                </button>
              `;
            })
            .join("")}
        </div>

        ${
          showInstant
            ? `<div class="notice ${selected === item.correctIndex ? "success" : "error"}">
                <span>${selected === item.correctIndex ? "✓" : "✕"}</span>
                <div><strong>${selected === item.correctIndex ? "Bonne réponse !" : "Réponse incorrecte."}</strong> ${escapeHtml(item.explanation)}</div>
              </div>`
            : ""
        }

        <div class="row-between" style="padding-top:8px;">
          <button class="btn outline" data-action="quiz-prev" type="button" ${q.index === 0 ? "disabled" : ""}>← Précédent</button>
          ${
            q.index < q.questions.length - 1
              ? `<button class="btn" data-action="quiz-next" type="button" ${selected === undefined && q.mode === "practice" ? "disabled" : ""}>Suivant →</button>`
              : `<button class="btn secondary" data-action="quiz-finish" type="button">Terminer et corriger</button>`
          }
        </div>
      </div>
    `;
  }

  function renderCertificate() {
    const course = getCourse(ui.selectedCourseId);
    if (!course) {
      ui.view = "tab";
      return renderCourses();
    }
    const name = state.profile.fullName.trim() || "Apprenant Savoir";
    const attempt = getBestAttempt(course.id);
    const prog = getCourseProgress(course.id);
    const dateStr = formatDate((attempt && attempt.lastDate) || Date.now());
    const certId = `SAV-${course.id.toUpperCase()}-${new Date().getFullYear()}`;

    return `
      <div class="row-between no-print" style="margin-bottom:16px;">
        <button class="btn sm outline" data-action="open-course" data-course-id="${course.id}" type="button">← Retour au cours</button>
        <button class="btn secondary" data-action="print-cert" type="button">🖨️ Imprimer / Enregistrer en PDF</button>
      </div>
      <div class="certificate">
        <div class="badge" style="background:#DCEEE9; color:#0C332D;">SAVOIR · ATTESTATION DE RÉUSSITE</div>
        <h1>Certificat d’apprentissage</h1>
        <p style="color:#5E5A53; margin:8px 0;">Décerné avec félicitations à</p>
        <div class="recipient">${escapeHtml(name)}</div>
        <p style="font-size:1.05rem;">pour avoir complété la formation :</p>
        <h2 style="color:#164E46; font-size:1.45rem; margin:6px 0 18px;">${escapeHtml(course.title)}</h2>
        <p style="color:#5E5A53; font-size:0.92rem;">
          Domaine : ${escapeHtml(course.category)} (${escapeHtml(course.subSection)}) · Niveau : ${escapeHtml(course.level)}<br/>
          Progression : ${prog.pct}% (${prog.done}/${prog.total} leçons) ${attempt ? `· Meilleur score : ${attempt.bestScore}%` : ""}
        </p>
        <hr style="border:none; border-top:1px solid #E0D8CC; margin:24px 0;" />
        <div class="row-between" style="font-size:0.84rem; color:#5E5A53;">
          <span>Date : ${escapeHtml(dateStr)}</span>
          <span>Référence : ${escapeHtml(certId)}</span>
        </div>
      </div>
    `;
  }

  function renderInvites() {
    const allInvites = getCombinedInvitations();
    const cards = allInvites
      .map((inv) => {
        const jitsiUrl = safeHttpUrl(inv.meetingUrl || buildJitsiUrl(inv.code));
        const canDelete = !inv.isCloud || cloudState.isAdmin || (cloudState.user && inv.hostUid === cloudState.user.uid);
        return `
          <article class="card stack" style="gap:10px;">
            <div class="row-between">
              <div class="row" style="gap:6px;">
                <span class="badge">${escapeHtml(inv.subject)}</span>
                ${inv.isCloud ? `<span class="badge success">☁️ Cloud</span>` : `<span class="badge neutral">Local</span>`}
              </div>
              <span class="badge secondary">${escapeHtml(inv.code)}</span>
            </div>
            <h3 style="margin:0;">${escapeHtml(inv.title)}</h3>
            <div class="course-meta">${escapeHtml(inv.topic)}${inv.schedule ? ` · ${escapeHtml(inv.schedule)}` : ""}</div>
            ${inv.participantNames && inv.participantNames.length ? `<div class="course-meta">Participants (${inv.participantNames.length}) : ${escapeHtml(inv.participantNames.join(", "))}</div>` : ""}
            ${inv.note ? `<p style="margin:0; font-size:0.9rem;">${escapeHtml(inv.note)}</p>` : ""}
            <div class="row">
              ${jitsiUrl ? `<a class="btn sm" href="${jitsiUrl}" target="_blank" rel="noopener noreferrer">🎥 Ouvrir visio (Jitsi)</a>` : ""}
              <button class="btn sm outline" data-action="share-invite" data-invite-id="${escapeHtml(inv.id)}" data-code="${escapeHtml(inv.code)}" type="button">Partager</button>
              <button class="btn sm outline" data-action="copy-invite-code" data-code="${escapeHtml(inv.code)}" type="button">Copier code</button>
              ${canDelete ? `<button class="btn sm danger" data-action="delete-invite" data-invite-id="${escapeHtml(inv.id)}" data-code="${escapeHtml(inv.code)}" data-is-cloud="${inv.isCloud ? "1" : "0"}" type="button">Supprimer</button>` : ""}
            </div>
          </article>
        `;
      })
      .join("");

    return `
      <h1>Amis & salles de visio</h1>
      <p class="subtitle">Créez un code de révision pour inviter vos camarades à étudier ensemble sur Jitsi Meet (gratuit, sans compte).</p>

      ${
        cloudState.user
          ? `<div class="notice success" style="margin-bottom:18px;">
              <span>☁️</span>
              <div><strong>Synchronisation cloud active (${escapeHtml(cloudState.user.email)}) :</strong> vos nouvelles invitations sont partagées en temps réel avec l’application Android et les autres navigateurs.</div>
            </div>`
          : `<div class="notice" style="margin-bottom:18px;">
              <span>ℹ️</span>
              <div><strong>Mode local :</strong> connectez Firebase Web avec Google dans <strong>Hors-ligne & Profil</strong> pour synchroniser vos invitations avec l’application Android en temps réel.</div>
            </div>`
      }

      <div class="grid-2" style="margin-bottom:20px;">
        <form id="invite-form" class="card stack">
          <h2 style="margin:0;">Créer une invitation d’étude</h2>
          <label class="field">Titre de la séance
            <input name="title" type="text" required maxlength="80" placeholder="Ex. Révision OWASP & SQL" />
          </label>
          <div class="grid-2" style="gap:10px;">
            <label class="field">Matière
              <select name="subject">
                <option value="Informatique">Informatique</option>
                <option value="Mathématiques">Mathématiques</option>
                <option value="Physique">Physique</option>
              </select>
            </label>
            <label class="field">Horaire (optionnel)
              <input name="schedule" type="text" maxlength="60" placeholder="Ex. Samedi 15h00" />
            </label>
          </div>
          <label class="field">Thème / chapitre
            <input name="topic" type="text" required maxlength="100" placeholder="Ex. Dérivées et exercices corrigés" />
          </label>
          <label class="field">Message aux camarades (optionnel)
            <textarea name="note" maxlength="240" placeholder="Consignes, liens de devoirs ou exercices à préparer..."></textarea>
          </label>
          <button class="btn" type="submit">${cloudState.user ? "Publier & synchroniser la salle" : "Créer la salle & générer le code"}</button>
        </form>

        <div class="card stack">
          <h2 style="margin:0;">Rejoindre une salle par code</h2>
          <p class="course-meta" style="margin:0;">Un ami vous a envoyé un code <strong>ETUD-XXXXX</strong> ? Saisissez-le pour rejoindre la séance cloud et ouvrir la visio Jitsi.</p>
          <label class="field">Code d’invitation
            <input id="join-code-input" type="text" placeholder="ETUD-AB12C" value="${escapeHtml(ui.joinCodeInput)}" />
          </label>
          <div class="row">
            ${cloudState.user ? `<button class="btn" data-action="join-cloud-invite" type="button">☁️ Rejoindre sur le cloud</button>` : ""}
            <button class="btn secondary" data-action="join-jitsi" type="button">🎥 Ouvrir visio Jitsi</button>
          </div>
          <div class="notice success" style="margin-top:auto;">
            <span>🔒</span>
            <div>Chaque code génère une salle unique sur <strong>meet.jit.si</strong>.</div>
          </div>
        </div>
      </div>

      <h2>Mes invitations (${allInvites.length})</h2>
      ${
        allInvites.length
          ? `<div class="grid">${cards}</div>`
          : `<div class="card" style="text-align:center; padding:26px;">
              <p class="subtitle" style="margin:0;">Aucune invitation créée pour le moment. Utilisez le formulaire ci-dessus pour planifier votre première séance.</p>
            </div>`
      }
    `;
  }

  function renderOfflineAndProfile() {
    const p = state.profile;
    const stats = getGlobalStats();
    const loc = p.location;
    const osmUrl = loc ? safeHttpUrl(`https://www.openstreetmap.org/?mlat=${encodeURIComponent(loc.lat)}&mlon=${encodeURIComponent(loc.lon)}#map=12/${encodeURIComponent(loc.lat)}/${encodeURIComponent(loc.lon)}`) : "";

    const certRows = DATA.courses
      .map((c) => {
        const prog = getCourseProgress(c.id);
        const att = getBestAttempt(c.id);
        if (!prog.done && !att) return "";
        return `
          <div class="row-between" style="padding:10px 0; border-bottom:1px solid var(--outline);">
            <div>
              <strong>${escapeHtml(c.title)}</strong>
              <div class="course-meta">Progression : ${prog.pct}% ${att ? `· Meilleur score : ${att.bestScore}% (${att.attempts} essai${att.attempts > 1 ? "s" : ""})` : ""}</div>
            </div>
            ${
              isCertificateUnlocked(c.id)
                ? `<button class="btn sm outline" data-action="open-certificate" data-course-id="${c.id}" type="button">🏆 Attestation</button>`
                : `<span class="badge neutral">En cours</span>`
            }
          </div>
        `;
      })
      .filter(Boolean)
      .join("");

    const cfgPreview = CLOUD ? CLOUD.getConfigPreview() : null;
    const cloudCardHtml = CLOUD
      ? `<section class="card stack" style="margin-bottom:20px;">
          <div class="row-between">
            <h2 style="margin:0;">☁️ Synchronisation Cloud (Firebase)</h2>
            <span class="badge ${cloudState.user ? "success" : cloudState.configured ? "secondary" : "neutral"}">
              ${cloudState.user ? (cloudState.isAdmin ? "Connecté · Admin" : "Connecté") : cloudState.configured ? "Prêt à se connecter" : "Configuration requise"}
            </span>
          </div>
          <p class="course-meta" style="margin:0;">
            Projet partagé avec Android : <strong>${escapeHtml(cfgPreview.projectId)}</strong> · Base Firestore : <strong>${escapeHtml(cfgPreview.databaseId)}</strong>
          </p>
          ${cloudState.error ? `<div class="notice error"><span>⚠️</span><div>${escapeHtml(cloudState.error)}</div></div>` : ""}
          ${
            cloudState.user
              ? `<div class="notice success">
                  <span>✓</span>
                  <div>Connecté en tant que <strong>${escapeHtml(cloudState.user.displayName || cloudState.user.email)}</strong> (${escapeHtml(cloudState.user.email)}). ${cloudState.quizResultsCount} résultat(s) de quiz synchronisé(s).</div>
                </div>
                <div class="row">
                  <button class="btn sm" data-action="cloud-sync-profile" type="button">↻ Synchroniser mon profil</button>
                  ${cloudState.isAdmin ? `<button class="btn sm secondary" data-action="nav" data-tab="admin" type="button">🛡️ Ouvrir panneau Admin</button>` : ""}
                  <button class="btn sm outline" data-action="cloud-signout" type="button">Déconnexion</button>
                  ${cfgPreview.source === "local" ? `<button class="btn sm danger" data-action="cloud-clear-config" type="button">Retirer config</button>` : ""}
                </div>`
              : cloudState.configured
                ? `<div class="row">
                    <button class="btn" data-action="cloud-signin" type="button">🔑 Se connecter avec Google</button>
                    ${cfgPreview.source === "local" ? `<button class="btn sm outline" data-action="cloud-clear-config" type="button">Modifier config</button>` : ""}
                  </div>`
                : `<div class="notice">
                    <span>ℹ️</span>
                    <div>Pour activer la synchronisation temps réel : 1) Ouvrez <strong>Console Firebase → ${escapeHtml(cfgPreview.projectId)} → Paramètres du projet → Ajouter une appli Web</strong>, 2) Autorisez ce domaine dans <strong>Authentication → Domaines autorisés</strong>, 3) Collez ci-dessous votre objet <code>firebaseConfig</code> (ou vos clés <code>apiKey</code> et <code>appId</code>).</div>
                  </div>
                  <form id="cloud-config-form" class="stack" style="gap:10px;">
                    <label class="field">Coller l’extrait firebaseConfig (optionnel si vous remplissez apiKey/appId)
                      <textarea name="rawConfig" placeholder='{ "apiKey": "...", "appId": "1:351162757379:web:..." }'></textarea>
                    </label>
                    <div class="grid-2" style="gap:10px;">
                      <label class="field">apiKey Web
                        <input name="apiKey" type="text" placeholder="AIza..." />
                      </label>
                      <label class="field">appId Web
                        <input name="appId" type="text" placeholder="1:351162757379:web:..." />
                      </label>
                    </div>
                    <button class="btn" type="submit">Enregistrer & activer Firebase Web</button>
                  </form>`
          }
        </section>`
      : "";

    return `
      <h1>Hors-ligne & Profil</h1>
      <p class="subtitle">Gérez votre connexion cloud, votre profil, vos préférences d’affichage, votre position optionnelle et vos sauvegardes locales.</p>

      ${cloudCardHtml}

      <div class="grid-2" style="margin-bottom:20px;">
        <div class="card stack">
          <h2 style="margin:0;">Apparence & hors-ligne</h2>
          <div>
            <div class="course-meta" style="margin-bottom:6px;">Thème d’affichage</div>
            <div class="chip-row" style="margin-bottom:0;">
              ${[
                { id: "system", label: "Système" },
                { id: "light", label: "Clair" },
                { id: "dark", label: "Sombre" }
              ]
                .map((t) => `<button class="chip ${state.themeMode === t.id ? "active" : ""}" data-action="set-theme" data-theme="${t.id}" type="button">${t.label}</button>`)
                .join("")}
            </div>
          </div>

          <label class="row-between" style="cursor:pointer; padding:8px 0;">
            <span><strong>Mode hors-ligne manuel</strong><br/><span class="course-meta">Simule une navigation sans réseau</span></span>
            <input id="toggle-force-offline" type="checkbox" ${state.forceOffline ? "checked" : ""} style="width:22px; height:22px;" />
          </label>

          <div class="row-between">
            <span class="course-meta">Cours enregistrés : <strong>${stats.offlineCount}/${DATA.courses.length}</strong></span>
            <div class="row">
              <button class="btn sm" data-action="download-all" type="button">Tout sauver</button>
              <button class="btn sm outline" data-action="clear-downloads" type="button">Vider</button>
            </div>
          </div>
        </div>

        <div class="card stack">
          <h2 style="margin:0;">Ma localisation (optionnelle)</h2>
          <p class="course-meta" style="margin:0;">Position approximative volontaire enregistrée localement sur votre navigateur (aucun suivi en arrière-plan).</p>
          ${
            loc
              ? `<div class="notice success">
                  <span>📍</span>
                  <div>
                    <strong>Position enregistrée :</strong> ${loc.lat.toFixed(3)}, ${loc.lon.toFixed(3)}<br/>
                    <span style="font-size:0.78rem;">Mise à jour le ${escapeHtml(formatDate(loc.updatedAt))}</span>
                  </div>
                </div>
                <div class="row">
                  ${osmUrl ? `<a class="btn sm outline" href="${osmUrl}" target="_blank" rel="noopener noreferrer">↗ Voir sur OpenStreetMap</a>` : ""}
                  <button class="btn sm danger" data-action="clear-location" type="button">Effacer</button>
                </div>`
              : `<button class="btn secondary" data-action="request-location" type="button">📍 Partager ma position approximative</button>`
          }
        </div>
      </div>

      <form id="profile-form" class="card stack" style="margin-bottom:20px;">
        <h2 style="margin:0;">Mon profil d’apprentissage</h2>
        <div class="grid-2" style="gap:12px;">
          <label class="field">Nom complet
            <input name="fullName" type="text" maxlength="80" value="${escapeHtml(p.fullName)}" placeholder="Ex. Amina Diallo" />
          </label>
          <label class="field">Âge
            <input name="age" type="number" min="8" max="120" value="${escapeHtml(p.age)}" placeholder="Ex. 21" />
          </label>
          <label class="field">Ville
            <input name="city" type="text" maxlength="60" value="${escapeHtml(p.city)}" placeholder="Ex. Dakar / Paris" />
          </label>
          <label class="field">Quartier
            <input name="neighborhood" type="text" maxlength="60" value="${escapeHtml(p.neighborhood)}" placeholder="Ex. Plateau" />
          </label>
          <label class="field">Statut professionnel
            <select name="employmentStatus" id="employment-status-select">
              ${["Étudiant(e)", "Salarié(e)", "Indépendant(e)", "En recherche", "Autre"]
                .map((v) => `<option value="${v}" ${p.employmentStatus === v ? "selected" : ""}>${v}</option>`)
                .join("")}
            </select>
          </label>
          <label class="field" id="profession-field" style="${p.employmentStatus === "Salarié(e)" || p.employmentStatus === "Indépendant(e)" ? "" : "display:none;"}">Profession
            <input name="profession" type="text" maxlength="80" value="${escapeHtml(p.profession)}" placeholder="Ex. Développeur, Ingénieur..." />
          </label>
          <label class="field">Situation matrimoniale
            <select name="maritalStatus">
              ${["Célibataire", "Marié(e)", "En couple", "Divorcé(e)", "Veuf / Veuve"]
                .map((v) => `<option value="${v}" ${p.maritalStatus === v ? "selected" : ""}>${v}</option>`)
                .join("")}
            </select>
          </label>
          <label class="field">Rôle
            <select name="role">
              ${["Élève", "Enseignant"]
                .map((v) => `<option value="${v}" ${p.role === v ? "selected" : ""}>${v}</option>`)
                .join("")}
            </select>
          </label>
          <label class="field">Spécialité Informatique
            <select name="itSpecialty">
              ${["Pentesting", "Programmation", "Hacking éthique", "Autres"]
                .map((v) => `<option value="${v}" ${p.itSpecialty === v ? "selected" : ""}>${v}</option>`)
                .join("")}
            </select>
          </label>
          <label class="field">Niveau Mathématiques
            <select name="mathLevel">
              ${["Débutant", "Intermédiaire", "Avancé"]
                .map((v) => `<option value="${v}" ${p.mathLevel === v ? "selected" : ""}>${v}</option>`)
                .join("")}
            </select>
          </label>
          <label class="field">Niveau Physique
            <select name="physicsLevel">
              ${["Débutant", "Intermédiaire", "Avancé"]
                .map((v) => `<option value="${v}" ${p.physicsLevel === v ? "selected" : ""}>${v}</option>`)
                .join("")}
            </select>
          </label>
        </div>

        <label class="row" style="cursor:pointer;">
          <input name="privacyConsent" type="checkbox" ${p.privacyConsent ? "checked" : ""} style="width:20px; height:20px;" />
          <span class="course-meta">J’accepte le stockage local de mes informations de profil et de progression sur cet appareil.</span>
        </label>

        <div class="row">
          <button class="btn" type="submit">Enregistrer mon profil</button>
        </div>
      </form>

      <section class="card" style="margin-bottom:20px;">
        <h2>Relevé de notes & Attestations</h2>
        ${certRows || `<p class="course-meta" style="margin:0;">Terminez une leçon ou passez un quiz pour voir vos résultats ici.</p>`}
      </section>

      <section class="card row-between">
        <div>
          <h3 style="margin:0;">Sauvegarde & confidentialité</h3>
          <p class="course-meta" style="margin:4px 0 0;">Exportez toutes vos données (profil, progression, notes, quiz, invitations) au format JSON.</p>
        </div>
        <div class="row">
          <button class="btn outline" data-action="export-json" type="button">⬇ Exporter mes données (JSON)</button>
          <button class="btn danger" data-action="reset-all" type="button">Réinitialiser</button>
        </div>
      </section>
    `;
  }

  function renderAdmin() {
    if (!cloudState.isAdmin) {
      return `<div class="card"><h2>Accès refusé</h2><p class="subtitle">Cet espace est réservé à l’administrateur vérifié.</p></div>`;
    }
    const locatedUsers = cloudState.adminUsers.filter((u) => u.locationShared && u.latitude !== null && u.longitude !== null);

    return `
      <h1>Espace Administrateur</h1>
      <p class="subtitle">Vue globale des utilisateurs, localisations volontaires et planification des examens, devoirs et activités.</p>

      <div class="grid-2" style="margin-bottom:20px;">
        <form id="admin-activity-form" class="card stack">
          <h2 style="margin:0;">Programmer une activité</h2>
          <label class="field">Titre
            <input name="title" type="text" required maxlength="120" placeholder="Ex. Examen final Algorithmique" />
          </label>
          <div class="grid-2" style="gap:10px;">
            <label class="field">Type
              <select name="activityType">
                <option value="examen">Examen</option>
                <option value="devoir">Devoir</option>
                <option value="tp">TP</option>
                <option value="atelier">Atelier</option>
                <option value="revision">Révision</option>
                <option value="conference">Conférence</option>
              </select>
            </label>
            <label class="field">Matière
              <select name="subject">
                <option value="Informatique">Informatique</option>
                <option value="Mathématiques">Mathématiques</option>
                <option value="Physique">Physique</option>
                <option value="Général">Général</option>
              </select>
            </label>
            <label class="field">Niveau cible
              <select name="targetLevel">
                <option value="Tous niveaux">Tous niveaux</option>
                <option value="Débutant">Débutant</option>
                <option value="Intermédiaire">Intermédiaire</option>
                <option value="Avancé">Avancé</option>
              </select>
            </label>
            <label class="field">Format
              <select name="format">
                <option value="online">En ligne</option>
                <option value="video">Vidéo</option>
                <option value="audio_group">Audio groupé</option>
                <option value="in_person">Présentiel</option>
              </select>
            </label>
            <label class="field">Date / horaire
              <input name="dateLabel" type="text" required maxlength="80" placeholder="Ex. 28 décembre · 14h00" />
            </label>
            <label class="field">Durée (minutes)
              <input name="durationMinutes" type="number" min="5" max="600" value="60" />
            </label>
          </div>
          <label class="field">Description & consignes
            <textarea name="description" required maxlength="1000" placeholder="Détails de l’épreuve, barème, matériel autorisé..."></textarea>
          </label>
          <label class="field">Lien ressource (optionnel)
            <input name="resourceUrl" type="text" maxlength="400" placeholder="https://..." />
          </label>
          <button class="btn" type="submit">Publier l’activité</button>
        </form>

        <div class="card stack">
          <h2 style="margin:0;">Activités publiées (${cloudState.activities.length})</h2>
          ${
            cloudState.activities.length
              ? cloudState.activities
                  .map(
                    (a) => `
                  <div class="card" style="box-shadow:none; background:var(--surface-low); padding:12px;">
                    <div class="row-between">
                      <strong>${escapeHtml(a.title)}</strong>
                      <button class="btn sm danger" data-action="delete-activity" data-activity-id="${escapeHtml(a.id)}" type="button">Supprimer</button>
                    </div>
                    <div class="course-meta">${escapeHtml(a.activityType)} · ${escapeHtml(a.subject)} · ${escapeHtml(a.targetLevel)} · ${escapeHtml(a.dateLabel)}</div>
                  </div>`
                  )
                  .join("")
              : `<p class="course-meta" style="margin:0;">Aucune activité publiée.</p>`
          }
        </div>
      </div>

      <section class="card stack" style="margin-bottom:20px;">
        <h2 style="margin:0;">📍 Utilisateurs localisés (${locatedUsers.length})</h2>
        ${
          locatedUsers.length
            ? `<div class="grid">
                ${locatedUsers
                  .map((u) => {
                    const url = safeHttpUrl(`https://www.openstreetmap.org/?mlat=${encodeURIComponent(u.latitude)}&mlon=${encodeURIComponent(u.longitude)}#map=12/${encodeURIComponent(u.latitude)}/${encodeURIComponent(u.longitude)}`);
                    return `
                      <div class="card" style="box-shadow:none; background:var(--surface-low);">
                        <strong>${escapeHtml(u.fullName)}</strong>
                        <div class="course-meta">${escapeHtml(u.city)}, ${escapeHtml(u.neighborhood)} · ${u.latitude.toFixed(3)}, ${u.longitude.toFixed(3)}</div>
                        ${url ? `<a class="btn sm outline" style="margin-top:8px;" href="${url}" target="_blank" rel="noopener noreferrer">↗ Voir sur carte</a>` : ""}
                      </div>`;
                  })
                  .join("")}
              </div>`
            : `<p class="course-meta" style="margin:0;">Aucun utilisateur n’a partagé sa position volontaire pour le moment.</p>`
        }
      </section>

      <section class="card stack">
        <h2 style="margin:0;">👥 Tous les utilisateurs (${cloudState.adminUsers.length})</h2>
        <div class="grid">
          ${cloudState.adminUsers
            .map(
              (u) => `
            <div class="card" style="box-shadow:none; background:var(--surface-low);">
              <div class="row-between">
                <strong>${escapeHtml(u.fullName)}</strong>
                <span class="badge">${escapeHtml(u.role)}</span>
              </div>
              <div class="course-meta">Âge : ${escapeHtml(u.age)} · ${escapeHtml(u.city)} (${escapeHtml(u.neighborhood)})</div>
              <div class="course-meta">${escapeHtml(u.employmentStatus)}${u.profession ? ` (${escapeHtml(u.profession)})` : ""} · ${escapeHtml(u.maritalStatus)}</div>
              <div class="course-meta">IT : ${escapeHtml(u.itTrack || "—")} · Maths : ${escapeHtml(u.mathLevel || "—")} · Phys. : ${escapeHtml(u.physicsLevel || "—")}</div>
            </div>`
            )
            .join("")}
        </div>
      </section>
    `;
  }

  // ---------- Rendu principal ----------
  function render() {
    applyTheme();
    renderNavigation();
    const main = document.getElementById("main");
    if (!main) return;

    let html = "";
    if (ui.view === "course") html = renderCourseDetail();
    else if (ui.view === "lesson") html = renderLessonReader();
    else if (ui.view === "quiz") html = renderQuiz();
    else if (ui.view === "certificate") html = renderCertificate();
    else if (ui.tab === "courses") html = renderCourses();
    else if (ui.tab === "invites") html = renderInvites();
    else if (ui.tab === "offline") html = renderOfflineAndProfile();
    else if (ui.tab === "admin") html = renderAdmin();
    else html = renderHome();

    main.innerHTML = html;
    bindDynamicInputs();
  }

  function bindDynamicInputs() {
    const search = document.getElementById("course-search");
    if (search) {
      search.addEventListener("input", (e) => {
        const pos = e.target.selectionStart;
        ui.search = e.target.value;
        render();
        const next = document.getElementById("course-search");
        if (next) {
          next.focus();
          try { next.setSelectionRange(pos, pos); } catch { /* noop */ }
        }
      });
    }

    const noteInput = document.getElementById("lesson-note-input");
    if (noteInput) {
      noteInput.addEventListener("input", (e) => {
        const lessonId = e.target.dataset.lessonId;
        state.notesByLesson[lessonId] = e.target.value;
        saveState();
      });
    }

    const mediaInput = document.getElementById("local-media-input");
    if (mediaInput) {
      mediaInput.addEventListener("change", (e) => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        clearLocalMedia();
        ui.localMediaUrl = URL.createObjectURL(file);
        ui.localMediaName = file.name;
        ui.localMediaType = file.type || "";
        render();
      });
    }

    const joinInput = document.getElementById("join-code-input");
    if (joinInput) {
      joinInput.addEventListener("input", (e) => {
        ui.joinCodeInput = e.target.value;
      });
    }

    const forceOffline = document.getElementById("toggle-force-offline");
    if (forceOffline) {
      forceOffline.addEventListener("change", (e) => {
        state.forceOffline = Boolean(e.target.checked);
        saveState();
        render();
        showToast(state.forceOffline ? "Mode hors-ligne activé." : "Mode hors-ligne désactivé.");
      });
    }

    const empSelect = document.getElementById("employment-status-select");
    if (empSelect) {
      empSelect.addEventListener("change", (e) => {
        const field = document.getElementById("profession-field");
        if (field) {
          const show = e.target.value === "Salarié(e)" || e.target.value === "Indépendant(e)";
          field.style.display = show ? "" : "none";
        }
      });
    }

    const inviteForm = document.getElementById("invite-form");
    if (inviteForm) {
      inviteForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const fd = new FormData(inviteForm);
        const title = String(fd.get("title") || "").trim();
        const topic = String(fd.get("topic") || "").trim();
        if (!title || !topic) return;
        const code = generateStudyCode();
        const inv = {
          id: `inv_${Date.now()}`,
          code,
          title,
          subject: String(fd.get("subject") || "Informatique"),
          topic,
          schedule: String(fd.get("schedule") || "").trim(),
          note: String(fd.get("note") || "").trim(),
          createdAt: Date.now()
        };
        if (CLOUD && cloudState.user) {
          const res = await CLOUD.createInvitation(inv);
          showToast(res.message);
          if (!res.ok) {
            state.invitations.unshift(inv);
            saveState();
          }
        } else {
          state.invitations.unshift(inv);
          saveState();
          showToast(`Invitation créée : ${code}`);
        }
        render();
      });
    }

    const cloudConfigForm = document.getElementById("cloud-config-form");
    if (cloudConfigForm && CLOUD) {
      cloudConfigForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const fd = new FormData(cloudConfigForm);
        const res = await CLOUD.saveConfigAndConnect(
          String(fd.get("rawConfig") || ""),
          String(fd.get("apiKey") || ""),
          String(fd.get("appId") || "")
        );
        showToast(res.message);
        render();
      });
    }

    const adminActivityForm = document.getElementById("admin-activity-form");
    if (adminActivityForm && CLOUD) {
      adminActivityForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const fd = new FormData(adminActivityForm);
        const res = await CLOUD.createActivity({
          title: fd.get("title"),
          activityType: fd.get("activityType"),
          subject: fd.get("subject"),
          targetLevel: fd.get("targetLevel"),
          format: fd.get("format"),
          dateLabel: fd.get("dateLabel"),
          durationMinutes: fd.get("durationMinutes"),
          description: fd.get("description"),
          resourceUrl: fd.get("resourceUrl")
        });
        showToast(res.message);
        if (res.ok) adminActivityForm.reset();
      });
    }

    const profileForm = document.getElementById("profile-form");
    if (profileForm) {
      profileForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const fd = new FormData(profileForm);
        state.profile = {
          ...state.profile,
          fullName: String(fd.get("fullName") || "").trim(),
          age: String(fd.get("age") || "").trim(),
          city: String(fd.get("city") || "").trim(),
          neighborhood: String(fd.get("neighborhood") || "").trim(),
          employmentStatus: String(fd.get("employmentStatus") || "Étudiant(e)"),
          profession: String(fd.get("profession") || "").trim(),
          maritalStatus: String(fd.get("maritalStatus") || "Célibataire"),
          role: String(fd.get("role") || "Élève"),
          itSpecialty: String(fd.get("itSpecialty") || "Programmation"),
          mathLevel: String(fd.get("mathLevel") || "Débutant"),
          physicsLevel: String(fd.get("physicsLevel") || "Débutant"),
          privacyConsent: fd.get("privacyConsent") === "on"
        };
        saveState();
        if (CLOUD && cloudState.user) {
          const res = await CLOUD.pushProfile(state.profile);
          showToast(res.message);
        } else {
          showToast("Profil enregistré localement.");
        }
        render();
      });
    }
  }

  // ---------- Délégation d’événements ----------
  document.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-action]");
    if (!btn) return;
    const action = btn.dataset.action;

    switch (action) {
      case "nav":
        goTab(btn.dataset.tab);
        break;
      case "back-to-tab":
        stopQuizTimer();
        ui.view = "tab";
        render();
        break;
      case "quick-filter":
        ui.category = btn.dataset.category || "Tout";
        ui.subSection = "Tout";
        ui.level = "Tout";
        ui.format = "Tout";
        ui.onlyBookmarks = false;
        goTab("courses");
        break;
      case "set-filter": {
        const key = btn.dataset.key;
        ui[key] = btn.dataset.value;
        if (key === "category" && ui.category !== "Informatique") ui.subSection = "Tout";
        render();
        break;
      }
      case "toggle-filter-bookmarks":
        ui.onlyBookmarks = !ui.onlyBookmarks;
        render();
        break;
      case "reset-filters":
        ui.search = "";
        ui.category = "Tout";
        ui.subSection = "Tout";
        ui.level = "Tout";
        ui.format = "Tout";
        ui.onlyBookmarks = false;
        render();
        break;
      case "open-course":
        openCourse(btn.dataset.courseId);
        break;
      case "open-lesson":
        openLesson(btn.dataset.courseId, btn.dataset.lessonId);
        break;
      case "toggle-bookmark": {
        const id = btn.dataset.courseId;
        const idx = state.bookmarkedIds.indexOf(id);
        if (idx >= 0) state.bookmarkedIds.splice(idx, 1);
        else state.bookmarkedIds.push(id);
        saveState();
        render();
        break;
      }
      case "toggle-offline": {
        const id = btn.dataset.courseId;
        const idx = state.downloadedIds.indexOf(id);
        if (idx >= 0) {
          state.downloadedIds.splice(idx, 1);
          showToast("Cours retiré du mode hors-ligne.");
        } else {
          state.downloadedIds.push(id);
          showToast("Cours enregistré pour le mode hors-ligne.");
        }
        saveState();
        render();
        break;
      }
      case "toggle-lesson": {
        const id = btn.dataset.lessonId;
        const idx = state.completedLessonIds.indexOf(id);
        if (idx >= 0) {
          state.completedLessonIds.splice(idx, 1);
        } else {
          state.completedLessonIds.push(id);
          state.xp += 15;
          showToast("Leçon terminée ! +15 XP");
        }
        saveState();
        render();
        break;
      }
      case "copy-code": {
        const lesson = DATA.lessons.find((l) => l.id === btn.dataset.lessonId);
        if (lesson && lesson.exampleBlock) copyText(lesson.exampleBlock, "Code copié !");
        break;
      }
      case "font-scale": {
        const delta = parseFloat(btn.dataset.delta || "0");
        state.fontScale = Math.min(1.4, Math.max(0.85, Number((state.fontScale + delta).toFixed(2))));
        saveState();
        render();
        break;
      }
      case "start-quiz":
        startQuiz(btn.dataset.courseId, btn.dataset.mode || "practice");
        break;
      case "answer-quiz": {
        if (!ui.quiz || ui.quiz.finished) break;
        const optIdx = Number(btn.dataset.optIndex);
        ui.quiz.answers[ui.quiz.index] = optIdx;
        render();
        break;
      }
      case "quiz-prev":
        if (ui.quiz && ui.quiz.index > 0) {
          ui.quiz.index -= 1;
          render();
        }
        break;
      case "quiz-next":
        if (ui.quiz && ui.quiz.index < ui.quiz.questions.length - 1) {
          ui.quiz.index += 1;
          render();
        }
        break;
      case "quiz-finish":
        finishQuiz(false);
        break;
      case "open-certificate":
        openCertificate(btn.dataset.courseId);
        break;
      case "print-cert":
        window.print();
        break;
      case "copy-invite-code":
        copyText(btn.dataset.code || "", "Code d’invitation copié !");
        break;
      case "share-invite": {
        const all = getCombinedInvitations();
        const inv = all.find((x) => x.id === btn.dataset.inviteId || x.code === btn.dataset.code);
        if (!inv) break;
        const url = inv.meetingUrl || buildJitsiUrl(inv.code);
        const text = `Rejoins ma séance Savoir : ${inv.title} (${inv.subject} — ${inv.topic}). Code : ${inv.code} · Visio : ${url}`;
        if (navigator.share) {
          navigator.share({ title: inv.title, text, url }).catch(() => {});
        } else {
          copyText(text, "Invitation copiée pour partage !");
        }
        break;
      }
      case "delete-invite": {
        const isCloud = btn.dataset.isCloud === "1";
        if (isCloud && CLOUD && cloudState.user) {
          CLOUD.deleteInvitation(btn.dataset.code || btn.dataset.inviteId).then((res) => {
            showToast(res.message);
            render();
          });
        } else {
          state.invitations = state.invitations.filter((x) => x.id !== btn.dataset.inviteId);
          saveState();
          render();
          showToast("Invitation supprimée.");
        }
        break;
      }
      case "join-cloud-invite":
        if (CLOUD && cloudState.user) {
          CLOUD.joinInvitationByCode(ui.joinCodeInput).then((res) => {
            showToast(res.message);
            if (res.ok) {
              ui.joinCodeInput = "";
              render();
            }
          });
        }
        break;
      case "cloud-signin":
        if (CLOUD) CLOUD.signInWithGoogle().then((res) => showToast(res.message));
        break;
      case "cloud-signout":
        if (CLOUD) CLOUD.signOut().then(() => {
          hydratedUid = null;
          if (ui.tab === "admin") ui.tab = "home";
          showToast("Déconnecté du cloud.");
          render();
        });
        break;
      case "cloud-sync-profile":
        if (CLOUD && cloudState.user) {
          CLOUD.pushProfile(state.profile).then((res) => showToast(res.message));
        }
        break;
      case "cloud-clear-config":
        if (CLOUD && window.confirm("Retirer la configuration Firebase Web enregistrée sur ce navigateur ?")) {
          CLOUD.clearStoredConfig();
          showToast("Configuration cloud retirée.");
        }
        break;
      case "delete-activity":
        if (CLOUD && cloudState.isAdmin) {
          CLOUD.deleteActivity(btn.dataset.activityId).then((res) => showToast(res.message));
        }
        break;
      case "join-jitsi": {
        const code = normalizeRoomCode(ui.joinCodeInput);
        if (!code) {
          showToast("Saisissez un code d’invitation valide.");
          break;
        }
        const url = safeHttpUrl(buildJitsiUrl(code));
        if (url) window.open(url, "_blank", "noopener,noreferrer");
        break;
      }
      case "set-theme":
        state.themeMode = btn.dataset.theme || "system";
        saveState();
        render();
        break;
      case "download-all":
        state.downloadedIds = DATA.courses.map((c) => c.id);
        saveState();
        render();
        showToast("Tous les cours sont enregistrés hors-ligne.");
        break;
      case "clear-downloads":
        state.downloadedIds = [];
        saveState();
        render();
        showToast("Cache hors-ligne vidé.");
        break;
      case "request-location":
        if (!navigator.geolocation) {
          showToast("Géolocalisation non prise en charge sur ce navigateur.");
          break;
        }
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            state.profile.location = {
              lat: Number(pos.coords.latitude.toFixed(3)),
              lon: Number(pos.coords.longitude.toFixed(3)),
              accuracy: Math.round(pos.coords.accuracy || 0),
              updatedAt: Date.now()
            };
            saveState();
            if (CLOUD && cloudState.user) {
              CLOUD.pushProfile(state.profile).catch(() => {});
            }
            render();
            showToast(CLOUD && cloudState.user ? "Position approximative synchronisée." : "Position approximative enregistrée localement.");
          },
          () => showToast("Accès à la position refusé ou indisponible."),
          { enableHighAccuracy: false, timeout: 10000, maximumAge: 600000 }
        );
        break;
      case "clear-location":
        state.profile.location = null;
        saveState();
        if (CLOUD && cloudState.user) {
          CLOUD.pushProfile(state.profile).catch(() => {});
        }
        render();
        showToast("Localisation effacée.");
        break;
      case "export-json": {
        const blob = new Blob([JSON.stringify({ exportedAt: new Date().toISOString(), app: "Savoir Web", ...state }, null, 2)], { type: "application/json" });
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = `savoir-sauvegarde-${new Date().toISOString().slice(0, 10)}.json`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
        showToast("Sauvegarde JSON téléchargée.");
        break;
      }
      case "reset-all":
        if (window.confirm("Réinitialiser toutes les données locales (profil, progression, notes, invitations) ?")) {
          stopQuizTimer();
          clearLocalMedia();
          localStorage.removeItem(STORAGE_KEY);
          state = getDefaultState();
          ui.tab = "home";
          ui.view = "tab";
          render();
          showToast("Données locales réinitialisées.");
        }
        break;
      default:
        break;
    }
  });

  window.addEventListener("online", () => {
    ui.online = true;
    render();
  });
  window.addEventListener("offline", () => {
    ui.online = false;
    render();
  });

  // ---------- Démarrage ----------
  render();
  if (CLOUD) {
    CLOUD.init((next) => {
      cloudState = next;
      if (next.user && next.remoteProfile && hydratedUid !== next.user.uid) {
        hydratedUid = next.user.uid;
        state.profile = { ...state.profile, ...next.remoteProfile };
        saveState();
      }
      // Évite d'interrompre la saisie active dans un champ texte lors des snapshots temps réel
      const active = document.activeElement;
      const isTyping = active && (active.tagName === "INPUT" || active.tagName === "TEXTAREA" || active.tagName === "SELECT");
      if (!isTyping && ui.view !== "quiz") {
        render();
      } else {
        renderNavigation();
      }
    });
  }
})();
