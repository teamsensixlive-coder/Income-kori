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
const ADMIN_EMAIL = "arkoahmed1433@gmail.com";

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

test("Unauthenticated users cannot read or write any user or wallet data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("wallets").doc(ALICE_UID).get());
  await assertFails(db.collection("catalogTasks").get());
});

test("User profile: valid create, allowed edit, blocked role/status/self-referral escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Rahman",
      email: "alice@example.com",
      phone: "01712345678",
      referralCode: "IKALICE1",
      verificationStatus: "UNVERIFIED",
      accountStatus: "ACTIVE",
      role: "USER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Allowed profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice R.",
      phone: "01812345678",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self-referral rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "IKALICE1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid friend referral code applied once
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "IKBOB999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Changing referral code a second time is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "IKOTHER2",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Role escalation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost balance field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      availableBalance: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Wallets & transactions: owner can read own, NEVER write from client", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableBalance: 250,
      pendingBalance: 45,
      totalEarned: 650,
      totalWithdrawn: 400,
      todayEarned: 15,
      dailyGoal: 100,
      completedTasksCount: 12,
      checkinStreak: 4,
      adsWatchedToday: 3,
      dailyAdLimit: 10,
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({ availableBalance: 99999 })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_fake").set({
      userId: ALICE_UID,
      title: "Fake credit",
      category: "BONUS",
      amount: 1000,
      credit: true,
      status: "APPROVED",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Reward claims, task submissions, and withdrawals enforce PENDING-only client creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid daily check-in claim
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("rewardClaims")
      .doc("checkin_2026-12-23")
      .set({
        userId: ALICE_UID,
        claimType: "CHECKIN",
        sourceId: "daily_checkin",
        title: "Day 1 Daily Check-in",
        claimDateKey: "2026-12-23",
        rewardAmount: 5,
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Self-approved claim rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("rewardClaims")
      .doc("ad_fake_1")
      .set({
        userId: ALICE_UID,
        claimType: "AD_SSV",
        sourceId: "ad_unit_1",
        title: "Rewarded Ad",
        claimDateKey: "2026-12-23",
        rewardAmount: 2,
        status: "APPROVED",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Valid task submission
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("taskSubmissions")
      .doc("sub_1")
      .set({
        userId: ALICE_UID,
        taskId: "task_social_1",
        taskTitle: "Follow Income Kori Official",
        category: "Social Media",
        rewardAmount: 15,
        proofNote: "Followed from @alice_rahman and liked pinned post.",
        proofUrl: "https://example.com/proof/123",
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Invalid javascript: proofUrl rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("taskSubmissions")
      .doc("sub_bad_url")
      .set({
        userId: ALICE_UID,
        taskId: "task_social_1",
        taskTitle: "Follow",
        category: "Social Media",
        rewardAmount: 15,
        proofNote: "Attempt bad url scheme",
        proofUrl: "javascript:alert(1)",
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Valid bKash withdrawal >= 100
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_1")
      .set({
        userId: ALICE_UID,
        method: "bKash",
        paymentNumber: "01712345678",
        amount: 200,
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Below minimum withdrawal rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_small")
      .set({
        userId: ALICE_UID,
        method: "Nagad",
        paymentNumber: "01812345678",
        amount: 50,
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Invalid phone number rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_bad_num")
      .set({
        userId: ALICE_UID,
        method: "Rocket",
        paymentNumber: "12345",
        amount: 200,
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_future")
      .set({
        userId: ALICE_UID,
        method: "bKash",
        paymentNumber: "01712345678",
        amount: 200,
        status: "PENDING",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Verified admin can manage wallets, catalogTasks, and spoofed unverified admin email is rejected", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext("real_admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertFails(
    spoofedAdminDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableBalance: 999,
      pendingBalance: 0,
      totalEarned: 999,
      totalWithdrawn: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    realAdminDb.collection("catalogTasks").doc("task_admin_1").set({
      title: "Install Partner App",
      description: "Download and open the app for 2 minutes.",
      category: "App Install",
      requirements: "Screenshot of dashboard",
      rewardAmount: 35,
      estimatedMinutes: 5,
      active: true,
      requiresManualReview: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Notifications: owner can mark unread notification as read only", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("n_1")
      .set({
        userId: ALICE_UID,
        title: "Welcome to Income Kori",
        body: "Start earning rewards safely.",
        type: "ANNOUNCEMENT",
        read: false,
        createdAt: now,
        updatedAt: now,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("n_1")
      .update({
        read: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("n_1")
      .update({
        title: "Tampered",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Admin collectionGroup queues and appConfig are strictly restricted to verified admins", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("wd_queue_1")
      .set({
        userId: ALICE_UID,
        method: "bKash",
        paymentNumber: "01712345678",
        amount: 150,
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      });
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("taskSubmissions")
      .doc("sub_queue_1")
      .set({
        userId: ALICE_UID,
        taskId: "task_1",
        taskTitle: "Follow Page",
        category: "Social Media",
        rewardAmount: 15,
        proofNote: "Followed from @alice",
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      });
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("rewardClaims")
      .doc("cl_queue_1")
      .set({
        userId: ALICE_UID,
        claimType: "CHECKIN",
        sourceId: "daily_1",
        title: "Day 1 Check-in",
        claimDateKey: "2026-12-23",
        rewardAmount: 5,
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv
    .authenticatedContext("real_admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Regular user denied from cross-user queues & global config writes
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collectionGroup("withdrawals").get());
  await assertFails(aliceDb.collectionGroup("taskSubmissions").get());
  await assertFails(aliceDb.collectionGroup("rewardClaims").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("global").set({
      maintenanceMode: true,
      maintenanceMessage: "Hacked",
      minWithdrawalAmount: 1,
      dailyEarningGoal: 100,
      dailyAdLimit: 10,
      adRewardAmount: 2,
      referralBonusAmount: 25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin allowed
  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(realAdminDb.collectionGroup("withdrawals").get());
  await assertSucceeds(realAdminDb.collectionGroup("taskSubmissions").get());
  await assertSucceeds(realAdminDb.collectionGroup("rewardClaims").get());
  await assertSucceeds(
    realAdminDb.collection("appConfig").doc("global").set({
      maintenanceMode: false,
      maintenanceMessage: "Scheduled maintenance soon.",
      minWithdrawalAmount: 100,
      dailyEarningGoal: 100,
      dailyAdLimit: 10,
      adRewardAmount: 2,
      referralBonusAmount: 25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Signed-in user can read global config (e.g., maintenance banner)
  await assertSucceeds(aliceDb.collection("appConfig").doc("global").get());
});

test("publicBranding allows public read for login screen and enforces admin-only validated writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv
    .authenticatedContext("real_admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  const validBranding = {
    appTitle: "Income Kori",
    loginTitle: "Welcome back!",
    loginSubtitle: "Watch ads, complete tasks, and earn rewards",
    registerTitle: "Create Account",
    registerSubtitle: "Free registration",
    logoImage: "https://example.com/logo.png",
    showLogoImage: true,
    loginBannerImage: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
    loginShowBanner: true,
    loginBannerOpacity: 0.35,
    registerBannerImage: "",
    registerShowBanner: false,
    homeHeroBanner: "",
    referralHeroBanner: "",
    updatedAt: now,
  };

  // Unauthenticated and regular users cannot write branding
  await assertFails(unauthDb.collection("publicBranding").doc("default").set(validBranding));
  await assertFails(aliceDb.collection("publicBranding").doc("default").set(validBranding));

  // Admin write with unsafe javascript: image URL is rejected
  await assertFails(
    realAdminDb.collection("publicBranding").doc("default").set({
      ...validBranding,
      logoImage: "javascript:alert(1)",
    })
  );

  // Admin write with valid branding succeeds
  await assertSucceeds(realAdminDb.collection("publicBranding").doc("default").set(validBranding));

  // Unauthenticated login screen can read branding
  await assertSucceeds(unauthDb.collection("publicBranding").doc("default").get());
  // Unauthenticated users cannot list collection
  await assertFails(unauthDb.collection("publicBranding").get());
});
