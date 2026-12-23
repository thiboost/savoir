/* Module de synchronisation Cloud Firebase Web pour Savoir
 * - Authentification Google exclusive (alignée sur l'application Android)
 * - Base Firestore partagée : ai-studio-android-savoir-36a3d437-0e96-477e-9b70-c9b14320eb59
 * - Compatible avec les règles de sécurité firestore.rules existantes
 */
(() => {
  "use strict";

  const CONFIG_STORAGE_KEY = "savoir_firebase_web_config_v1";
  const SDK_VERSION = "11.6.1";
  const BASE_CDN = `https://www.gstatic.com/firebasejs/${SDK_VERSION}`;

  const VALID_MARITAL = ["Célibataire", "Marié(e)", "En couple", "Divorcé(e)", "Veuf / Veuve"];
  const VALID_LEVELS = ["Débutant", "Intermédiaire", "Avancé"];
  const VALID_IT_TRACKS = ["Pentesting", "Programmation", "Hacking éthique", "Autres"];
  const VALID_SUBJECTS = ["Informatique", "Mathématiques", "Physique", "Général"];

  let sdk = null; // { app, auth, db, fs, authMod }
  let activeConfig = null;
  let unsubscribers = [];
  let stateListener = null;

  const cloud = {
    configured: false,
    initializing: false,
    connected: false,
    error: "",
    user: null, // { uid, email, displayName, photoURL, emailVerified }
    isAdmin: false,
    remoteProfile: null,
    invitations: [],
    activities: [],
    adminUsers: [],
    quizResultsCount: 0,
    configSource: "none" // file | local | none
  };

  function emit() {
    if (typeof stateListener === "function") {
      stateListener({ ...cloud });
    }
  }

  function getBaseConfig() {
    const fileCfg = window.SAVOIR_FIREBASE_CONFIG || {};
    return {
      apiKey: String(fileCfg.apiKey || "").trim(),
      authDomain: String(fileCfg.authDomain || "gen-lang-client-0869869531.firebaseapp.com").trim(),
      projectId: String(fileCfg.projectId || "gen-lang-client-0869869531").trim(),
      storageBucket: String(fileCfg.storageBucket || "gen-lang-client-0869869531.firebasestorage.app").trim(),
      messagingSenderId: String(fileCfg.messagingSenderId || "351162757379").trim(),
      appId: String(fileCfg.appId || "").trim(),
      databaseId: String(fileCfg.databaseId || "ai-studio-android-savoir-36a3d437-0e96-477e-9b70-c9b14320eb59").trim(),
      adminEmail: String(fileCfg.adminEmail || "g13502661@gmail.com").trim().toLowerCase()
    };
  }

  function loadStoredOverride() {
    try {
      const raw = localStorage.getItem(CONFIG_STORAGE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      return parsed && typeof parsed === "object" ? parsed : null;
    } catch {
      return null;
    }
  }

  function resolveConfig() {
    const base = getBaseConfig();
    const override = loadStoredOverride();
    if (override && override.apiKey && override.appId && override.projectId) {
      cloud.configSource = "local";
      return {
        ...base,
        ...override,
        apiKey: String(override.apiKey || "").trim(),
        appId: String(override.appId || "").trim(),
        projectId: String(override.projectId || base.projectId).trim(),
        authDomain: String(override.authDomain || base.authDomain).trim(),
        storageBucket: String(override.storageBucket || base.storageBucket).trim(),
        messagingSenderId: String(override.messagingSenderId || base.messagingSenderId).trim(),
        databaseId: String(override.databaseId || base.databaseId).trim(),
        adminEmail: String(override.adminEmail || base.adminEmail).trim().toLowerCase()
      };
    }
    if (base.apiKey && base.appId && base.projectId) {
      cloud.configSource = "file";
      return base;
    }
    cloud.configSource = "none";
    return base;
  }

  // Parse sécurisé (sans eval) d'un objet JSON ou d'un extrait JS `firebaseConfig = { ... }`
  function parseFirebaseConfigInput(rawText) {
    const text = String(rawText || "").trim();
    if (!text) return null;

    // 1. JSON direct
    try {
      const obj = JSON.parse(text);
      if (obj && typeof obj === "object" && obj.apiKey && obj.appId) return obj;
    } catch {
      // ignore, try regex extraction below
    }

    // 2. Extrait JS de la console Firebase (sans exécution de code)
    const keys = ["apiKey", "authDomain", "projectId", "storageBucket", "messagingSenderId", "appId", "databaseId"];
    const extracted = {};
    for (const key of keys) {
      const re = new RegExp(`["']?${key}["']?\\s*:\\s*["']([^"']+)["']`);
      const match = text.match(re);
      if (match && match[1]) extracted[key] = match[1].trim();
    }
    if (extracted.apiKey && extracted.appId) return extracted;
    return null;
  }

  function clearListeners() {
    while (unsubscribers.length) {
      const fn = unsubscribers.pop();
      try { fn(); } catch { /* noop */ }
    }
  }

  function mapProfileToFirestore(profile, user, hasExisting) {
    const fullNameRaw = String(profile.fullName || user.displayName || "Apprenant Savoir").trim();
    const fullName = fullNameRaw.length >= 2 ? fullNameRaw.slice(0, 100) : "Apprenant";
    const displayRaw = String(user.displayName || fullName).trim();
    const displayName = displayRaw.length >= 2 ? displayRaw.slice(0, 100) : fullName;

    const ageNum = parseInt(String(profile.age || "20"), 10);
    const age = Number.isFinite(ageNum) ? Math.min(110, Math.max(10, ageNum)) : 20;

    const cityRaw = String(profile.city || "Non renseignée").trim();
    const city = cityRaw.length >= 2 ? cityRaw.slice(0, 80) : "Non renseignée";

    const hoodRaw = String(profile.neighborhood || "Non renseigné").trim();
    const neighborhood = hoodRaw.length >= 2 ? hoodRaw.slice(0, 80) : "Non renseigné";

    const employed = profile.employmentStatus === "Salarié(e)" || profile.employmentStatus === "Indépendant(e)" || profile.employmentStatus === "employed";
    const employmentStatus = employed ? "employed" : "not_working";
    const professionRaw = String(profile.profession || "").trim();
    const profession = employed
      ? (professionRaw.length >= 2 ? professionRaw.slice(0, 80) : "Professionnel")
      : "";

    const maritalStatus = VALID_MARITAL.includes(profile.maritalStatus) ? profile.maritalStatus : "Célibataire";
    const role = profile.role === "Enseignant" || profile.role === "teacher" ? "teacher" : "student";
    const itTrack = VALID_IT_TRACKS.includes(profile.itSpecialty) ? profile.itSpecialty : "Programmation";
    const mathLevel = VALID_LEVELS.includes(profile.mathLevel) ? profile.mathLevel : "Débutant";
    const physicsLevel = VALID_LEVELS.includes(profile.physicsLevel) ? profile.physicsLevel : "Débutant";

    const payload = {
      displayName,
      fullName,
      age,
      city,
      neighborhood,
      employmentStatus,
      profession,
      maritalStatus,
      role,
      itTrack,
      mathLevel,
      physicsLevel,
      privacyConsentAccepted: Boolean(profile.privacyConsent),
      updatedAt: sdk.fs.serverTimestamp()
    };

    if (profile.location && typeof profile.location.lat === "number" && typeof profile.location.lon === "number") {
      payload.locationShared = true;
      payload.latitude = Math.max(-90, Math.min(90, Number(profile.location.lat)));
      payload.longitude = Math.max(-180, Math.min(180, Number(profile.location.lon)));
      payload.locationLabel = String(`${city}, ${neighborhood}`).slice(0, 120);
      payload.locationUpdatedAtMillis = Math.max(0, Math.floor(Number(profile.location.updatedAt || Date.now())));
    } else if (hasExisting) {
      payload.locationShared = false;
      payload.locationLabel = "";
      payload.locationUpdatedAtMillis = 0;
    }

    if (!hasExisting) {
      payload.userId = user.uid;
      payload.createdAt = sdk.fs.serverTimestamp();
    }

    return payload;
  }

  function mapFirestoreToProfile(docData) {
    if (!docData) return null;
    return {
      fullName: docData.fullName || docData.displayName || "",
      age: docData.age ? String(docData.age) : "",
      city: docData.city === "Non renseignée" ? "" : (docData.city || ""),
      neighborhood: docData.neighborhood === "Non renseigné" ? "" : (docData.neighborhood || ""),
      employmentStatus: docData.employmentStatus === "employed" ? "Salarié(e)" : "Étudiant(e)",
      profession: docData.profession || "",
      maritalStatus: VALID_MARITAL.includes(docData.maritalStatus) ? docData.maritalStatus : "Célibataire",
      role: docData.role === "teacher" ? "Enseignant" : "Élève",
      itSpecialty: VALID_IT_TRACKS.includes(docData.itTrack) ? docData.itTrack : "Programmation",
      mathLevel: VALID_LEVELS.includes(docData.mathLevel) ? docData.mathLevel : "Débutant",
      physicsLevel: VALID_LEVELS.includes(docData.physicsLevel) ? docData.physicsLevel : "Débutant",
      privacyConsent: docData.privacyConsentAccepted !== false,
      location: docData.locationShared && typeof docData.latitude === "number" && typeof docData.longitude === "number"
        ? {
            lat: docData.latitude,
            lon: docData.longitude,
            accuracy: 0,
            updatedAt: docData.locationUpdatedAtMillis || Date.now()
          }
        : null
    };
  }

  async function init(onChange) {
    if (onChange) stateListener = onChange;
    activeConfig = resolveConfig();
    cloud.configured = Boolean(activeConfig.apiKey && activeConfig.appId && activeConfig.projectId);
    cloud.error = "";

    if (!cloud.configured) {
      cloud.connected = false;
      emit();
      return false;
    }

    if (!navigator.onLine) {
      cloud.error = "Connexion Internet requise pour initialiser Firebase.";
      emit();
      return false;
    }

    cloud.initializing = true;
    emit();

    try {
      const [appMod, authMod, fsMod] = await Promise.all([
        import(`${BASE_CDN}/firebase-app.js`),
        import(`${BASE_CDN}/firebase-auth.js`),
        import(`${BASE_CDN}/firebase-firestore.js`)
      ]);

      const appName = "savoir-web-app";
      const existingApps = appMod.getApps();
      const prev = existingApps.find((a) => a.name === appName);
      if (prev) {
        await appMod.deleteApp(prev);
      }

      const app = appMod.initializeApp(
        {
          apiKey: activeConfig.apiKey,
          authDomain: activeConfig.authDomain,
          projectId: activeConfig.projectId,
          storageBucket: activeConfig.storageBucket,
          messagingSenderId: activeConfig.messagingSenderId,
          appId: activeConfig.appId
        },
        appName
      );

      const auth = authMod.getAuth(app);
      const db = activeConfig.databaseId
        ? fsMod.getFirestore(app, activeConfig.databaseId)
        : fsMod.getFirestore(app);

      sdk = { app, auth, db, fs: fsMod, authMod };
      cloud.initializing = false;
      cloud.connected = true;

      authMod.onAuthStateChanged(auth, (fbUser) => {
        clearListeners();
        if (!fbUser) {
          cloud.user = null;
          cloud.isAdmin = false;
          cloud.remoteProfile = null;
          cloud.invitations = [];
          cloud.activities = [];
          cloud.adminUsers = [];
          cloud.quizResultsCount = 0;
          emit();
          return;
        }

        cloud.user = {
          uid: fbUser.uid,
          email: fbUser.email || "",
          displayName: fbUser.displayName || "",
          photoURL: fbUser.photoURL || "",
          emailVerified: Boolean(fbUser.emailVerified)
        };
        cloud.isAdmin = Boolean(
          fbUser.emailVerified &&
          (fbUser.email || "").toLowerCase() === activeConfig.adminEmail
        );
        subscribeUserData();
        emit();
      });

      emit();
      return true;
    } catch (err) {
      cloud.initializing = false;
      cloud.connected = false;
      cloud.error = `Échec d'initialisation Firebase : ${err && err.message ? err.message : "erreur inconnue"}`;
      emit();
      return false;
    }
  }

  function subscribeUserData() {
    if (!sdk || !cloud.user) return;
    const { db, fs } = sdk;
    const uid = cloud.user.uid;

    // 1. Profil utilisateur
    const userRef = fs.doc(db, "users", uid);
    unsubscribers.push(
      fs.onSnapshot(
        userRef,
        (snap) => {
          cloud.remoteProfile = snap.exists() ? mapFirestoreToProfile(snap.data()) : null;
          emit();
        },
        (err) => {
          cloud.error = `Lecture du profil : ${err.message}`;
          emit();
        }
      )
    );

    // 2. Compteur de résultats de quiz synchronisés
    const qrQuery = fs.collection(db, "users", uid, "quiz_results");
    unsubscribers.push(
      fs.onSnapshot(
        qrQuery,
        (snap) => {
          cloud.quizResultsCount = snap.size;
          emit();
        },
        () => {}
      )
    );

    // 3. Invitations d'étude (partagées entre appareils)
    const invQuery = cloud.isAdmin
      ? fs.collection(db, "study_invitations")
      : fs.query(fs.collection(db, "study_invitations"), fs.where("participantUids", "array-contains", uid));

    unsubscribers.push(
      fs.onSnapshot(
        invQuery,
        (snap) => {
          const items = [];
          snap.forEach((d) => {
            const data = d.data();
            items.push({
              id: d.id,
              code: data.inviteCode || d.id,
              title: data.title || "",
              subject: data.subject || "Informatique",
              topic: data.studyTopic || "",
              schedule: data.scheduleLabel || "",
              note: data.invitedByNote || "",
              hostUid: data.hostUid || "",
              hostName: data.hostName || "",
              meetingUrl: data.meetingUrl || "",
              participantUids: Array.isArray(data.participantUids) ? data.participantUids : [],
              participantNames: Array.isArray(data.participantNames) ? data.participantNames : [],
              status: data.status || "open",
              createdAt: data.createdAt && data.createdAt.toMillis ? data.createdAt.toMillis() : Date.now(),
              isCloud: true
            });
          });
          items.sort((a, b) => b.createdAt - a.createdAt);
          cloud.invitations = items;
          emit();
        },
        (err) => {
          cloud.error = `Invitations cloud : ${err.message}`;
          emit();
        }
      )
    );

    // 4. Activités programmées par l'administrateur
    unsubscribers.push(
      fs.onSnapshot(
        fs.collection(db, "activities"),
        (snap) => {
          const items = [];
          snap.forEach((d) => {
            const data = d.data();
            items.push({
              id: d.id,
              title: data.title || "",
              activityType: data.activityType || "revision",
              subject: data.subject || "Général",
              subSection: data.subSection || "",
              targetLevel: data.targetLevel || "Tous niveaux",
              format: data.format || "online",
              dateLabel: data.dateLabel || "",
              durationMinutes: data.durationMinutes || 60,
              description: data.description || "",
              resourceUrl: data.resourceUrl || "",
              status: data.status || "scheduled",
              createdByName: data.createdByName || "Admin",
              createdAt: data.createdAt && data.createdAt.toMillis ? data.createdAt.toMillis() : 0
            });
          });
          items.sort((a, b) => b.createdAt - a.createdAt);
          cloud.activities = items;
          emit();
        },
        () => {}
      )
    );

    // 5. Liste complète des utilisateurs (administrateur vérifié uniquement)
    if (cloud.isAdmin) {
      unsubscribers.push(
        fs.onSnapshot(
          fs.collection(db, "users"),
          (snap) => {
            const users = [];
            snap.forEach((d) => {
              const u = d.data();
              users.push({
                userId: u.userId || d.id,
                fullName: u.fullName || u.displayName || "Utilisateur",
                age: u.age || "—",
                city: u.city || "—",
                neighborhood: u.neighborhood || "—",
                employmentStatus: u.employmentStatus === "employed" ? "Actif" : "Non actif",
                profession: u.profession || "",
                maritalStatus: u.maritalStatus || "—",
                role: u.role === "teacher" ? "Enseignant" : "Élève",
                itTrack: u.itTrack || "",
                mathLevel: u.mathLevel || "",
                physicsLevel: u.physicsLevel || "",
                locationShared: Boolean(u.locationShared),
                latitude: typeof u.latitude === "number" ? u.latitude : null,
                longitude: typeof u.longitude === "number" ? u.longitude : null,
                locationLabel: u.locationLabel || "",
                locationUpdatedAtMillis: u.locationUpdatedAtMillis || 0
              });
            });
            users.sort((a, b) => a.fullName.localeCompare(b.fullName, "fr"));
            cloud.adminUsers = users;
            emit();
          },
          () => {}
        )
      );
    }
  }

  async function saveConfigAndConnect(rawConfigText, apiKeyOverride, appIdOverride) {
    let parsed = null;
    if (rawConfigText && rawConfigText.trim()) {
      parsed = parseFirebaseConfigInput(rawConfigText);
      if (!parsed) {
        return { ok: false, message: "Format invalide : collez l'objet firebaseConfig contenant apiKey et appId." };
      }
    } else if (apiKeyOverride && appIdOverride) {
      parsed = { apiKey: apiKeyOverride.trim(), appId: appIdOverride.trim() };
    } else {
      return { ok: false, message: "Renseignez apiKey et appId (ou collez l'extrait firebaseConfig)." };
    }

    const base = getBaseConfig();
    const merged = {
      ...base,
      ...parsed,
      apiKey: String(parsed.apiKey || "").trim(),
      appId: String(parsed.appId || "").trim()
    };
    localStorage.setItem(CONFIG_STORAGE_KEY, JSON.stringify(merged));
    const ok = await init(stateListener);
    return ok
      ? { ok: true, message: "Configuration Firebase Web enregistrée et connectée." }
      : { ok: false, message: cloud.error || "Impossible de se connecter à Firebase." };
  }

  function clearStoredConfig() {
    clearListeners();
    localStorage.removeItem(CONFIG_STORAGE_KEY);
    if (sdk && sdk.auth) {
      sdk.authMod.signOut(sdk.auth).catch(() => {});
    }
    sdk = null;
    cloud.user = null;
    cloud.isAdmin = false;
    cloud.connected = false;
    cloud.remoteProfile = null;
    cloud.invitations = [];
    cloud.activities = [];
    cloud.adminUsers = [];
    cloud.error = "";
    activeConfig = resolveConfig();
    cloud.configured = Boolean(activeConfig.apiKey && activeConfig.appId && activeConfig.projectId);
    emit();
  }

  async function signInWithGoogle() {
    if (!sdk) {
      return { ok: false, message: "Configurez d'abord Firebase Web." };
    }
    try {
      const provider = new sdk.authMod.GoogleAuthProvider();
      provider.setCustomParameters({ prompt: "select_account" });
      await sdk.authMod.signInWithPopup(sdk.auth, provider);
      cloud.error = "";
      return { ok: true, message: "Connecté avec Google." };
    } catch (err) {
      const code = err && err.code ? err.code : "";
      if (code === "auth/unauthorized-domain") {
        return {
          ok: false,
          message: "Domaine non autorisé : ajoutez ce domaine dans Firebase Authentication → Paramètres → Domaines autorisés."
        };
      }
      if (code === "auth/popup-closed-by-user") {
        return { ok: false, message: "Connexion annulée." };
      }
      return { ok: false, message: `Erreur Google Sign-In : ${err && err.message ? err.message : code}` };
    }
  }

  async function signOut() {
    if (!sdk) return;
    await sdk.authMod.signOut(sdk.auth);
  }

  async function pushProfile(localProfile) {
    if (!sdk || !cloud.user) return { ok: false, message: "Non connecté au cloud." };
    try {
      const ref = sdk.fs.doc(sdk.db, "users", cloud.user.uid);
      const existingSnap = await sdk.fs.getDoc(ref);
      const data = mapProfileToFirestore(localProfile, cloud.user, existingSnap.exists());
      if (existingSnap.exists()) {
        await sdk.fs.updateDoc(ref, data);
      } else {
        await sdk.fs.setDoc(ref, data);
      }
      return { ok: true, message: "Profil synchronisé sur Firebase." };
    } catch (err) {
      return { ok: false, message: `Erreur synchro profil : ${err.message}` };
    }
  }

  async function pushQuizResult(courseId, courseTitle, correctCount, totalQuestions, percentage, xpEarned, isExamMode) {
    if (!sdk || !cloud.user) return false;
    try {
      const id = `qr_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
      const ref = sdk.fs.doc(sdk.db, "users", cloud.user.uid, "quiz_results", id);
      await sdk.fs.setDoc(ref, {
        userId: cloud.user.uid,
        courseId: String(courseId).slice(0, 120),
        courseTitle: String(courseTitle).slice(0, 160),
        score: Math.max(0, Math.min(500, Math.round(correctCount))),
        totalQuestions: Math.max(1, Math.min(500, Math.round(totalQuestions))),
        percentage: Math.max(0, Math.min(100, Math.round(percentage))),
        xpEarned: Math.max(0, Math.min(5000, Math.round(xpEarned))),
        isExamMode: Boolean(isExamMode),
        createdAt: sdk.fs.serverTimestamp()
      });
      return true;
    } catch {
      return false;
    }
  }

  async function createInvitation(inv) {
    if (!sdk || !cloud.user) return { ok: false, message: "Non connecté au cloud." };
    try {
      const code = String(inv.code || "").trim().toUpperCase();
      const hostName = String(cloud.remoteProfile?.fullName || cloud.user.displayName || "Apprenant").trim().slice(0, 100);
      const subject = VALID_SUBJECTS.includes(inv.subject) ? inv.subject : "Informatique";
      const ref = sdk.fs.doc(sdk.db, "study_invitations", code);
      await sdk.fs.setDoc(ref, {
        inviteCode: code,
        hostUid: cloud.user.uid,
        hostName: hostName.length >= 1 ? hostName : "Apprenant",
        title: String(inv.title || "Séance d'étude").trim().slice(0, 120),
        subject,
        studyTopic: String(inv.topic || "").trim().slice(0, 200),
        scheduleLabel: String(inv.schedule || "Dès que possible").trim().slice(0, 80),
        meetingUrl: `https://meet.jit.si/Savoir-Etude-${code}`,
        classroomCode: "",
        invitedByNote: String(inv.note || "").trim().slice(0, 300),
        participantUids: [cloud.user.uid],
        participantNames: [hostName],
        status: "open",
        createdAt: sdk.fs.serverTimestamp(),
        updatedAt: sdk.fs.serverTimestamp()
      });
      return { ok: true, message: `Invitation ${code} publiée sur le cloud.` };
    } catch (err) {
      return { ok: false, message: `Erreur création cloud : ${err.message}` };
    }
  }

  async function joinInvitationByCode(rawCode) {
    if (!sdk || !cloud.user) return { ok: false, message: "Connectez-vous avec Google pour rejoindre une invitation cloud." };
    const code = String(rawCode || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
    if (code.length < 4 || code.length > 24) {
      return { ok: false, message: "Code invalide." };
    }
    try {
      const ref = sdk.fs.doc(sdk.db, "study_invitations", code);
      const snap = await sdk.fs.getDoc(ref);
      if (!snap.exists()) return { ok: false, message: "Aucune invitation trouvée avec ce code." };
      const data = snap.data();
      if (data.status !== "open") return { ok: false, message: "Cette invitation est fermée." };
      const uids = Array.isArray(data.participantUids) ? data.participantUids : [];
      if (uids.includes(cloud.user.uid)) {
        return { ok: true, message: "Vous participez déjà à cette séance.", meetingUrl: data.meetingUrl };
      }
      const myName = String(cloud.remoteProfile?.fullName || cloud.user.displayName || "Participant").slice(0, 100);
      const names = Array.isArray(data.participantNames) ? data.participantNames : [];
      await sdk.fs.updateDoc(ref, {
        participantUids: [...uids, cloud.user.uid],
        participantNames: [...names, myName].slice(0, 50),
        updatedAt: sdk.fs.serverTimestamp()
      });
      return { ok: true, message: `Vous avez rejoint ${data.title || code}.`, meetingUrl: data.meetingUrl };
    } catch (err) {
      return { ok: false, message: `Impossible de rejoindre : ${err.message}` };
    }
  }

  async function deleteInvitation(code) {
    if (!sdk || !cloud.user) return { ok: false, message: "Non connecté au cloud." };
    try {
      await sdk.fs.deleteDoc(sdk.fs.doc(sdk.db, "study_invitations", code));
      return { ok: true, message: "Invitation supprimée du cloud." };
    } catch (err) {
      return { ok: false, message: `Erreur suppression : ${err.message}` };
    }
  }

  async function createActivity(act) {
    if (!sdk || !cloud.user || !cloud.isAdmin) {
      return { ok: false, message: "Action réservée à l'administrateur." };
    }
    try {
      const id = `act_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
      const ref = sdk.fs.doc(sdk.db, "activities", id);
      const durationNum = parseInt(String(act.durationMinutes || "60"), 10);
      const durationMinutes = Number.isFinite(durationNum) ? Math.min(600, Math.max(5, durationNum)) : 60;
      const authorName = String(cloud.user.displayName || "Administrateur").slice(0, 100);
      await sdk.fs.setDoc(ref, {
        title: String(act.title || "").trim().slice(0, 140),
        activityType: act.activityType || "examen",
        subject: VALID_SUBJECTS.includes(act.subject) ? act.subject : "Général",
        subSection: String(act.subSection || "").trim().slice(0, 60),
        targetLevel: act.targetLevel || "Tous niveaux",
        format: act.format || "online",
        dateLabel: String(act.dateLabel || "").trim().slice(0, 80),
        durationMinutes,
        description: String(act.description || "").trim().slice(0, 4000),
        resourceUrl: String(act.resourceUrl || "").trim().slice(0, 500),
        status: "scheduled",
        createdByUid: cloud.user.uid,
        createdByName: authorName,
        createdAt: sdk.fs.serverTimestamp(),
        updatedAt: sdk.fs.serverTimestamp()
      });
      return { ok: true, message: "Activité publiée pour tous les utilisateurs." };
    } catch (err) {
      return { ok: false, message: `Erreur publication activité : ${err.message}` };
    }
  }

  async function deleteActivity(activityId) {
    if (!sdk || !cloud.user || !cloud.isAdmin) {
      return { ok: false, message: "Action réservée à l'administrateur." };
    }
    try {
      await sdk.fs.deleteDoc(sdk.fs.doc(sdk.db, "activities", activityId));
      return { ok: true, message: "Activité supprimée." };
    } catch (err) {
      return { ok: false, message: `Erreur suppression : ${err.message}` };
    }
  }

  function getConfigPreview() {
    const cfg = resolveConfig();
    return {
      projectId: cfg.projectId,
      databaseId: cfg.databaseId,
      authDomain: cfg.authDomain,
      adminEmail: cfg.adminEmail,
      hasApiKey: Boolean(cfg.apiKey),
      hasAppId: Boolean(cfg.appId),
      source: cloud.configSource
    };
  }

  window.SAVOIR_CLOUD = {
    init,
    getState: () => ({ ...cloud }),
    getConfigPreview,
    saveConfigAndConnect,
    clearStoredConfig,
    signInWithGoogle,
    signOut,
    pushProfile,
    pushQuizResult,
    createInvitation,
    joinInvitationByCode,
    deleteInvitation,
    createActivity,
    deleteActivity
  };
})();
