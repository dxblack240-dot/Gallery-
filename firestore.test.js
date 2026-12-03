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

test("Unauthenticated user cannot read or write albums or media", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("media").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("albums").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("albums").doc("alb_1").set({
      userId: ALICE_UID,
      name: "Liburan",
      pinned: false,
      itemCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin-mirrored CloudAlbum create, list, and update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("albums").doc("alb_1").set({
      userId: ALICE_UID,
      name: "Liburan Bali",
      pinned: true,
      itemCount: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("albums").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("albums").doc("alb_1").update({
      name: "Liburan Bali 2026",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("albums").doc("alb_2").set({
      id: "alb_2",
      userId: ALICE_UID,
      name: "Ghost",
      pinned: false,
      itemCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("albums").doc("alb_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid Kotlin-mirrored CloudMediaItem create, list, update, delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("media").doc("media_1").set({
      userId: ALICE_UID,
      displayName: "IMG_2026.heic",
      mimeType: "image/heic",
      formatName: "HEIC",
      video: false,
      favorite: true,
      trashed: false,
      locked: false,
      sizeBytes: 2400120,
      width: 4000,
      height: 3000,
      durationMs: 0,
      dateTakenMs: 1764720000000,
      sha256Hash: "a".repeat(64),
      cameraModel: "Samsung Galaxy S25 Ultra",
      previewBase64: "UklGRg==",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("media").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("media").doc("media_1").update({
      favorite: false,
      trashed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("media").doc("media_2").set({
      userId: ALICE_UID,
      displayName: "Future.jpg",
      mimeType: "image/jpeg",
      formatName: "JPEG",
      video: false,
      favorite: false,
      trashed: false,
      locked: false,
      sizeBytes: 1000,
      width: 100,
      height: 100,
      durationMs: 0,
      dateTakenMs: 1764720000000,
      sha256Hash: "b".repeat(64),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject oversized previewBase64 (> 160000)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("media").doc("media_3").set({
      userId: ALICE_UID,
      displayName: "Oversized.jpg",
      mimeType: "image/jpeg",
      formatName: "JPEG",
      video: false,
      favorite: false,
      trashed: false,
      locked: false,
      sizeBytes: 1000,
      width: 100,
      height: 100,
      durationMs: 0,
      dateTakenMs: 1764720000000,
      sha256Hash: "c".repeat(64),
      previewBase64: "x".repeat(160001),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("media").doc("media_1").delete()
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's albums or media", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const now = new Date(Date.now() - 10000);
    await db.collection("users").doc(ALICE_UID).collection("media").doc("alice_m1").set({
      userId: ALICE_UID,
      displayName: "Private.jpg",
      mimeType: "image/jpeg",
      formatName: "JPEG",
      video: false,
      favorite: false,
      trashed: false,
      locked: true,
      sizeBytes: 1024,
      width: 800,
      height: 600,
      durationMs: 0,
      dateTakenMs: 1764720000000,
      sha256Hash: "d".repeat(64),
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("media").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("media").doc("alice_m1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("media").doc("alice_m1").update({
      locked: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("media").doc("alice_m1").delete()
  );
});
