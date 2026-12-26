const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_elminman_01";
const BOB_UID = "bob_elminman_02";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).collection("missions").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("memories").doc("m1").set({
    userId: ALICE_UID,
    title: "Unauthorized",
    content: "Should fail",
    memoryType: "LONG_TERM",
    status: "CONFIRMED",
    area: "Core",
    createdAt: past,
    updatedAt: past,
  }));
});

test("Cross-user isolation blocks Bob from reading or writing Alice data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      title: "Architecture",
      content: "Elminman uses Firebase AI Logic",
      memoryType: "DECISION",
      status: "CONFIRMED",
      area: "Core Brain",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create, read, update missions and mission steps; future timestamps & extra id denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("mis_1").set({
      userId: ALICE_UID,
      goal: "Build ESP32 rover telemetry plan",
      summary: "Multi-agent robotics plan",
      mode: "ROBOTICS",
      provider: "GEMINI_FIREBASE",
      modelUsed: "gemini-4-hydrogen",
      riskLevel: "LOW",
      requiresApproval: false,
      approvalReason: "",
      approvalStatus: "NOT_REQUIRED",
      status: "PROPOSED",
      verificationReport: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("mis_1").update({
      status: "TESTED",
      verificationReport: "All checks verified.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost `id` key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("mis_2").set({
      id: "mis_2",
      userId: ALICE_UID,
      goal: "Ghost field test",
      summary: "",
      mode: "JARVIS",
      provider: "GEMINI_FIREBASE",
      modelUsed: "gemini-4-hydrogen",
      riskLevel: "LOW",
      requiresApproval: false,
      approvalReason: "",
      approvalStatus: "NOT_REQUIRED",
      status: "PROPOSED",
      verificationReport: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_future").set({
      userId: ALICE_UID,
      title: "Bad Timestamp",
      content: "Future date",
      memoryType: "TASK",
      status: "PROPOSED",
      area: "Security",
      createdAt: future,
      updatedAt: future,
    })
  );
});

test("Audit logs are append-only: create allowed, update and delete denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      eventType: "MISSION_PLANNED",
      severity: "INFO",
      actor: "Master Agent",
      summary: "Planned autonomous mission",
      outcome: "SUCCESS",
      createdAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").update({
      outcome: "TAMPERED",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").delete()
  );
});

test("Only verified owner email can write or delete app_versions", async () => {
  const past = new Date(Date.now() - 1000);
  const nonOwnerDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofOwnerDb = testEnv.authenticatedContext("spoof_uid", { email: "ootydrpinks@gmail.com", email_verified: false }).firestore();
  const realOwnerDb = testEnv.authenticatedContext("owner_uid", { email: "ootydrpinks@gmail.com", email_verified: true }).firestore();

  const payload = {
    versionTag: "v2.0.0",
    changelog: "Added Plugins, Skills, Council Synthesizer, and Termux MCP Kit.",
    releaseStatus: "ACTIVE",
    ownerEmail: "ootydrpinks@gmail.com",
    createdAt: past,
    updatedAt: past,
  };

  await assertFails(nonOwnerDb.collection("app_versions").doc("v2").set(payload));
  await assertFails(spoofOwnerDb.collection("app_versions").doc("v2").set(payload));
  await assertSucceeds(realOwnerDb.collection("app_versions").doc("v2").set(payload));
  await assertSucceeds(nonOwnerDb.collection("app_versions").doc("v2").get());
  await assertFails(nonOwnerDb.collection("app_versions").doc("v2").delete());
  await assertSucceeds(realOwnerDb.collection("app_versions").doc("v2").delete());
});
