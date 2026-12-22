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

test("Unauthenticated users cannot read or write habits, goals, or meta", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("habits").doc("h1").set({
      monthKey: "Jan",
      name: "Read 10 pages",
      target: 31,
      sortOrder: 0,
      completedDays: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meta").doc("settings").get());
});

test("Owner can create, list, edit, toggle, and delete habits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const habitRef = aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("jan_h1");

  await assertSucceeds(
    habitRef.set({
      monthKey: "Jan",
      name: "Wake up by 6 AM",
      target: 31,
      sortOrder: 0,
      completedDays: [1, 2],
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches repository query
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").get());

  // Partial update: edit name, target, and completedDays
  await assertSucceeds(
    habitRef.update({
      name: "Wake up by 5:30 AM",
      target: 28,
      completedDays: [1, 2, 3],
      updatedAt: updated,
    })
  );

  // Reject immutable monthKey mutation
  await assertFails(habitRef.update({ monthKey: "Feb", updatedAt: updated }));

  // Reject immutable createdAt mutation
  await assertFails(habitRef.update({ createdAt: updated, updatedAt: updated }));

  // Reject ghost field on update
  await assertFails(habitRef.update({ isAdmin: true, updatedAt: updated }));

  // Reject future timestamp
  await assertFails(habitRef.update({ name: "Test", updatedAt: new Date(Date.now() + 60000) }));

  // Delete succeeds
  await assertSucceeds(habitRef.delete());
});

test("Habit validation rejects invalid payloads and @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("habits");

  await assertFails(
    col.doc("bad_id_field").set({
      id: "bad_id_field",
      monthKey: "Jan",
      name: "Workout",
      target: 22,
      sortOrder: 0,
      completedDays: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    col.doc("bad_month").set({
      monthKey: "January",
      name: "Workout",
      target: 22,
      sortOrder: 0,
      completedDays: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    col.doc("empty_name").set({
      monthKey: "Feb",
      name: "",
      target: 20,
      sortOrder: 0,
      completedDays: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    col.doc("bad_target").set({
      monthKey: "Feb",
      name: "Workout",
      target: 45,
      sortOrder: 0,
      completedDays: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, list, edit, toggle, and delete monthly goals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const goalRef = aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("jan_g1");

  await assertSucceeds(
    goalRef.set({
      monthKey: "Jan",
      text: "Finish 2 books",
      done: false,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("goals").get());

  // Edit goal text and completion
  await assertSucceeds(
    goalRef.update({
      text: "Finish 3 books",
      done: true,
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(goalRef.update({ priority: "high", updatedAt: updated }));

  // Delete succeeds
  await assertSucceeds(goalRef.delete());
});

test("Owner can manage tracker meta document", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const metaRef = aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("settings");

  await assertSucceeds(
    metaRef.set({
      seeded: true,
      activeTab: "Jan",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    metaRef.update({
      activeTab: "Overview",
      updatedAt: updated,
    })
  );

  await assertFails(
    metaRef.update({
      activeTab: "NotValidLongTabName",
      updatedAt: updated,
    })
  );
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).collection("habits").doc("b_h1").set({
      monthKey: "Jan",
      name: "Bob's habit",
      target: 20,
      sortOrder: 0,
      completedDays: [1],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).collection("goals").doc("b_g1").set({
      monthKey: "Jan",
      text: "Bob's goal",
      done: false,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobHabit = aliceDb.collection("users").doc(BOB_UID).collection("habits").doc("b_h1");
  const bobGoal = aliceDb.collection("users").doc(BOB_UID).collection("goals").doc("b_g1");

  await assertFails(bobHabit.get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("habits").get());
  await assertFails(bobHabit.update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobHabit.delete());
  await assertFails(bobGoal.get());
  await assertFails(bobGoal.delete());
});
