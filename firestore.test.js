const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mr_123";
const BOB_UID = "bob_mr_456";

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

test("Unauthenticated user cannot read or write any Mr collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Unauth task",
      category: "PERSONAL",
      priority: "MEDIUM",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserProfile: owner create/update succeeds; cross-user, ghost fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Adil",
      email: "adil@example.com",
      addressStyle: "Sir",
      preferredLanguage: "Hinglish",
      hinglishScript: "Devanagari",
      proactivityLevel: "NORMAL",
      aiModelTier: "AUTO",
      privacyMode: false,
      fairPlayEnabled: true,
      orbPreset: "Aurora",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "Hindi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mutating immutable createdAt fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listing users collection fails
  await assertFails(aliceDb.collection("users").get());

  // Tampered future timestamp fails
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      addressStyle: "Sir",
      preferredLanguage: "English",
      proactivityLevel: "LOW",
      privacyMode: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Memories subcollection: owner CRUD & list succeed; @DocumentId key & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      category: "PERSONAL_PREFERENCES",
      text: "Prefers concise Hinglish replies.",
      source: "manual",
      importance: 4,
      sensitivity: "NORMAL",
      approved: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").update({
      approved: true,
      importance: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Forbidden id field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      id: "mem_2",
      userId: ALICE_UID,
      category: "USER_GOALS",
      text: "Extra id",
      source: "manual",
      importance: 3,
      sensitivity: "NORMAL",
      approved: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user list and get denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").get()
  );
});

test("DailyTasks subcollection: Kotlin create/update/list succeed; invalid enum fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Record YouTube gaming review",
      notes: "Focus on Free Fire MAX HUD settings",
      category: "CONTENT",
      priority: "HIGH",
      status: "PENDING",
      dueLabel: "Today 6:00 PM",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad").set({
      userId: ALICE_UID,
      title: "Invalid category",
      category: "UNKNOWN",
      priority: "HIGH",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Conversations, GameSessions, and Workflows subcollections enforce ownership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").set({
      userId: ALICE_UID,
      role: "ASSISTANT",
      displayText: "जी Sir, आज आपके 3 काम बाकी हैं।",
      speechText: "Ji Sir, aaj aapke teen kaam baaki hain.",
      lang: "hi-IN",
      mode: "PERSONAL_ASSISTANT",
      sources: ["https://developer.android.com"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameSessions").doc("game_1").set({
      userId: ALICE_UID,
      gameName: "Free Fire MAX",
      modeLabel: "Clash Squad",
      placement: 1,
      eliminations: 7,
      notes: "Improved zone rotation timing.",
      coachingSummary: "Keep holding high ground before final shrink.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workflows").doc("wf_1").set({
      userId: ALICE_UID,
      name: "Morning Brief Check",
      triggerLabel: "Manual",
      stepsSummary: "Check battery -> Read pending tasks",
      status: "IDLE",
      repeatIntervalSec: 0,
      maxIterations: 1,
      completedIterations: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workflows").doc("wf_1").update({
      status: "COMPLETED",
      completedIterations: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gameSessions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workflows").get()
  );
});
