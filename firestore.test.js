const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_physica_123";
const BOB_UID = "bob_physica_456";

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

test("Unauthenticated user cannot read or write profiles or bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("Owner can create, read, and partially update FREE profile while blocking escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Dr. Alice",
      email: "alice@example.com",
      planTier: "FREE",
      focusArea: "ASTROPHYSICS",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Kepler",
      bio: "Studying gravitational waves",
      institution: "Observatory Lab",
      focusArea: "RELATIVITY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot escalate planTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "PRO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot mutate createdAt or email
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "spoof@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Reject future timestamp and invalid profile creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 60000);
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      createdAt: future,
      updatedAt: future,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "PRO",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's profile", async () => {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
});

test("Bookmarks CRUD matches owner isolation and schema rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Create law bookmark
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("law_newton_2").set({
      userId: ALICE_UID,
      itemId: "newton_2",
      itemType: "LAW",
      title: "Newton's Second Law",
      formula: "F = m · a",
      createdAt: now,
    })
  );

  // List own bookmarks
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());

  // Cannot include @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("law_extra").set({
      id: "law_extra",
      userId: ALICE_UID,
      itemId: "newton_3",
      itemType: "LAW",
      title: "Newton's Third Law",
      createdAt: now,
    })
  );

  // Cross-user read/list/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("law_newton_2").delete());

  // Owner can delete own bookmark
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("law_newton_2").delete());
});

test("Saved calculations CRUD enforces owner isolation and schema rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const validCalc = {
    userId: ALICE_UID,
    expression: "1 * c^2",
    result: "8.98755179×10^16",
    useDegrees: false,
    title: "Rest energy of 1 kg",
    createdAt: now,
  };

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_1").set(validCalc)
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_calculations").get());

  // Valid create & list by owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_1").set(validCalc)
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations").get());

  // Optional title omitted is allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_2").set({
      userId: ALICE_UID,
      expression: "2 * pi * sqrt(1 / 9.81)",
      result: "2.00606668",
      useDegrees: true,
      createdAt: now,
    })
  );

  // Reject ghost field / @DocumentId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_bad").set({
      ...validCalc,
      id: "calc_bad",
    })
  );

  // Reject updates (immutable)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_1").update({
      result: "42",
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_calculations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_1").delete());

  // Owner delete allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations").doc("calc_1").delete()
  );
});

test("Saved graphs CRUD enforces owner isolation, viewport bounds, and schema rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const validGraph = {
    userId: ALICE_UID,
    title: "Wave Packet",
    equations: ["exp(-0.15*x^2)*cos(4*x)", "exp(-0.15*x^2)"],
    xMin: -7.0,
    xMax: 7.0,
    yMin: -1.6,
    yMax: 1.6,
    paramA: 1.5,
    paramB: 2.0,
    paramK: 0.25,
    useDegrees: false,
    createdAt: now,
  };

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_1").set(validGraph)
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_graphs").get());

  // Valid create & list by owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_1").set(validGraph)
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_graphs").get());

  // Reject inverted viewport bounds
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_bad_bounds").set({
      ...validGraph,
      xMin: 5.0,
      xMax: -5.0,
    })
  );

  // Reject empty equations list
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_empty_eq").set({
      ...validGraph,
      equations: [],
    })
  );

  // Reject more than 5 equations
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_too_many").set({
      ...validGraph,
      equations: ["x", "x^2", "sin(x)", "cos(x)", "tan(x)", "exp(x)"],
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_graphs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_1").delete());

  // Owner delete allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_graphs").doc("graph_1").delete()
  );
});
