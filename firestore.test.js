const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ppkevin_123";
const BOB_UID = "bob_ppkevin_456";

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

test("Unauthenticated user: cannot read or write tasks or run_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        systemLabel: "ppkevin",
        tugas: "Ringkas laporan harian",
        hasil: "",
        status: "Antre",
        sheetGroup: "ppkevin Utama",
        rowOrder: 1,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("run_logs").get()
  );
});

test("Authenticated owner: valid Kotlin task create, runner update, edit update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const taskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("tasks")
    .doc("task_1");

  // Create mirroring TaskRepository.addTask (no @DocumentId `id` field)
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      systemLabel: "ppkevin",
      tugas: "Buat ringkasan meeting Q4 untuk tim produk",
      hasil: "",
      status: "Antre",
      sheetGroup: "ppkevin Utama",
      rowOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching TaskRepository.observeTasks
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .orderBy("rowOrder", "asc")
      .get()
  );

  // Runner action 1: mark Proses
  await assertSucceeds(
    taskRef.update({
      hasil: "",
      status: "Proses",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Runner action 2: mark Selesai with AI result
  await assertSucceeds(
    taskRef.update({
      hasil: "1. Target Q4 fokus retensi.\n2. Rilis fitur ppkevin AI.",
      status: "Selesai",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Edit action: update tugas & reset status
  await assertSucceeds(
    taskRef.update({
      tugas: "Buat ringkasan meeting Q4 lengkap dengan PIC",
      hasil: "",
      status: "Antre",
      sheetGroup: "ppkevin Operasional",
      systemLabel: "ppkevin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete
  await assertSucceeds(taskRef.delete());
});

test("Security bounds: reject extra id key, ghost fields, invalid status, future timestamp, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const tasksCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("tasks");

  await assertSucceeds(
    tasksCol.doc("task_valid").set({
      userId: ALICE_UID,
      systemLabel: "ppkevin",
      tugas: "Cek stok gudang",
      hasil: "",
      status: "Antre",
      sheetGroup: "ppkevin Utama",
      rowOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId `id` field in payload
  await assertFails(
    tasksCol.doc("task_with_id").set({
      id: "task_with_id",
      userId: ALICE_UID,
      systemLabel: "ppkevin",
      tugas: "Invalid payload",
      hasil: "",
      status: "Antre",
      sheetGroup: "ppkevin Utama",
      rowOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid status
  await assertFails(
    tasksCol.doc("task_valid").update({
      hasil: "x",
      status: "UNKNOWN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field on update
  await assertFails(
    tasksCol.doc("task_valid").update({
      hasil: "x",
      status: "Selesai",
      isAdminOverride: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    tasksCol.doc("task_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    tasksCol.doc("task_future").set({
      userId: ALICE_UID,
      systemLabel: "ppkevin",
      tugas: "Future timestamp attack",
      hasil: "",
      status: "Antre",
      sheetGroup: "ppkevin Utama",
      rowOrder: 3,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's tasks or run_logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .set({
        userId: BOB_UID,
        systemLabel: "ppkevin",
        tugas: "Rahasia Bob",
        hasil: "",
        status: "Antre",
        sheetGroup: "ppkevin Utama",
        rowOrder: 1,
        createdAt: new Date(Date.now() - 5000),
        updatedAt: new Date(Date.now() - 5000),
      });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("run_logs")
      .doc("bob_log")
      .set({
        userId: BOB_UID,
        systemLabel: "ppkevin",
        triggerMode: "Otomatis",
        processedCount: 1,
        successCount: 1,
        needsCheckCount: 0,
        summary: "Selesai 1 tugas",
        createdAt: new Date(Date.now() - 5000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .update({
        hasil: "Hijacked",
        status: "Selesai",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .delete()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("run_logs").get()
  );
});

test("RunLogs: owner can create/read/delete, update is forbidden", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("run_logs")
    .doc("log_1");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      systemLabel: "ppkevin",
      triggerMode: "Otomatis",
      processedCount: 3,
      successCount: 2,
      needsCheckCount: 1,
      summary: "ppkevin Runner: 2 Selesai, 1 PERLU CEK",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("run_logs").get()
  );

  await assertFails(
    logRef.update({
      successCount: 99,
    })
  );

  await assertSucceeds(logRef.delete());
});
