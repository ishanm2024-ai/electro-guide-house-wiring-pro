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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated users cannot read or write projects, catalog, or announcements", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(db.collection("catalog_materials").get());
  await assertFails(db.collection("announcements").get());
});

test("Owner can create, list, update, and delete own project matching Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const projectRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_001");

  await assertSucceeds(
    projectRef.set({
      userId: ALICE_UID,
      name: "Colombo Residence",
      clientName: "Nimal Perera",
      location: "Kottawa",
      status: "DRAFT",
      phaseType: "SINGLE_PHASE",
      supplyVoltage: 230,
      wallHeightFt: 10,
      floorCount: 1,
      verticalDropAllowanceFt: 8,
      switchDropAllowanceFt: 5,
      wastagePercent: 10,
      notes: "3 bedroom house",
      planPayload: "{}",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());

  await assertSucceeds(
    projectRef.update({
      name: "Colombo Residence Rev 2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_ghost").set({
      id: "proj_ghost",
      userId: ALICE_UID,
      name: "Bad",
      status: "DRAFT",
      phaseType: "SINGLE_PHASE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user immutable createdAt tamper
  await assertFails(
    projectRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(projectRef.delete());
});

test("Cross-user isolation blocks Bob from accessing Alice's project", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("projects").doc("proj_a").set({
      userId: ALICE_UID,
      name: "Alice Private",
      status: "ACTIVE",
      phaseType: "THREE_PHASE",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_a").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_a").delete());
});

test("Admin security: non-admin and unverified admin email cannot write catalog or announcements", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof", { email: "housewiringpro@gmail.com", email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "housewiringpro@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  const matPayload = {
    name: "2.5mm² PVC Wire",
    nameSi: "2.5mm² වයර්",
    category: "Cables & Wires",
    unit: "Coil (100m)",
    unitPrice: 0,
    specNotes: "SLS certified",
    updatedAt: now,
  };

  await assertFails(bobDb.collection("catalog_materials").doc("mat_w_25").set(matPayload));
  await assertFails(spoofDb.collection("catalog_materials").doc("mat_w_25").set(matPayload));
  await assertSucceeds(adminDb.collection("catalog_materials").doc("mat_w_25").set(matPayload));
  await assertSucceeds(bobDb.collection("catalog_materials").get());

  // Non-admin cannot self-assign admin document
  await assertFails(bobDb.collection("admins").doc(BOB_UID).set({ role: "admin" }));

  // Announcement test
  await assertFails(bobDb.collection("announcements").doc("ann_1").set({
    title: "Fake",
    message: "Unauthorized",
    severity: "INFO",
    createdAt: now,
  }));
  await assertSucceeds(adminDb.collection("announcements").doc("ann_1").set({
    title: "Standards Update",
    message: "Review updated SLS wiring tables.",
    severity: "INFO",
    createdAt: now,
  }));
});
