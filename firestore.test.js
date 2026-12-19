const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";
const CHARLIE_UID = "charlie_creator_3";
const ADMIN_UID = "admin_creator";
const ADMIN_EMAIL = "atozgas26@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProfile(uid, now) {
  return {
    userId: uid,
    displayName: "Creator " + uid,
    email: uid + "@example.com",
    acceptedTerms: true,
    acceptedPrivacy: true,
    acceptedYouTubeTos: true,
    languageCode: "en",
    darkModePreference: "SYSTEM",
    planTier: "FREE",
    suspended: false,
    aiCallsToday: 0,
    aiQuotaDailyLimit: 50,
    youtubeConnectionStatus: "DISCONNECTED",
    notifyPublishReminders: true,
    notifyDailyIdeas: true,
    notifyWeeklyReport: true,
    notifyMilestones: true,
    notifyApiWarnings: true,
    createdAt: now,
    updatedAt: now,
  };
}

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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(unauthDb.collection("supportRequests").get());
});

test("Three independent creator accounts: strict tenant isolation across profiles, metrics, AI history, calendar, thumbnails, and notifications", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Create profiles for 3 creators
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, now)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID, now)));
  await assertSucceeds(charlieDb.collection("users").doc(CHARLIE_UID).set(validUserProfile(CHARLIE_UID, now)));

  // Alice writes channel metrics, AI history, calendar item, thumbnail, notification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("channelMetrics").doc("ch_alice").set({
      userId: ALICE_UID,
      channelId: "ch_alice",
      channelTitle: "Easy Drawing for Kids - Toddler",
      subscribers: 232,
      watchHours365d: 2803.0,
      shortsViews90d: 511,
      monetizationCountry: "US",
      monetizationProgram: "FULL_ADS_YPP",
      yppApplicationStatus: "TRACKING",
      dataSource: "Test Snapshot",
      reportingPeriod: "14 Dec 2026",
      madeForKidsChecked: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiHistory").doc("ai_1").set({
      userId: ALICE_UID,
      toolType: "VIDEO_IDEAS",
      category: "Drawing and Painting",
      promptSummary: "Toddler rainbow drawing",
      resultContent: "10 video ideas...",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calendarItems").doc("cal_1").set({
      userId: ALICE_UID,
      title: "Draw a Smiling Sun",
      format: "SHORTS",
      scheduledDate: "2026-12-20",
      status: "DRAFT",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedThumbnails").doc("thumb_1").set({
      userId: ALICE_UID,
      title: "Rainbow Art",
      conceptPrompt: "Bright rainbow easy drawing",
      stylePreset: "Bold Kids Contrast",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      type: "MILESTONE",
      title: "Milestone",
      body: "Reached 232 subscribers",
      readFlag: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob and Charlie CANNOT read or write any of Alice's data
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("channelMetrics").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("aiHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calendarItems").doc("cal_1").get());
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("savedThumbnails").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));
});

test("Privilege escalation & shadow update defenses: user cannot self-upgrade planTier, self-unsuspend, or inject ghost fields", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, now)));

  // Reject planTier upgrade
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "CREATOR_PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Support requests: owner-filtered query succeeds; unfiltered query fails for non-admin; email spoofing rejected", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("supportRequests").doc("ticket_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "Sync issue",
      message: "Need help connecting channel",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered owner query succeeds
  await assertSucceeds(aliceDb.collection("supportRequests").where("userId", "==", ALICE_UID).get());
  // Unfiltered query fails for non-admin
  await assertFails(aliceDb.collection("supportRequests").get());
  await assertFails(bobDb.collection("supportRequests").doc("ticket_1").get());

  // Spoofed admin email with email_verified=false MUST FAIL
  const spoofAdminDb = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdminDb.collection("supportRequests").get());

  // Verified admin email succeeds
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(realAdminDb.collection("supportRequests").get());
  await assertSucceeds(
    realAdminDb.collection("announcements").doc("ann_1").set({
      title: "Welcome",
      body: "Creator Growth AI v1.0 is live",
      severity: "INFO",
      activeFlag: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Non-admin can read announcements but cannot create them
  await assertSucceeds(aliceDb.collection("announcements").get());
  await assertFails(
    aliceDb.collection("announcements").doc("ann_2").set({
      title: "Fake",
      body: "Fake",
      severity: "INFO",
      activeFlag: true,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});
