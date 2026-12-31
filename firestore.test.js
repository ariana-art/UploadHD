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

function validAccountPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    handle: "@budi.kreatif",
    displayName: "Budi Kreatif",
    note: "Akun konten harian",
    avatarColor: "CYAN",
    trackingActive: true,
    onlineActive: false,
    onlineStartedAtMillis: 0,
    totalLikes: 0,
    totalComments: 0,
    totalOnlineSeconds: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validActivityPayload(uid, accountId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    accountId,
    accountHandle: "@budi.kreatif",
    activityType: "LIKE",
    sourceType: "MANUAL",
    title: "Menyukai video resep kopi",
    detail: "Konten inspirasi pagi",
    videoUrl: "https://www.tiktok.com/@budi.kreatif/video/123",
    durationSeconds: 0,
    occurredAtMillis: Date.now() - 10000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write accounts or activities", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("accounts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_1")
      .set(validAccountPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("activities").get()
  );
});

test("Owner can create, update, list, and delete tracked account", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const accRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("accounts")
    .doc("acc_1");

  await assertSucceeds(accRef.set(validAccountPayload(ALICE_UID)));

  // List subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").get()
  );

  // Partial update: start online timer
  await assertSucceeds(
    accRef.update({
      onlineActive: true,
      onlineStartedAtMillis: Date.now() - 2000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: reject immutable createdAt mutation
  await assertFails(
    accRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_ghost")
      .set({
        ...validAccountPayload(ALICE_UID),
        id: "acc_ghost",
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_future")
      .set(
        validAccountPayload(ALICE_UID, {
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Reject invalid avatarColor enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_bad_color")
      .set(validAccountPayload(ALICE_UID, { avatarColor: "NEON_PINK" }))
  );

  await assertSucceeds(accRef.delete());
});

test("Cross-user isolation: Bob cannot read or mutate Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_1")
      .set(validAccountPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .set(validActivityPayload(ALICE_UID, "acc_1"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("accounts").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .delete()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_1")
      .update({
        displayName: "Hijacked",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Activity creation validates parent account existence, types, and optional fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Fail when parent account doesn't exist
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_orphan")
      .set(validActivityPayload(ALICE_UID, "missing_acc"))
  );

  // Create parent account first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accounts")
      .doc("acc_1")
      .set(validAccountPayload(ALICE_UID))
  );

  // Valid COMMENT activity without optional videoUrl
  const commentPayload = validActivityPayload(ALICE_UID, "acc_1", {
    activityType: "COMMENT",
    sourceType: "IMPORT",
    title: "Komentar di video musik",
    detail: "Keren banget aransemennya!",
  });
  delete commentPayload.videoUrl;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_comment")
      .set(commentPayload)
  );

  // Valid ONLINE activity from timer
  const onlinePayload = validActivityPayload(ALICE_UID, "acc_1", {
    activityType: "ONLINE",
    sourceType: "TIMER",
    title: "Sesi online 15 menit",
    durationSeconds: 900,
  });
  delete onlinePayload.detail;
  delete onlinePayload.videoUrl;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_online")
      .set(onlinePayload)
  );

  // Reject invalid activityType
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_bad_type")
      .set(validActivityPayload(ALICE_UID, "acc_1", { activityType: "SHARE" }))
  );

  // Reject oversized durationSeconds (> 604800)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_bad_dur")
      .set(
        validActivityPayload(ALICE_UID, "acc_1", { durationSeconds: 999999 })
      )
  );

  // Reject update with disallowed field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_comment")
      .update({
        userId: BOB_UID,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // List activities sorted by occurredAtMillis matches Kotlin query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .orderBy("occurredAtMillis", "desc")
      .get()
  );
});
