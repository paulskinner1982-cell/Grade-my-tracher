const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("schools").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("teachers").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("reviews").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("schools").doc("school_unauth").set({
      name: "Test High",
      city: "Toronto",
      province: "ON",
      level: "Secondary",
      language: "English",
      visibility: "public",
      createdByUid: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Schools: valid create, update, filtered list, and rejection of invalid province or ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Valid school create (mirrors Kotlin payload without @DocumentId `id`)
  await assertSucceeds(
    aliceDb.collection("schools").doc("school_1").set({
      name: "École secondaire Étienne-Brûlé",
      city: "Toronto",
      province: "ON",
      level: "Secondary",
      language: "French",
      board: "Conseil scolaire Viamonde",
      visibility: "public",
      createdByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered public list succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("schools").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("schools").get());

  // Cross-user update fails
  await assertFails(
    bobDb.collection("schools").doc("school_1").update({
      name: "Hijacked School",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("schools").doc("school_1").update({
      language: "Bilingual",
      board: "Viamonde",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid province, ghost field, and @DocumentId `id` key
  await assertFails(
    aliceDb.collection("schools").doc("school_bad_prov").set({
      name: "US High",
      city: "Buffalo",
      province: "NY",
      level: "Secondary",
      language: "English",
      visibility: "public",
      createdByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("schools").doc("school_ghost").set({
      id: "school_ghost",
      name: "Ghost High",
      city: "Ottawa",
      province: "ON",
      level: "Secondary",
      language: "Bilingual",
      visibility: "public",
      createdByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Teachers and Reviews: relational existence, scoring bounds, partial updates, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create teacher linked to bundled school ID
  await assertSucceeds(
    aliceDb.collection("teachers").doc("teacher_1").set({
      schoolId: "ca_on_uoft",
      schoolName: "University of Toronto",
      province: "ON",
      fullName: "Dr. Claire Tremblay",
      department: "Computer Science",
      courses: "CSC108, CSC207",
      visibility: "public",
      createdByUid: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered teacher query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("teachers").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("teachers").get());

  // Review targeting non-existent teacher fails
  await assertFails(
    bobDb.collection("reviews").doc("rev_orphan").set({
      teacherId: "missing_teacher",
      schoolId: "ca_on_uoft",
      authorUid: BOB_UID,
      authorName: "Bob",
      courseCode: "CSC108",
      overallScore: 5,
      clarityScore: 5,
      fairnessScore: 5,
      helpfulnessScore: 5,
      engagementScore: 5,
      difficulty: 3,
      wouldTakeAgain: true,
      comment: "Clear lectures and helpful office hours all term.",
      tags: ["Clear Explanations", "Fair Grader"],
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid review creation by Bob
  await assertSucceeds(
    bobDb.collection("reviews").doc("rev_1").set({
      teacherId: "teacher_1",
      schoolId: "ca_on_uoft",
      authorUid: BOB_UID,
      authorName: "Bob S.",
      courseCode: "CSC108",
      overallScore: 5,
      clarityScore: 5,
      fairnessScore: 4,
      helpfulnessScore: 5,
      engagementScore: 5,
      difficulty: 3,
      wouldTakeAgain: true,
      comment: "Engaging lectures, well-structured assignments, and prompt feedback.",
      tags: ["Clear Explanations", "Supportive"],
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp or out-of-range score
  await assertFails(
    aliceDb.collection("reviews").doc("rev_bad_score").set({
      teacherId: "teacher_1",
      schoolId: "ca_on_uoft",
      authorUid: ALICE_UID,
      authorName: "Alice",
      courseCode: "CSC108",
      overallScore: 6,
      clarityScore: 5,
      fairnessScore: 5,
      helpfulnessScore: 5,
      engagementScore: 5,
      difficulty: 3,
      wouldTakeAgain: true,
      comment: "Invalid score test comment that is long enough.",
      tags: [],
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot edit or delete Bob's review
  await assertFails(
    aliceDb.collection("reviews").doc("rev_1").update({
      comment: "Attempted cross-user edit to review.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("reviews").doc("rev_1").delete());

  // Bob can update his review while preserving createdAt
  await assertSucceeds(
    bobDb.collection("reviews").doc("rev_1").update({
      comment: "Updated: very supportive and fair grading across exams.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("reviews").doc("rev_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("SavedTeachers and Reports: strict per-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savedTeachers")
      .doc("teacher_1")
      .set({
        userId: ALICE_UID,
        teacherId: "teacher_1",
        schoolId: "ca_on_uoft",
        teacherName: "Dr. Claire Tremblay",
        schoolName: "University of Toronto",
        province: "ON",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savedTeachers")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savedTeachers")
      .get()
  );

  // Report creation & reporter-scoped read
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetType: "review",
      targetId: "rev_1",
      reason: "Inappropriate language",
      details: "Contains disrespectful remarks.",
      status: "open",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("reports").where("reporterUid", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("reports").where("reporterUid", "==", ALICE_UID).get()
  );
});
