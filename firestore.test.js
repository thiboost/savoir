const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_001";
const STUDENT_A_UID = "student_a";
const STUDENT_B_UID = "student_b";
const OUTSIDER_UID = "outsider_x";
const CLASS_CODE = "PHYS2026";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

async function seedClassroomWithStudentA() {
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).set({
      title: "Physique & Maths L1",
      subject: "Physique",
      teacherUid: TEACHER_UID,
      teacherName: "Prof. Moreau",
      memberUids: [TEACHER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    studentADb.collection("classrooms").doc(CLASS_CODE).update({
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      updatedAt: pastDate(3000),
    })
  );
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Registration profile enforces all required fields, conditional profession, and owner privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const now = pastDate(4000);

  // Missing neighborhood rejected
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Camille Dupont",
      fullName: "Camille Dupont",
      age: 22,
      city: "Lyon",
      employmentStatus: "not_working",
      maritalStatus: "Célibataire",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employed without profession rejected
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Camille Dupont",
      fullName: "Camille Dupont",
      age: 28,
      city: "Abidjan",
      neighborhood: "Cocody",
      employmentStatus: "employed",
      maritalStatus: "Marié(e)",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid employed registration succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Camille Dupont",
      fullName: "Camille Dupont",
      age: 28,
      city: "Abidjan",
      neighborhood: "Cocody",
      employmentStatus: "employed",
      profession: "Ingénieure logiciel",
      maritalStatus: "Marié(e)",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  // PII blocked from other users
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).get());

  // Valid update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).update({
      neighborhood: "Riviera",
      updatedAt: pastDate(1000),
    })
  );
});

test("Shared courses require valid video or audio_group format", async () => {
  await seedClassroomWithStudentA();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("shared_courses").doc("c_video").set({
      classroomId: CLASS_CODE,
      authorUid: TEACHER_UID,
      authorName: "Prof. Moreau",
      authorRole: "teacher",
      title: "Cinématique & Lois de Newton",
      category: "Physique",
      courseFormat: "video",
      summary: "Cours vidéo illustré sur la dynamique newtonienne.",
      content: "La deuxième loi de Newton relie la somme des forces à l'accélération.",
      keyTakeaway: "ΣF = m · a dans un référentiel galiléen.",
      resourceUrl: "https://example.org/newton-video",
      teacherUid: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("shared_courses").doc("c_audio").set({
      classroomId: CLASS_CODE,
      authorUid: TEACHER_UID,
      authorName: "Prof. Moreau",
      authorRole: "teacher",
      title: "Discussion : Intégrales en physique",
      category: "Mathématiques",
      courseFormat: "audio_group",
      summary: "Séance audio groupée de questions-réponses.",
      content: "Nous abordons le calcul du travail d'une force par intégration.",
      keyTakeaway: "W = ∫ F · dl entre deux positions.",
      teacherUid: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid format rejected
  await assertFails(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("shared_courses").doc("c_bad").set({
      classroomId: CLASS_CODE,
      authorUid: TEACHER_UID,
      authorName: "Prof. Moreau",
      authorRole: "teacher",
      title: "Format invalide",
      category: "Informatique",
      courseFormat: "pdf_only",
      summary: "Test invalide.",
      content: "Contenu de test suffisamment long.",
      keyTakeaway: "Test.",
      teacherUid: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Live video/audio group sessions allow member join, hand raise, and block outsiders", async () => {
  await seedClassroomWithStudentA();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("live_sessions").doc("sess_1").set({
      classroomId: CLASS_CODE,
      hostUid: TEACHER_UID,
      hostName: "Prof. Moreau",
      teacherUid: TEACHER_UID,
      title: "TD Électromagnétisme en direct",
      subject: "Physique",
      sessionFormat: "audio_group",
      status: "live",
      scheduleLabel: "En direct maintenant",
      mediaUrl: "https://meet.jit.si/savoir-phys2026",
      participantUids: [TEACHER_UID],
      handRaisedUids: [],
      mutedUids: [],
      cameraOnUids: [],
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student A joins & raises hand
  await assertSucceeds(
    studentADb.collection("classrooms").doc(CLASS_CODE).collection("live_sessions").doc("sess_1").update({
      participantUids: [TEACHER_UID, STUDENT_A_UID],
      handRaisedUids: [STUDENT_A_UID],
      mutedUids: [STUDENT_A_UID],
      updatedAt: pastDate(500),
    })
  );

  // Student A cannot end teacher's session
  await assertFails(
    studentADb.collection("classrooms").doc(CLASS_CODE).collection("live_sessions").doc("sess_1").update({
      status: "ended",
      updatedAt: pastDate(400),
    })
  );

  // Outsider cannot read or list sessions
  await assertFails(
    outsiderDb.collection("classrooms").doc(CLASS_CODE).collection("live_sessions").get()
  );

  // Teacher ends session
  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("live_sessions").doc("sess_1").update({
      status: "ended",
      updatedAt: pastDate(300),
    })
  );
});

test("Admin can view all user profiles and schedule activities; non-admins cannot", async () => {
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const formerAdminDb = testEnv.authenticatedContext("former_admin", {
    email: "paulgoliath79@gmail.com",
    email_verified: true,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID, {
    email: "eleve@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(3000);

  // Student registers with IT track and Math/Physics levels
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Moussa Sarr",
      fullName: "Moussa Sarr",
      age: 21,
      city: "Dakar",
      neighborhood: "Mermoz",
      employmentStatus: "not_working",
      maritalStatus: "Célibataire",
      role: "student",
      itTrack: "Pentesting",
      mathLevel: "Intermédiaire",
      physicsLevel: "Débutant",
      createdAt: now,
      updatedAt: now,
    })
  );

  // New admin can list and read all user profiles
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").doc(STUDENT_A_UID).get());

  // Former admin and non-admin cannot list user profiles
  await assertFails(formerAdminDb.collection("users").get());
  await assertFails(studentDb.collection("users").get());

  // Non-admin cannot schedule an exam/activity
  await assertFails(
    studentDb.collection("activities").doc("exam_1").set({
      title: "Examen Pentesting",
      activityType: "examen",
      subject: "Informatique",
      subSection: "Pentesting",
      targetLevel: "Intermédiaire",
      format: "online",
      dateLabel: "Lundi 10h00",
      durationMinutes: 90,
      description: "Épreuve écrite sur la méthodologie OWASP et la légalité.",
      status: "scheduled",
      createdByUid: STUDENT_A_UID,
      createdByName: "Moussa Sarr",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates an exam activity
  await assertSucceeds(
    adminDb.collection("activities").doc("exam_1").set({
      title: "Examen Final Pentesting",
      activityType: "examen",
      subject: "Informatique",
      subSection: "Pentesting",
      targetLevel: "Intermédiaire",
      format: "video",
      dateLabel: "Samedi 14h00",
      durationMinutes: 120,
      description: "Évaluation encadrée sur la méthodologie d'audit et le rapport.",
      status: "scheduled",
      createdByUid: "admin_001",
      createdByName: "Administrateur",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in student CAN view scheduled activities
  await assertSucceeds(studentDb.collection("activities").get());

  // Non-admin cannot delete an activity
  await assertFails(studentDb.collection("activities").doc("exam_1").delete());

  // Admin can update status and delete
  await assertSucceeds(
    adminDb.collection("activities").doc("exam_1").update({
      status: "ongoing",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(adminDb.collection("activities").doc("exam_1").delete());

  // Client cannot write to /admins
  await assertFails(
    studentDb.collection("admins").doc(STUDENT_A_UID).set({ role: "admin" })
  );
});
