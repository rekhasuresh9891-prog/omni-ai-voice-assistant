const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: cannot read or write preferences or sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      sourceLanguageCode: "hi-IN",
      targetLanguageCode: "en-IN",
      durationSeconds: 30,
      turnCount: 2,
      lastPreview: "Hello",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: valid UserPreferences create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Sharma",
      preferredSourceCode: "auto",
      preferredTargetCode: "en-IN",
      autoSpeak: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredSourceCode: "hi-IN",
      preferredTargetCode: "ta-IN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid CallSessionRecord create, list, update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty list query should succeed (no existing() check in allow list)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_001").set({
      userId: ALICE_UID,
      title: "Hindi -> English Delivery Call",
      sourceLanguageCode: "hi-IN",
      targetLanguageCode: "en-IN",
      durationSeconds: 124,
      turnCount: 6,
      lastPreview: "I have arrived at Gate 3 with your parcel.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_001").update({
      durationSeconds: 180,
      turnCount: 8,
      lastPreview: "Thank you, leaving it at the lobby desk.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject unexpected @DocumentId `id` field inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_002").set({
      id: "sess_002",
      userId: ALICE_UID,
      title: "Bad Session",
      sourceLanguageCode: "hi-IN",
      targetLanguageCode: "en-IN",
      durationSeconds: 10,
      turnCount: 1,
      lastPreview: "Hi",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_001").delete()
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's preferences or sessions", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredSourceCode: "ta-IN",
      preferredTargetCode: "en-US",
      autoSpeak: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").set({
      userId: BOB_UID,
      title: "Bob Call",
      sourceLanguageCode: "ta-IN",
      targetLanguageCode: "en-US",
      durationSeconds: 45,
      turnCount: 3,
      lastPreview: "Vanakkam",
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_sess").delete()
  );
});

test("Validation bounds: future timestamps and oversized fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 60000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_future").set({
      userId: ALICE_UID,
      title: "Future Session",
      sourceLanguageCode: "hi-IN",
      targetLanguageCode: "en-IN",
      durationSeconds: 10,
      turnCount: 1,
      lastPreview: "Test",
      createdAt: future,
      updatedAt: future,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_bad_dur").set({
      userId: ALICE_UID,
      title: "Negative Duration",
      sourceLanguageCode: "hi-IN",
      targetLanguageCode: "en-IN",
      durationSeconds: -5,
      turnCount: 1,
      lastPreview: "Test",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
