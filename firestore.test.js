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

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("history").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("downloads").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      ownerUid: ALICE_UID,
      displayName: "Intruder",
      preferredLanguage: "en",
      activeProfileId: "main",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner can create and partially update UserAccount; invalid writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerUid: ALICE_UID,
      displayName: "Aziza",
      preferredLanguage: "uz",
      activeProfileId: "default_main",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ru",
      parentalPinHash: "a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());

  // Reject invalid language enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "fr",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage profiles, favorites, history, and downloads; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 8000);

  // Profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("kids_1").set({
      ownerUid: ALICE_UID,
      name: "Kids",
      avatarKey: "star",
      kidsMode: true,
      maturityLimit: "ALL",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("kids_1").get());

  // Favorite
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("ch_nhk_world").set({
      ownerUid: ALICE_UID,
      profileId: "kids_1",
      contentId: "ch_nhk_world",
      contentType: "CHANNEL",
      title: "NHK World Japan",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("bad_fav").set({
      id: "bad_fav",
      ownerUid: ALICE_UID,
      profileId: "kids_1",
      contentId: "bad_fav",
      contentType: "CHANNEL",
      title: "Should Fail",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Watch history
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("mov_sintel").set({
      ownerUid: ALICE_UID,
      profileId: "kids_1",
      contentId: "mov_sintel",
      contentType: "MOVIE",
      title: "Sintel 4K",
      category: "Cinema",
      countryCode: "INT",
      positionSeconds: 120,
      durationSeconds: 888,
      watchCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("mov_sintel").update({
      positionSeconds: 340,
      watchCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("mov_sintel").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("history").get());

  // Downloads
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("mov_sintel").set({
      ownerUid: ALICE_UID,
      contentId: "mov_sintel",
      title: "Sintel 4K",
      qualityLabel: "1080p FHD",
      localFileName: "mov_sintel.mp4",
      sizeBytes: 124500000,
      status: "COMPLETED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("downloads").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("mov_sintel").update({
      status: "INVALID_STATE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("downloads").doc("mov_sintel").delete());
});
