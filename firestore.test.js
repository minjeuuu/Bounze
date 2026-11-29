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

test("Unauthenticated user cannot read or write youtube_saved", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("youtube_saved").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("youtube_saved").doc("vid_abc123").set({
      userId: ALICE_UID,
      videoId: "abc123",
      title: "Unauthorized",
      artist: "Tester",
      durationSec: 180,
      videoFlag: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, partially update, and delete valid SavedYouTubeTrack", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("youtube_saved").doc("yt_dQw4w9WgXcQ");

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      videoId: "dQw4w9WgXcQ",
      title: "Neon Pulse",
      artist: "Bounze Artist",
      thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      durationSec: 212,
      videoFlag: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("youtube_saved").get()
  );

  await assertSucceeds(
    docRef.update({
      title: "Neon Pulse (Remastered)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("youtube_saved").doc("yt_future").set({
      userId: ALICE_UID,
      videoId: "future1",
      title: "Future",
      artist: "Tester",
      durationSec: 120,
      videoFlag: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Cross-user access to another user's youtube_saved is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("youtube_saved").doc("yt_bob1").set({
      userId: BOB_UID,
      videoId: "bob1",
      title: "Bob Track",
      artist: "Bob",
      durationSec: 190,
      videoFlag: false,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("youtube_saved").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("youtube_saved").doc("yt_bob1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("youtube_saved").doc("yt_bob1").delete());
});
