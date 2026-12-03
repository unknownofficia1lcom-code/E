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

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("purchases").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      email: "unauth@example.com",
      preferredGateway: "STRIPE",
      totalSpentCents: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update user profile; cross-user and ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Motion",
      email: "alice@example.com",
      preferredGateway: "STRIPE",
      totalSpentCents: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredGateway: "PAYPAL",
      totalSpentCents: 1499,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject Bob reading or writing Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredGateway: "PAYPAL",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cart, purchases, orders, and studio projects enforce ownership, schema, and 5MB cap", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Cart create, list, delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("xml_velocity_pro").set({
      userId: ALICE_UID,
      productId: "xml_velocity_pro",
      quantity: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );

  // Purchase create & immutability
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("purchases").doc("xml_velocity_pro").set({
      userId: ALICE_UID,
      productId: "xml_velocity_pro",
      productTitle: "Velocity Warp XML Pack",
      category: "XML_FILE",
      priceCents: 999,
      paymentMethod: "STRIPE",
      transactionRef: "pi_test_12345",
      fileSizeMb: 2.4,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("purchases").doc("xml_velocity_pro").update({
      priceCents: 0,
    })
  );

  // Order create & immutability
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1001").set({
      userId: ALICE_UID,
      productIds: ["xml_velocity_pro"],
      subtotalCents: 999,
      currency: "USD",
      paymentMethod: "PAYPAL",
      gatewayStatus: "CAPTURED",
      transactionRef: "PAYID-998877",
      lastFour: "PayPal",
      itemCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Studio project within 5MB limit succeeds; > 5MB rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Cyber Drift Edit",
      presetId: "preset_neon_velocity",
      presetName: "Neon Velocity 5MB",
      aspectRatio: "9:16",
      bpm: 128,
      durationSec: 8,
      photoCount: 4,
      xmlSizeBytes: 18420,
      amprojSizeBytes: 3120400,
      videoPath: "/data/user/0/app/files/exports/cyber.mp4",
      xmlPath: "/data/user/0/app/files/exports/cyber.xml",
      amprojPath: "/data/user/0/app/files/exports/cyber.amproj",
      xmlPreview: "<scene title=\"Cyber Drift Edit\"/>",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_oversize").set({
      userId: ALICE_UID,
      title: "Too Big",
      presetId: "preset_neon_velocity",
      presetName: "Neon Velocity 5MB",
      aspectRatio: "9:16",
      bpm: 128,
      durationSec: 8,
      photoCount: 4,
      xmlSizeBytes: 18420,
      amprojSizeBytes: 6000000, // Exceeds 5MB limit (5242880)
      videoPath: "",
      xmlPath: "",
      amprojPath: "",
      xmlPreview: "<scene/>",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_future").set({
      userId: ALICE_UID,
      title: "Future",
      presetId: "preset_neon_velocity",
      presetName: "Neon Velocity 5MB",
      aspectRatio: "9:16",
      bpm: 128,
      durationSec: 8,
      photoCount: 4,
      xmlSizeBytes: 18420,
      amprojSizeBytes: 100000,
      videoPath: "",
      xmlPath: "",
      amprojPath: "",
      xmlPreview: "<scene/>",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
