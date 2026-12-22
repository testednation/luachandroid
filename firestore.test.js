const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validMilestonePayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Grandfather Yahrzeit",
    milestoneType: "YAHRZEIT",
    hebrewYear: 5775,
    hebrewMonth: 10,
    hebrewDay: 14,
    afterSunset: false,
    reminderEnabled: true,
    notes: "Light 24-hour candle before sunset",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPlannerPayload(uid, dateKey = "2026-12-22", overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    dateKey,
    intention: "Prepare for Shabbat peacefully",
    gratitude: "Grateful for family health",
    priorities: ["Call parents", "Review Parasha"],
    completedPriorities: [0],
    completedStudies: ["DAF_YOMI", "MISHNAH_YOMIT"],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOmerPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    hebrewYear: 5787,
    nusach: "ASHKENAZ",
    countedDays: [1, 2, 3],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write milestones, planner days, or Omer progress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/milestones`).get());
  await assertFails(
    unauthDb
      .doc(`users/${ALICE_UID}/milestones/m_1`)
      .set(validMilestonePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .doc(`users/${ALICE_UID}/planner_days/2026-12-22`)
      .set(validPlannerPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .doc(`users/${ALICE_UID}/omer_years/5787`)
      .set(validOmerPayload(ALICE_UID))
  );
});

test("Milestones: owner can create, list, update, and delete valid milestones; invalid payloads & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection(`users/${ALICE_UID}/milestones`);

  await assertSucceeds(col.doc("m_1").set(validMilestonePayload(ALICE_UID)));
  await assertSucceeds(col.get());

  // Partial update matching Kotlin repository
  await assertSucceeds(
    col.doc("m_1").update({
      title: "Grandfather Avraham Yahrzeit",
      reminderEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' leakage
  await assertFails(
    col.doc("m_2").set(validMilestonePayload(ALICE_UID, { id: "m_2" }))
  );

  // Reject tampered future timestamp
  await assertFails(
    col.doc("m_3").set(
      validMilestonePayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Reject immutable createdAt modification
  await assertFails(
    col.doc("m_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid milestoneType
  await assertFails(
    col.doc("m_4").set(validMilestonePayload(ALICE_UID, { milestoneType: "INVALID" }))
  );

  await assertSucceeds(col.doc("m_1").delete());
});

test("Cross-user isolation: Bob cannot read or modify Alice's milestones, planner, or Omer", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .doc(`users/${ALICE_UID}/milestones/m_alice`)
      .set(validMilestonePayload(ALICE_UID));
    await adminDb
      .doc(`users/${ALICE_UID}/planner_days/2026-12-22`)
      .set(validPlannerPayload(ALICE_UID));
    await adminDb
      .doc(`users/${ALICE_UID}/omer_years/5787`)
      .set(validOmerPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/milestones`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/milestones/m_alice`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/milestones/m_alice`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/planner_days/2026-12-22`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/omer_years/5787`).get());
});

test("DailyPlannerEntry & OmerProgress: owner create and partial updates succeed and enforce bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const plannerRef = aliceDb.doc(`users/${ALICE_UID}/planner_days/2026-12-22`);
  await assertSucceeds(plannerRef.set(validPlannerPayload(ALICE_UID)));
  await assertSucceeds(
    plannerRef.update({
      completedStudies: ["DAF_YOMI", "MISHNAH_YOMIT", "RAMBAM_1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject oversized priorities array (> 5)
  await assertFails(
    plannerRef.update({
      priorities: ["1", "2", "3", "4", "5", "6"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const omerRef = aliceDb.doc(`users/${ALICE_UID}/omer_years/5787`);
  await assertSucceeds(omerRef.set(validOmerPayload(ALICE_UID)));
  await assertSucceeds(
    omerRef.update({
      nusach: "SEFARD",
      countedDays: [1, 2, 3, 4],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject invalid nusach
  await assertFails(
    omerRef.update({
      nusach: "UNKNOWN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
