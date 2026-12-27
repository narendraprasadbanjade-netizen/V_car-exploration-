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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Wild Explorer",
    credits: 600,
    selectedVehicleId: "apex_gt",
    selectedAquaticId: "azure_dolphin",
    selectedPaintHex: 0xFFFFB347,
    qualityPresetName: "HIGH",
    totalOdometerKm: 12.5,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleSave(ts) {
  return {
    slotName: "Slot 1",
    gameModeId: "free_roam",
    activeVehicleId: "apex_gt",
    activeAquaticId: "azure_dolphin",
    playerX: 120.0,
    playerY: 260.0,
    fuel: 58.2,
    health: 95.0,
    odometerKm: 14.3,
    credits: 600,
    timeOfDayHours: 16.5,
    weatherName: "CLEAR",
    aquaticActive: false,
    worldSeed: 20261226,
    sha256Checksum: "abc123def456",
    createdAt: ts,
    updatedAt: ts,
  };
}

const OWNER_EMAIL = "narendraprasadbanjade@gmail.com";

function ownerDb() {
  return testEnv.authenticatedContext(ALICE_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
}

function otherUserDb() {
  return testEnv.authenticatedContext(BOB_UID, {
    email: "visitor@example.com",
    email_verified: true,
  }).firestore();
}

test("Unauthenticated users cannot read or write profiles or saves", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").set(sampleSave(ts)));
});

test("Verified main owner can create, read, and partially update profile; rejects ghost fields & future timestamps", async () => {
  const aliceDb = ownerDb();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 850,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 900,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Unverified owner email or non-owner Google account is denied everywhere", async () => {
  const ts = new Date(Date.now() - 4000);
  const unverifiedOwnerDb = testEnv.authenticatedContext(ALICE_UID, {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const bobDb = otherUserDb();

  await assertFails(unverifiedOwnerDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts)));
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(sampleProfile(BOB_UID, ts)));
  await assertFails(bobDb.collection("users").doc(BOB_UID).get());
});

test("Owner isolation blocks cross-user reads and writes on saveSlots, missions, vehicles", async () => {
  const ts = new Date(Date.now() - 4000);
  const aliceDb = ownerDb();
  const bobDb = otherUserDb();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").set(sampleSave(ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").delete());

  // Reject extra @DocumentId 'id' key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_2").set({
      ...sampleSave(ts),
      id: "slot_2",
    })
  );

  // Mission progress valid create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("m_city_express").set({
      completed: true,
      bestTimeSec: 42.5,
      attempts: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("missions").get()
  );

  // Vehicle ownership valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("apex_gt").set({
      unlocked: true,
      paintColorHex: 0xFFFFB347,
      fuel: 64.0,
      health: 100.0,
      odometerKm: 0.0,
      maintenanceScore: 100.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("apex_gt").get()
  );
});
