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

test("User moderation flags are admin-only and owner cannot self-elevate or un-suspend", async () => {
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const now = pastDate(3000);

  // Student cannot set isSuspended or isVerifiedMember during create
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Amina Diallo",
      fullName: "Amina Diallo",
      age: 20,
      city: "Conakry",
      neighborhood: "Kaloum",
      employmentStatus: "not_working",
      maritalStatus: "Célibataire",
      role: "student",
      privacyConsentAccepted: true,
      isVerifiedMember: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid create with privacyConsentAccepted succeeds
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Amina Diallo",
      fullName: "Amina Diallo",
      age: 20,
      city: "Conakry",
      neighborhood: "Kaloum",
      employmentStatus: "not_working",
      maritalStatus: "Célibataire",
      role: "student",
      privacyConsentAccepted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot self-set isVerifiedMember on update
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A_UID).update({
      isVerifiedMember: true,
      updatedAt: pastDate(2000),
    })
  );

  // Admin can verify and suspend user
  await assertSucceeds(
    adminDb.collection("users").doc(STUDENT_A_UID).update({
      isVerifiedMember: true,
      isSuspended: true,
      updatedAt: pastDate(1500),
    })
  );

  // Owner cannot un-suspend themselves
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A_UID).update({
      isSuspended: false,
      updatedAt: pastDate(1000),
    })
  );

  // Admin can delete user profile
  await assertSucceeds(adminDb.collection("users").doc(STUDENT_A_UID).delete());
});

test("Audit logs are admin-only and strictly immutable", async () => {
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const now = pastDate(2000);

  // Non-admin cannot create or read audit logs
  await assertFails(
    studentDb.collection("audit_logs").doc("log_1").set({
      actorUid: STUDENT_A_UID,
      actorName: "Élève",
      action: "user_suspended",
      targetLabel: "Autre",
      details: "Test interdit",
      createdAt: now,
    })
  );

  // Admin can create and read audit logs
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      actorUid: "admin_001",
      actorName: "Admin",
      action: "user_suspended",
      targetLabel: "Amina Diallo",
      details: "Suspension temporaire",
      createdAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("audit_logs").get());
  await assertFails(studentDb.collection("audit_logs").get());

  // Audit logs cannot be modified or deleted even by admin
  await assertFails(
    adminDb.collection("audit_logs").doc("log_1").update({
      details: "Altéré",
    })
  );
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
});

