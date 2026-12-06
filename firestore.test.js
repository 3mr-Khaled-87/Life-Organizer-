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

const pastTime = () => new Date(Date.now() - 5000);
const futureTime = () => new Date(Date.now() + 120000);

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = pastTime();
  await assertFails(db.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/tasks/t1`).set({
      userId: ALICE_UID,
      title: "Test",
      notes: "",
      category: "GENERAL",
      priority: "HIGH",
      scheduledTime: "08:00",
      completed: false,
      dateKey: "2026-12-06",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection(`users/${ALICE_UID}/quran_wirds`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/transactions`).get());
});

test("Tasks: owner CRUD succeeds, cross-user & shadow keys & immutable edits fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).set({
      userId: ALICE_UID,
      title: "مراجعة خطة المشروع",
      notes: "تحديد الأولويات",
      category: "WORK",
      priority: "HIGH",
      scheduledTime: "09:00",
      completed: false,
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).orderBy("createdAt", "desc").get()
  );

  // Partial completion toggle matching LifeRepository.toggleTaskCompleted
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field (`id` or `isAdmin`)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_2`).set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Shadow",
      notes: "",
      category: "GENERAL",
      priority: "LOW",
      scheduledTime: "",
      completed: false,
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_future`).set({
      userId: ALICE_UID,
      title: "Future",
      notes: "",
      category: "GENERAL",
      priority: "LOW",
      scheduledTime: "",
      completed: false,
      dateKey: "2026-12-06",
      createdAt: futureTime(),
      updatedAt: futureTime(),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.doc(`users/${ALICE_UID}/tasks/task_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/tasks/task_1`).delete());

  // Owner delete
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).delete());
});

test("Workouts, Meals, and Hydration: owner CRUD and bounds enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/workouts/w1`).set({
      userId: ALICE_UID,
      name: "تمرين ضغط",
      workoutType: "STRENGTH",
      sets: 4,
      reps: 15,
      durationMinutes: 25,
      caloriesBurned: 180,
      completed: false,
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/workouts/w1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/meals/m1`).set({
      userId: ALICE_UID,
      name: "شوفان مع تمر وحليب",
      mealType: "BREAKFAST",
      calories: 420,
      proteinGrams: 22,
      carbsGrams: 55,
      fatGrams: 10,
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Hydration keyed by dateKey
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/hydration/2026-12-06`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-06",
      cups: 3,
      targetCups: 8,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/hydration/2026-12-06`).update({
      cups: 4,
      targetCups: 8,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Hydration dateKey mismatch fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/hydration/2026-12-07`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-06",
      cups: 1,
      targetCups: 8,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Quran Wirds, Finances, and Projects: valid writes succeed, invalid bounds rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime();

  // Quran wird
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/quran_wirds/q1`).set({
      userId: ALICE_UID,
      wirdType: "MEMORIZATION",
      surahName: "سورة الملك",
      juzNumber: 29,
      ayahRange: "1 - 15",
      targetUnits: 15,
      completedUnits: 5,
      completed: false,
      notes: "مراجعة بعد الفجر",
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/quran_wirds/q1`).update({
      completedUnits: 15,
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Finance transaction
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx1`).set({
      userId: ALICE_UID,
      title: "راتب شهري",
      txType: "INCOME",
      amount: 12500.5,
      category: "SALARY",
      notes: "",
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Negative amount rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_neg`).set({
      userId: ALICE_UID,
      title: "خطأ",
      txType: "EXPENSE",
      amount: -50,
      category: "OTHER",
      notes: "",
      dateKey: "2026-12-06",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Project with milestones
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/p1`).set({
      userId: ALICE_UID,
      title: "إطلاق متجر إلكتروني",
      description: "مشروع تجاري شخصي",
      status: "ACTIVE",
      deadline: "2026-12-30",
      progressPercent: 0,
      milestones: ["تصميم الهوية", "تجهيز المنتجات"],
      completedMilestones: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/p1`).update({
      status: "ACTIVE",
      progressPercent: 50,
      completedMilestones: ["تصميم الهوية"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("AI Messages (immutable) and AI Daily Plans: owner access & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/ai_messages/msg1`).set({
      userId: ALICE_UID,
      role: "USER",
      domain: "RELIGIOUS",
      content: "كيف أواظب على وردي القرآني يومياً؟",
      createdAt: created,
    })
  );

  // AI messages cannot be updated
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/ai_messages/msg1`).update({
      content: "tampered",
    })
  );

  // AI Daily Plan
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/ai_plans/2026-12-06`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-06",
      summary: "يوم متوازن بين العبادة والعمل والرياضة",
      spiritualAdvice: "ابدأ يومك بصلاة الفجر وورد القراءة",
      healthAdvice: "اشرب 8 أكواب ماء وحافظ على البروتين",
      scheduleItems: ["05:30 - 06:00|ورد القرآن|RELIGION"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/ai_plans/2026-12-06`).get());
});
