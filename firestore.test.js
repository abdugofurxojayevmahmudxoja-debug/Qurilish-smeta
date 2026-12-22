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

test("Unauthenticated users cannot read or write profiles, projects, or roles", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("user_roles").get());
  await assertFails(unauth.collection("products").where("status", "==", "active").get());
});

test("Owner can manage own projects and estimates, but cannot access another user's", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "120 m2 Brick House",
      houseType: "1-story brick",
      region: "Tashkent city",
      totalAreaM2: 120,
      status: "planning",
      demoFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").get());
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_bad").set({
    id: "proj_bad",
    userId: ALICE_UID,
    name: "Bad",
    houseType: "1-story brick",
    region: "Tashkent city",
    totalAreaM2: 120,
    status: "planning",
    demoFlag: false,
    createdAt: ts,
    updatedAt: ts,
  }));
});

test("Users CANNOT self-verify usta role or self-assign admin; verified admin CAN approve", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof", {
    email: "abdugofurxojayevmahmudxoja@gmail.com",
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: "abdugofurxojayevmahmudxoja@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 5000);

  // Self-verifying usta must fail
  await assertFails(
    alice.collection("user_roles").doc("role_1").set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "usta",
      status: "verified",
      tier: "standard",
      requestedAt: ts,
    })
  );

  // Unverified usta request succeeds
  await assertSucceeds(
    alice.collection("user_roles").doc("role_1").set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "usta",
      status: "unverified",
      tier: "standard",
      requestedAt: ts,
    })
  );

  // Alice cannot approve herself; spoofed unverified email cannot approve either
  await assertFails(alice.collection("user_roles").doc("role_1").update({ status: "verified" }));
  await assertFails(spoofAdmin.collection("user_roles").doc("role_1").update({ status: "verified" }));

  // Verified admin can approve with rating and tier
  await assertSucceeds(
    realAdmin.collection("user_roles").doc("role_1").update({
      status: "verified",
      rating: 4.8,
      tier: "silver",
      approvedBy: ADMIN_UID,
      approvedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Tracking stage cannot close as done without evidenceNote", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const ref = alice.collection("users").doc(ALICE_UID).collection("tracking_stages").doc("s1");

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      projectId: "proj_1",
      stageCode: "S1",
      progressPct: 50,
      status: "in_progress",
      plannedQty: 45,
      updatedAt: ts,
    })
  );

  await assertFails(ref.update({ status: "done", progressPct: 100, updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(ref.update({
    status: "done",
    progressPct: 100,
    evidenceNote: "Trench depth 1.2m photo uploaded",
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Filtered marketplace and listing queries succeed; unfiltered list fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(alice.collection("products").where("status", "==", "active").get());
  await assertSucceeds(alice.collection("listings").where("status", "==", "open").get());
  await assertFails(alice.collection("products").get());
  await assertFails(alice.collection("listings").get());
});