test("Attendance records allow owner check-in, teacher/admin read, and block outsiders", async () => {
  await seedClassroomWithStudentA();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("live_sessions").doc("sess_att").set({
      classroomId: CLASS_CODE,
      hostUid: TEACHER_UID,
      hostName: "Prof. Moreau",
      teacherUid: TEACHER_UID,
      title: "Séance Algèbre",
      subject: "Mathématiques",
      sessionFormat: "video",
      status: "live",
      scheduleLabel: "En direct",
      mediaUrl: "https://meet.jit.si/Savoir-PHYS2026-sessatt",
      participantUids: [TEACHER_UID],
      handRaisedUids: [],
      mutedUids: [],
      cameraOnUids: [],
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  const attRef = studentADb
    .collection("classrooms")
    .doc(CLASS_CODE)
    .collection("live_sessions")
    .doc("sess_att")
    .collection("attendance")
    .doc(STUDENT_A_UID);

  // Student A records own attendance
  await assertSucceeds(
    attRef.set({
      classroomId: CLASS_CODE,
      sessionId: "sess_att",
      studentUid: STUDENT_A_UID,
      studentName: "Camille Dupont",
      teacherUid: TEACHER_UID,
      status: "present",
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Student A updates status to left
  await assertSucceeds(
    attRef.update({
      status: "left",
      updatedAt: pastDate(1000),
    })
  );

  // Owner, teacher, and admin can read; outsider cannot
  await assertSucceeds(attRef.get());
  await assertSucceeds(
    teacherDb
      .collection("classrooms")
      .doc(CLASS_CODE)
      .collection("live_sessions")
      .doc("sess_att")
      .collection("attendance")
      .doc(STUDENT_A_UID)
      .get()
  );
  await assertSucceeds(
    adminDb
      .collection("classrooms")
      .doc(CLASS_CODE)
      .collection("live_sessions")
      .doc("sess_att")
      .collection("attendance")
      .get()
  );
  await assertFails(
    outsiderDb
      .collection("classrooms")
      .doc(CLASS_CODE)
      .collection("live_sessions")
      .doc("sess_att")
      .collection("attendance")
      .doc(STUDENT_A_UID)
      .get()
  );
});

test("Quiz results are owner create/read/delete, admin read/delete, and immutable", async () => {
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(2000);

  const resRef = studentADb
    .collection("users")
    .doc(STUDENT_A_UID)
    .collection("quiz_results")
    .doc("qr_1");

  await assertSucceeds(
    resRef.set({
      userId: STUDENT_A_UID,
      courseId: "info_pentest",
      courseTitle: "Introduction au Pentesting",
      score: 4,
      totalQuestions: 5,
      percentage: 80,
      xpEarned: 130,
      isExamMode: true,
      createdAt: now,
    })
  );

  await assertSucceeds(resRef.get());
  await assertSucceeds(
    adminDb.collection("users").doc(STUDENT_A_UID).collection("quiz_results").get()
  );
  await assertFails(
    studentBDb.collection("users").doc(STUDENT_A_UID).collection("quiz_results").doc("qr_1").get()
  );
  await assertFails(resRef.update({ score: 5 }));
  await assertSucceeds(resRef.delete());
});

test("Admin can moderate chat messages while non-admin non-sender non-teacher cannot", async () => {
  await seedClassroomWithStudentA();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    studentADb.collection("classrooms").doc(CLASS_CODE).collection("messages").doc("msg_1").set({
      classroomId: CLASS_CODE,
      senderUid: STUDENT_A_UID,
      senderName: "Camille",
      senderRole: "student",
      text: "Message à modérer",
      attachmentType: "none",
      teacherUid: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
    })
  );

  // Student B cannot delete Student A's message
  await assertFails(
    studentBDb.collection("classrooms").doc(CLASS_CODE).collection("messages").doc("msg_1").delete()
  );

  // Admin can delete any message
  await assertSucceeds(
    adminDb.collection("classrooms").doc(CLASS_CODE).collection("messages").doc("msg_1").delete()
  );
});

test("Activities accept scheduledAtMillis and shared courses/submissions accept attachment metadata", async () => {
  await seedClassroomWithStudentA();
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    adminDb.collection("activities").doc("act_sched").set({
      title: "Examen Maths Avancées",
      activityType: "examen",
      subject: "Mathématiques",
      subSection: "Analyse",
      targetLevel: "Avancé",
      format: "video",
      dateLabel: "15 janv. 2027 · 09h00",
      scheduledAtMillis: Date.now() + 86400000,
      durationMinutes: 120,
      description: "Épreuve sur les séries et intégrales généralisées.",
      status: "scheduled",
      createdByUid: "admin_001",
      createdByName: "Admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("shared_courses").doc("c_att").set({
      classroomId: CLASS_CODE,
      authorUid: TEACHER_UID,
      authorName: "Prof. Moreau",
      authorRole: "teacher",
      title: "Support Optique PDF",
      category: "Physique",
      courseFormat: "video",
      summary: "Cours avec pièce jointe PDF.",
      content: "Étude des lentilles minces et de la diffraction lumineuse.",
      keyTakeaway: "1/OA' - 1/OA = 1/f'.",
      attachmentName: "optique_chap1.pdf",
      attachmentMime: "application/pdf",
      teacherUid: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("classrooms").doc(CLASS_CODE).collection("assignments").doc("asg_1").set({
      classroomId: CLASS_CODE,
      authorUid: TEACHER_UID,
      authorName: "Prof. Moreau",
      teacherUid: TEACHER_UID,
      title: "DM Optique",
      subject: "Physique",
      instructions: "Résoudre les exercices 1 à 4 et joindre votre copie.",
      dueDateLabel: "Vendredi",
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    studentADb.collection("classrooms").doc(CLASS_CODE).collection("submissions").doc("sub_1").set({
      classroomId: CLASS_CODE,
      assignmentId: "asg_1",
      assignmentTitle: "DM Optique",
      studentUid: STUDENT_A_UID,
      studentName: "Camille Dupont",
      teacherUid: TEACHER_UID,
      answerText: "Voici ma copie complète en pièce jointe.",
      attachmentName: "copie_camille.pdf",
      attachmentMime: "application/pdf",
      status: "submitted",
      memberUids: [TEACHER_UID, STUDENT_A_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User location sharing validates coordinate bounds and stays private to owner and admin", async () => {
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentBDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    studentADb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Fatou Ndiaye",
      fullName: "Fatou Ndiaye",
      age: 22,
      city: "Abidjan",
      neighborhood: "Cocody",
      employmentStatus: "not_working",
      maritalStatus: "Célibataire",
      role: "student",
      privacyConsentAccepted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid latitude rejected
  await assertFails(
    studentADb.collection("users").doc(STUDENT_A_UID).update({
      latitude: 120.5,
      longitude: -4.0,
      locationShared: true,
      updatedAt: pastDate(2000),
    })
  );

  // Valid approximate coordinates accepted
  await assertSucceeds(
    studentADb.collection("users").doc(STUDENT_A_UID).update({
      latitude: 5.3484,
      longitude: -4.0083,
      locationLabel: "Cocody, Abidjan, Côte d'Ivoire",
      locationShared: true,
      locationUpdatedAtMillis: Date.now() - 1000,
      updatedAt: pastDate(1500),
    })
  );

  // Another student cannot read location PII; admin can
  await assertFails(studentBDb.collection("users").doc(STUDENT_A_UID).get());
  await assertSucceeds(adminDb.collection("users").doc(STUDENT_A_UID).get());
});

test("Study invitations allow create, code preview, friend join, leave, close, and block outsider delete", async () => {
  const hostDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const friendDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_001", {
    email: "g13502661@gmail.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(3000);
  const code = "ETUD-A7K2P";

  await assertSucceeds(
    hostDb.collection("study_invitations").doc(code).set({
      inviteCode: code,
      hostUid: STUDENT_A_UID,
      hostName: "Fatou Ndiaye",
      title: "Révision Analyse L1",
      subject: "Mathématiques",
      studyTopic: "Intégrales généralisées",
      scheduleLabel: "Ce soir à 19h00",
      meetingUrl: "https://meet.jit.si/Savoir-Etude-ETUD-A7K2P",
      invitedByNote: "Apportez vos exercices !",
      participantUids: [STUDENT_A_UID],
      participantNames: ["Fatou Ndiaye"],
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Friend with code can preview (get) but outsider cannot list all
  await assertSucceeds(friendDb.collection("study_invitations").doc(code).get());
  await assertFails(outsiderDb.collection("study_invitations").get());

  // Friend joins invitation
  await assertSucceeds(
    friendDb.collection("study_invitations").doc(code).update({
      participantUids: [STUDENT_A_UID, STUDENT_B_UID],
      participantNames: ["Fatou Ndiaye", "Moussa Sarr"],
      updatedAt: pastDate(2000),
    })
  );

  // Participant can leave
  await assertSucceeds(
    friendDb.collection("study_invitations").doc(code).update({
      participantUids: [STUDENT_A_UID],
      participantNames: ["Fatou Ndiaye"],
      updatedAt: pastDate(1500),
    })
  );

  // Host closes invitation
  await assertSucceeds(
    hostDb.collection("study_invitations").doc(code).update({
      status: "closed",
      updatedAt: pastDate(1000),
    })
  );

  // Friend cannot join closed invitation
  await assertFails(
    friendDb.collection("study_invitations").doc(code).update({
      participantUids: [STUDENT_A_UID, STUDENT_B_UID],
      participantNames: ["Fatou Ndiaye", "Moussa Sarr"],
      updatedAt: pastDate(500),
    })
  );

  // Outsider cannot delete; admin can
  await assertFails(outsiderDb.collection("study_invitations").doc(code).delete());
  await assertSucceeds(adminDb.collection("study_invitations").doc(code).delete());
});


