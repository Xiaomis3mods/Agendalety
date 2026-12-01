const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_leticia_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validEntryPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Audiencia preliminar civil",
    description: "Presentar escrito de pruebas y expediente completo",
    category: "TRABAJO",
    entryType: "AUDIENCIA",
    caseNumber: "134/26",
    legalSubject: "Civil",
    courtOrLocation: "Juzgado 4 Civil",
    clientName: "Carlos Pérez",
    clientPhone: "+53 55551234",
    dateEpochDay: 20787,
    timeMinutes: 600,
    reminderMinutesBefore: 60,
    completed: false,
    urgent: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated user cannot read or write entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("entries").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("entry-1")
      .set(validEntryPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, read, list, toggle completion, update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("entry-uuid-1");

  await assertSucceeds(docRef.set(validEntryPayload(ALICE_UID)));
  await assertSucceeds(docRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("entries").get());

  // Partial update: toggle completed
  await assertSucceeds(
    docRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Full edit preserving createdAt and userId (including REUNION type and 3-day reminder)
  await assertSucceeds(
    docRef.update({
      title: "Reunión preparatoria con cliente",
      description: "Revisión final",
      category: "TRABAJO",
      entryType: "REUNION",
      caseNumber: "134/26",
      legalSubject: "Mercantil",
      courtOrLocation: "Bufete",
      clientName: "Carlos Pérez",
      clientPhone: "+53 55551234",
      dateEpochDay: 20788,
      timeMinutes: 660,
      reminderMinutesBefore: 4320,
      completed: false,
      urgent: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Cross-user access is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("entries")
      .doc("bob-entry-1")
      .set(validEntryPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("entries").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("entries").doc("bob-entry-1").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("entries").doc("bob-entry-1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("entries").doc("bob-entry-1").delete());
});

test("Shadow fields, @DocumentId 'id' leakage, future timestamps, and immutable mutations are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entriesCol = aliceDb.collection("users").doc(ALICE_UID).collection("entries");

  // Reject 'id' field in payload
  await assertFails(
    entriesCol.doc("entry-bad-id").set(validEntryPayload(ALICE_UID, { id: "entry-bad-id" }))
  );

  // Reject ghost field
  await assertFails(
    entriesCol.doc("entry-ghost").set(validEntryPayload(ALICE_UID, { isAdmin: true }))
  );

  // Reject invalid category / entryType
  await assertFails(
    entriesCol.doc("entry-bad-cat").set(validEntryPayload(ALICE_UID, { category: "OTRO" }))
  );
  await assertFails(
    entriesCol.doc("entry-bad-type").set(validEntryPayload(ALICE_UID, { entryType: "OTRO" }))
  );

  // Reject future timestamp
  await assertFails(
    entriesCol.doc("entry-future").set(validEntryPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Create valid entry then reject createdAt modification on update
  const validRef = entriesCol.doc("entry-immutable");
  await assertSucceeds(validRef.set(validEntryPayload(ALICE_UID)));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
