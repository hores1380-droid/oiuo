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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated user cannot read or write any Roozaneh collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/activities`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/sleepLogs`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/shoppingItems`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/workouts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/activities`).doc("act_1").set({
      userId: ALICE_UID,
      title: "Hack",
      category: "WORK",
      dateKey: "2026-12-25",
      priority: "NORMAL",
      completed: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user access is denied across collections", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection(`users/${BOB_UID}/activities`).doc("act_bob").set({
      userId: BOB_UID,
      title: "Bob Task",
      category: "WORK",
      dateKey: "2026-12-25",
      priority: "HIGH",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection(`users/${BOB_UID}/transactions`).doc("tx_bob").set({
      userId: BOB_UID,
      title: "Bob Salary",
      txType: "INCOME",
      category: "SALARY",
      amount: 50000000,
      dateKey: "2026-12-25",
      weekStartKey: "2026-12-19",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/activities`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/activities`).doc("act_bob").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/activities`).doc("act_bob").update({
      completed: true,
      updatedAt: pastDate(),
    })
  );
  await assertFails(aliceDb.collection(`users/${BOB_UID}/transactions`).get());
});

test("SleepLog create, partial update, validation & ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const col = aliceDb.collection(`users/${ALICE_UID}/sleepLogs`);

  // Empty list allowed for owner
  await assertSucceeds(col.get());

  // Valid create matching Kotlin payload (no id, no null note)
  await assertSucceeds(
    col.doc("sleep_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      bedtime: "23:30",
      wakeTime: "07:00",
      durationMinutes: 450,
      quality: 4,
      note: "خواب آرام",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update
  await assertSucceeds(
    col.doc("sleep_1").update({
      quality: 5,
      updatedAt: pastDate(),
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    col.doc("sleep_1").update({
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("sleep_future").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      bedtime: "23:00",
      wakeTime: "07:00",
      durationMinutes: 480,
      quality: 4,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: pastDate(),
    })
  );

  // Reject extra `id` field (@DocumentId parity)
  await assertFails(
    col.doc("sleep_bad_id").set({
      id: "sleep_bad_id",
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      bedtime: "23:00",
      wakeTime: "07:00",
      durationMinutes: 480,
      quality: 4,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid quality score
  await assertFails(
    col.doc("sleep_bad_q").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      bedtime: "23:00",
      wakeTime: "07:00",
      durationMinutes: 480,
      quality: 9,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("ShoppingItem create, toggle purchased, and invalid enum rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const col = aliceDb.collection(`users/${ALICE_UID}/shoppingItems`);

  await assertSucceeds(
    col.doc("shop_1").set({
      userId: ALICE_UID,
      title: "شیر و نان",
      category: "GROCERIES",
      quantity: "۲ عدد",
      estimatedPrice: 120000,
      purchased: false,
      priority: "HIGH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    col.doc("shop_1").update({
      purchased: true,
      updatedAt: pastDate(),
    })
  );

  // Ghost field rejected
  await assertFails(
    col.doc("shop_1").update({
      isAdmin: true,
      updatedAt: pastDate(),
    })
  );

  // Wrong category enum rejected
  await assertFails(
    col.doc("shop_2").set({
      userId: ALICE_UID,
      title: "Test",
      category: "INVALID_CAT",
      quantity: "1",
      estimatedPrice: 1000,
      purchased: false,
      priority: "NORMAL",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Workout & DailyActivity create, update, and delete succeed for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  const wCol = aliceDb.collection(`users/${ALICE_UID}/workouts`);
  await assertSucceeds(
    wCol.doc("w_1").set({
      userId: ALICE_UID,
      title: "پیاده‌روی صبحگاهی",
      workoutType: "WALKING",
      dateKey: "2026-12-25",
      durationMinutes: 45,
      calories: 210,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    wCol.doc("w_1").update({
      completed: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(wCol.doc("w_1").delete());

  const aCol = aliceDb.collection(`users/${ALICE_UID}/activities`);
  await assertSucceeds(
    aCol.doc("a_1").set({
      userId: ALICE_UID,
      title: "مطالعه کتاب",
      category: "STUDY",
      dateKey: "2026-12-25",
      timeSlot: "20:00",
      priority: "NORMAL",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aCol.doc("a_1").update({
      completed: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(aCol.doc("a_1").delete());
});

test("Transaction & UserGoals enforce bounds, positive amount, and goals doc ID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  const tCol = aliceDb.collection(`users/${ALICE_UID}/transactions`);
  await assertSucceeds(
    tCol.doc("tx_1").set({
      userId: ALICE_UID,
      title: "خرید میوه",
      txType: "EXPENSE",
      category: "FOOD",
      amount: 350000,
      dateKey: "2026-12-25",
      weekStartKey: "2026-12-19",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Zero amount rejected
  await assertFails(
    tCol.doc("tx_zero").set({
      userId: ALICE_UID,
      title: "Zero",
      txType: "EXPENSE",
      category: "FOOD",
      amount: 0,
      dateKey: "2026-12-25",
      weekStartKey: "2026-12-19",
      createdAt: created,
      updatedAt: created,
    })
  );

  const sCol = aliceDb.collection(`users/${ALICE_UID}/settings`);
  await assertSucceeds(
    sCol.doc("goals").set({
      userId: ALICE_UID,
      weeklyBudgetGoal: 5000000,
      dailySleepGoalMinutes: 480,
      dailyWorkoutGoalMinutes: 45,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    sCol.doc("arbitrary").set({
      userId: ALICE_UID,
      weeklyBudgetGoal: 5000000,
      dailySleepGoalMinutes: 480,
      dailyWorkoutGoalMinutes: 45,
      createdAt: created,
      updatedAt: created,
    })
  );
});
