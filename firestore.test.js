const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "kkalme05@gmail.com";
const ALICE_UID = "player_alice_1";
const BOB_UID = "player_bob_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserProfile(uid, overrides = {}) {
  const now = pastDate();
  return {
    userId: uid,
    displayName: "ClutchPlayer",
    email: `${uid}@example.com`,
    ign: "ShadowOps",
    gameUid: "5123456789",
    whatsappNumber: "9876543210",
    whatsappOptIn: true,
    depositBalance: 0,
    winningBalance: 0,
    bonusBalance: 0,
    matchesPlayed: 0,
    matchesWon: 0,
    totalKills: 0,
    totalWinnings: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makeTournament(overrides = {}) {
  const now = pastDate();
  return {
    title: "Erangel Tactical Cup",
    game: "BGMI",
    mode: "SQUAD",
    mapName: "Erangel",
    bannerKey: "img_banner_erangel",
    startTimeMillis: Date.now() + 3600000,
    entryFee: 50,
    prizePool: 2000,
    perKillReward: 20,
    firstPrize: 1000,
    secondPrize: 600,
    thirdPrize: 400,
    maxSlots: 48,
    joinedSlots: 10,
    status: "upcoming",
    roomPublished: false,
    rules: ["No emulators or hacks", "Screenshot results"],
    catalogVisible: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  await assertFails(unauthDb.collection("tournaments").where("catalogVisible", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard").where("publicVisible", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
});

test("User profile PII isolation, zero starter balance, and wallet tamper protection", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Starter balance MUST be 0 (virtual starter cash rejected)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      makeUserProfile(ALICE_UID, { depositBalance: 250 })
    )
  );

  // Valid owner profile creation at ₹0
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // List on /users rejected
  await assertFails(aliceDb.collection("users").get());

  // Tampering: player CANNOT self-mint depositBalance, winningBalance, or bonusBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      depositBalance: 450,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      winningBalance: 9999,
      updatedAt: pastDate(1000),
    })
  );

  // Tampering: player CANNOT self-create a deposit transaction in ledger
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_fake_dep").set({
      userId: ALICE_UID,
      type: "deposit",
      amount: 500,
      balanceBucket: "deposit",
      status: "success",
      referenceId: "LBX-9999",
      description: "Fake self deposit",
      createdAt: pastDate(1000),
    })
  );

  // Tampering: shadow/ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "NewIGN",
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Valid owner profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "ClutchKing",
      gameUid: "5999888777",
      updatedAt: pastDate(1000),
    })
  );

  // Verified Admin CAN credit depositBalance
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      depositBalance: 200,
      updatedAt: pastDate(500),
    })
  );
});

test("Email spoofing attack: unverified admin email is rejected", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("tournaments").doc("t1").set(makeTournament())
  );
  await assertFails(
    spoofedAdminDb.collection("adminConfig").doc("whatsapp").set({
      webhookUrl: "https://evil.example.com/hook",
      authHeaderToken: "",
      autoTriggerEnabled: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Atomic paid tournament join, missing leaderboard read, UID gate, and room credentials privacy", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Regression test for PERMISSION_DENIED bug: reading a missing /leaderboard/{uid} doc MUST succeed
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).get());

  // Create Alice & Bob profiles at ₹0, then Admin credits Alice ₹100 depositBalance
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(makeUserProfile(BOB_UID)));
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      depositBalance: 100,
      updatedAt: pastDate(2500),
    })
  );

  // Admin creates paid tournament (₹50) + free tournament (₹0) and publishes room credentials
  await assertSucceeds(adminDb.collection("tournaments").doc("tourney_1").set(makeTournament()));
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tourney_free").set(
      makeTournament({ title: "Free Warmup Cup", entryFee: 0, joinedSlots: 0 })
    )
  );
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tourney_1").collection("roomCredentials").doc("details").set({
      tournamentId: "tourney_1",
      roomId: "884422",
      roomPassword: "CLUTCH",
      teamCode: "CG-99",
      webhookStatus: "Dispatched (200 OK)",
      publishedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Non-joined player CANNOT read room credentials
  await assertFails(
    aliceDb.collection("tournaments").doc("tourney_1").collection("roomCredentials").doc("details").get()
  );

  // Catalog filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("tournaments").where("catalogVisible", "==", true).get());
  await assertFails(aliceDb.collection("tournaments").get());

  // Non-admin cannot create tournaments
  await assertFails(aliceDb.collection("tournaments").doc("tourney_fake").set(makeTournament()));

  // Paid-match UID verification gate: unverified Alice CANNOT join paid ₹50 tournament
  const gateNow = pastDate(1500);
  await assertFails(
    aliceDb.collection("tournaments").doc("tourney_1").collection("entries").doc(ALICE_UID).set({
      tournamentId: "tourney_1",
      userId: ALICE_UID,
      displayName: "ClutchPlayer",
      slotNumber: 11,
      ign: "AliceBGMI",
      gameUid: "511223344",
      whatsappNumber: "9876543210",
      whatsappOptIn: true,
      entryFeePaid: 50,
      kills: 0,
      placement: 0,
      prizeWon: 0,
      androidDeviceId: "dev_alice_01",
      joinedAt: gateNow,
    })
  );

  // Free matches remain open to unverified players (Bob joins ₹0 tournament)
  const freeBatch = bobDb.batch();
  freeBatch.update(bobDb.collection("users").doc(BOB_UID), {
    depositBalance: 0,
    winningBalance: 0,
    bonusBalance: 0,
    matchesPlayed: 1,
    ign: "BobFree",
    gameUid: "522334455",
    whatsappNumber: "9876500001",
    whatsappOptIn: true,
    androidDeviceId: "dev_bob_01",
    updatedAt: gateNow,
  });
  freeBatch.set(bobDb.collection("tournaments").doc("tourney_free").collection("entries").doc(BOB_UID), {
    tournamentId: "tourney_free",
    userId: BOB_UID,
    displayName: "ClutchPlayer",
    slotNumber: 1,
    ign: "BobFree",
    gameUid: "522334455",
    whatsappNumber: "9876500001",
    whatsappOptIn: true,
    entryFeePaid: 0,
    kills: 0,
    placement: 0,
    prizeWon: 0,
    androidDeviceId: "dev_bob_01",
    joinedAt: gateNow,
  });
  freeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("joinedMatches").doc("tourney_free"), {
    tournamentId: "tourney_free",
    userId: BOB_UID,
    slotNumber: 1,
    ign: "BobFree",
    gameUid: "522334455",
    whatsappNumber: "9876500001",
    whatsappOptIn: true,
    entryFeePaid: 0,
    joinedAt: gateNow,
  });
  freeBatch.update(bobDb.collection("tournaments").doc("tourney_free"), {
    joinedSlots: 1,
    updatedAt: gateNow,
  });
  freeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_join_free"), {
    userId: BOB_UID,
    type: "entry_fee",
    amount: 0,
    balanceBucket: "deposit",
    status: "success",
    referenceId: "ENT-Y_FREE-S1",
    description: "Entry Fee • Free Warmup Cup (Slot #1)",
    createdAt: gateNow,
  });
  await assertSucceeds(freeBatch.commit());

  // Admin verifies Alice's Game UID and Alice initializes her leaderboard profile
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      uidVerificationStatus: "verified",
      verifiedGame: "BGMI",
      verifiedLevel: 52,
      verificationNote: "Verified Level 52",
      updatedAt: pastDate(1200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "ClutchPlayer",
      ign: "ShadowOps",
      matchesPlayed: 0,
      matchesWon: 0,
      totalKills: 0,
      totalWinnings: 0,
      publicVisible: true,
      updatedAt: pastDate(1200),
    })
  );

  // Full 6-document atomic paid join (exact mirror of PlayerRepository.joinTournamentAtomic)
  const now = pastDate(1000);
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    depositBalance: 50,
    winningBalance: 0,
    bonusBalance: 0,
    matchesPlayed: 1,
    ign: "AliceBGMI",
    gameUid: "5123456789",
    whatsappNumber: "9876543210",
    whatsappOptIn: true,
    androidDeviceId: "dev_alice_01",
    updatedAt: now,
  });
  batch.set(aliceDb.collection("tournaments").doc("tourney_1").collection("entries").doc(ALICE_UID), {
    tournamentId: "tourney_1",
    userId: ALICE_UID,
    displayName: "ClutchPlayer",
    slotNumber: 11,
    ign: "AliceBGMI",
    gameUid: "5123456789",
    whatsappNumber: "9876543210",
    whatsappOptIn: true,
    entryFeePaid: 50,
    kills: 0,
    placement: 0,
    prizeWon: 0,
    androidDeviceId: "dev_alice_01",
    joinedAt: now,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("joinedMatches").doc("tourney_1"), {
    tournamentId: "tourney_1",
    userId: ALICE_UID,
    slotNumber: 11,
    ign: "AliceBGMI",
    gameUid: "5123456789",
    whatsappNumber: "9876543210",
    whatsappOptIn: true,
    entryFeePaid: 50,
    joinedAt: now,
  });
  batch.update(aliceDb.collection("tournaments").doc("tourney_1"), {
    joinedSlots: 11,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_join_paid"), {
    userId: ALICE_UID,
    type: "entry_fee",
    amount: 50,
    balanceBucket: "deposit",
    status: "success",
    referenceId: "ENT-RNEY_1-S11",
    description: "Entry Fee • Erangel Tactical Cup (Slot #11)",
    createdAt: now,
  });
  batch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    ign: "AliceBGMI",
    matchesPlayed: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Joined player CAN now read room credentials
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tourney_1").collection("roomCredentials").doc("details").get()
  );

  // Bob (not joined) STILL cannot read room credentials or Alice's entry PII
  await assertFails(
    bobDb.collection("tournaments").doc("tourney_1").collection("roomCredentials").doc("details").get()
  );
  await assertFails(
    bobDb.collection("tournaments").doc("tourney_1").collection("entries").doc(ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("tournaments").doc("tourney_1").collection("entries").get()
  );

  // Admin CAN list all tournament entries to view IGN/UID/WhatsApp roster
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tourney_1").collection("entries").get()
  );
});

test("Transactions ledger, ₹20 minimum withdrawals, and admin approval", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Initialize Alice profile and credit ₹100 winningBalance as Admin
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      winningBalance: 100,
      updatedAt: pastDate(2000),
    })
  );

  // Below minimum (₹19) MUST fail on /users reserve, withdrawal transaction, and /withdrawals queue
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      winningBalance: 81,
      lastUpiId: "alice@upi",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_w_low").set({
      userId: ALICE_UID,
      type: "withdrawal",
      amount: 19,
      balanceBucket: "winning",
      status: "pending",
      referenceId: "WDR-0019",
      description: "UPI Withdrawal to alice@upi",
      createdAt: pastDate(1500),
    })
  );
  await assertFails(
    aliceDb.collection("withdrawals").doc("w_low").set({
      userId: ALICE_UID,
      playerName: "Alice",
      amount: 19,
      method: "UPI",
      upiId: "alice@upi",
      bankAccount: "",
      ifscCode: "",
      status: "pending",
      transactionId: "tx_w_low",
      adminNote: "",
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Valid ₹20 minimum withdrawal succeeds atomically (reserve winningBalance + ledger + /withdrawals)
  const wNow = pastDate(1000);
  const withdrawBatch = aliceDb.batch();
  withdrawBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    winningBalance: 80,
    lastUpiId: "alice@upi",
    androidDeviceId: "dev_alice_01",
    updatedAt: wNow,
  });
  withdrawBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_w1"), {
    userId: ALICE_UID,
    type: "withdrawal",
    amount: 20,
    balanceBucket: "winning",
    status: "pending",
    referenceId: "WDR-1001",
    description: "UPI Withdrawal to alice@upi",
    createdAt: wNow,
  });
  withdrawBatch.set(aliceDb.collection("withdrawals").doc("w_1"), {
    userId: ALICE_UID,
    playerName: "Alice",
    amount: 20,
    method: "UPI",
    upiId: "alice@upi",
    bankAccount: "",
    ifscCode: "",
    status: "pending",
    transactionId: "tx_w1",
    adminNote: "",
    createdAt: wNow,
    updatedAt: wNow,
  });
  await assertSucceeds(withdrawBatch.commit());

  // Player cannot self-credit prize_credit transaction
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_fake").set({
      userId: ALICE_UID,
      type: "prize_credit",
      amount: 5000,
      balanceBucket: "winning",
      status: "success",
      referenceId: "PRZ-999",
      description: "Fake prize",
      createdAt: pastDate(1000),
    })
  );

  // Player cannot approve own withdrawal
  await assertFails(
    aliceDb.collection("withdrawals").doc("w_1").update({
      status: "approved",
      adminNote: "Self approved",
      updatedAt: pastDate(500),
    })
  );

  // Scoped withdrawal list query succeeds; unfiltered query fails for player
  await assertSucceeds(aliceDb.collection("withdrawals").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("withdrawals").get());

  // Admin can list all withdrawals and approve pending withdrawal
  await assertSucceeds(adminDb.collection("withdrawals").get());
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("w_1").update({
      status: "approved",
      adminNote: "Paid via UPI UTR 99812",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: approved withdrawal cannot be modified again
  await assertFails(
    adminDb.collection("withdrawals").doc("w_1").update({
      status: "rejected",
      adminNote: "Reversing",
      updatedAt: pastDate(200),
    })
  );
});

test("Leaderboard public PII-free read and stat tamper guard", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      ign: "AliceBGMI",
      matchesPlayed: 0,
      matchesWon: 0,
      totalKills: 0,
      totalWinnings: 0,
      publicVisible: true,
      updatedAt: pastDate(1000),
    })
  );

  // Filtered query succeeds
  await assertSucceeds(aliceDb.collection("leaderboard").where("publicVisible", "==", true).get());

  // Player cannot inflate own winnings
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      totalWinnings: 50000,
      updatedAt: pastDate(500),
    })
  );

  // Admin can award prize stats
  await assertSucceeds(
    adminDb.collection("leaderboard").doc(ALICE_UID).update({
      matchesWon: 1,
      totalKills: 8,
      totalWinnings: 1160,
      updatedAt: pastDate(500),
    })
  );
});

test("Fair Play player reports: scoped submission, cross-user privacy, and admin review", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(adminDb.collection("tournaments").doc("tourney_fp1").set(makeTournament()));

  const now = pastDate(1000);
  const validReport = {
    tournamentId: "tourney_fp1",
    tournamentTitle: "Erangel Tactical Cup",
    reporterUid: ALICE_UID,
    reporterIgn: "AliceBGMI",
    suspectUid: "AimbotHacker99",
    suspectUserId: "",
    reason: "panel_headshot_hack",
    description: "100% instant headshots through smoke",
    evidenceUrl: "https://drive.google.com/file/d/proof123",
    whatsappProofHandoff: true,
    status: "pending",
    adminNote: "",
    createdAt: now,
    updatedAt: now,
  };

  // Alice can submit a valid pending report for an existing tournament
  await assertSucceeds(aliceDb.collection("reports").doc("rep_1").set(validReport));

  // Player cannot spoof another reporterUid or pre-set status to actioned
  await assertFails(
    aliceDb.collection("reports").doc("rep_spoof").set({
      ...validReport,
      reporterUid: BOB_UID,
    })
  );
  await assertFails(
    aliceDb.collection("reports").doc("rep_bad_status").set({
      ...validReport,
      status: "actioned",
    })
  );

  // Reporter can read own report & list own reports; Bob cannot read Alice's report or list all reports
  await assertSucceeds(aliceDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(aliceDb.collection("reports").where("reporterUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").get());

  // Non-admin cannot update report status
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "dismissed",
      adminNote: "Self dismiss",
      updatedAt: pastDate(500),
    })
  );

  // Admin can list all reports and dismiss/action them
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "actioned",
      adminNote: "Permanent Triple-Lock Ban (ban_1)",
      suspectUserId: BOB_UID,
      updatedAt: pastDate(400),
    })
  );
});

test("Triple-Lock blacklist PII isolation, zero-PII tokens, and banned player enforcement", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(adminDb.collection("tournaments").doc("tourney_ban1").set(makeTournament()));

  // Player cannot create profile already marked banned
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      makeUserProfile(BOB_UID, { isBanned: true, banReason: "Self ban" })
    )
  );

  // Valid player profile at ₹0 with device ID, then admin credits balances before ban test
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      makeUserProfile(BOB_UID, { isBanned: false, banReason: "", androidDeviceId: "dev_bob_1234", lastUpiId: "bob@upi" })
    )
  );
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      depositBalance: 250,
      winningBalance: 150,
      updatedAt: pastDate(1500),
    })
  );

  // Admin writes /blacklist entry + /blacklistTokens doc + marks Bob isBanned = true
  const now = pastDate(1000);
  await assertSucceeds(
    adminDb.collection("blacklist").doc("ban_bob_1").set({
      userId: BOB_UID,
      suspectLabel: "BobCheater",
      androidDeviceId: "dev_bob_1234",
      whatsappNumber: "9876543210",
      upiId: "bob@upi",
      reason: "Confirmed Panel / Headshot Hack",
      reportId: "rep_1",
      bannedByUid: ADMIN_UID,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("blacklistTokens").doc("device_0123456789abcdef").set({
      tokenType: "device",
      active: true,
      banId: "ban_bob_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      isBanned: true,
      banReason: "Confirmed Panel / Headshot Hack",
      updatedAt: pastDate(500),
    })
  );

  // Regular players CANNOT read, list, or write /blacklist (admin PII isolated)
  await assertFails(aliceDb.collection("blacklist").doc("ban_bob_1").get());
  await assertFails(aliceDb.collection("blacklist").get());
  await assertFails(
    aliceDb.collection("blacklist").doc("ban_fake").set({
      userId: BOB_UID,
      suspectLabel: "Fake",
      androidDeviceId: "",
      whatsappNumber: "",
      upiId: "",
      reason: "Fake",
      reportId: "",
      bannedByUid: ALICE_UID,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("blacklist").get());

  // Zero-PII /blacklistTokens allows single-doc get for signed-in users, denies list and player writes
  await assertSucceeds(aliceDb.collection("blacklistTokens").doc("device_0123456789abcdef").get());
  await assertFails(aliceDb.collection("blacklistTokens").get());
  await assertFails(
    aliceDb.collection("blacklistTokens").doc("device_fake").set({
      tokenType: "device",
      active: true,
      banId: "ban_bob_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Banned Bob CANNOT self-unban
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      isBanned: false,
      banReason: "",
      updatedAt: pastDate(300),
    })
  );

  // Banned Bob CANNOT create a Manual UPI deposit request
  await assertFails(
    bobDb.collection("depositRequests").doc("dep_banned_1").set({
      userId: BOB_UID,
      playerName: "BobCheater",
      amount: 100,
      uniqueCode: "LBX-4444",
      utrNumber: "",
      paymentSubmitted: false,
      status: "pending",
      adminNote: "",
      createdAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Banned Bob CANNOT join a tournament (both entry creation and wallet deduction blocked)
  await assertFails(
    bobDb.collection("tournaments").doc("tourney_ban1").collection("entries").doc(BOB_UID).set({
      tournamentId: "tourney_ban1",
      userId: BOB_UID,
      displayName: "Bob",
      slotNumber: 12,
      ign: "BobCheater",
      gameUid: "5999111222",
      whatsappNumber: "9876543210",
      whatsappOptIn: true,
      entryFeePaid: 50,
      kills: 0,
      placement: 0,
      prizeWon: 0,
      androidDeviceId: "dev_bob_1234",
      joinedAt: pastDate(200),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      depositBalance: 200,
      matchesPlayed: 1,
      updatedAt: pastDate(200),
    })
  );

  // Banned Bob CANNOT request a withdrawal or reserve winningBalance
  await assertFails(
    bobDb.collection("withdrawals").doc("w_banned_1").set({
      userId: BOB_UID,
      playerName: "Bob",
      amount: 100,
      method: "UPI",
      upiId: "bob@upi",
      bankAccount: "",
      ifscCode: "",
      status: "pending",
      transactionId: "tx_w_banned",
      adminNote: "",
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      winningBalance: 50,
      updatedAt: pastDate(200),
    })
  );
});

test("Manual UPI Deposit flow, Admin UPI settings, and atomic Admin verification", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));

  // Non-admin CANNOT write /adminConfig/payments; Admin CAN write; signed-in player CAN get /adminConfig/payments
  await assertFails(
    aliceDb.collection("adminConfig").doc("payments").set({
      upiId: "hacker@upi",
      payeeName: "LobbyX",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    adminDb.collection("adminConfig").doc("payments").set({
      upiId: "lobbyx@okaxis",
      payeeName: "LobbyX",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(aliceDb.collection("adminConfig").doc("payments").get());
  await assertFails(aliceDb.collection("adminConfig").doc("whatsapp").get());
  await assertFails(aliceDb.collection("adminConfig").get());

  // Alice creates a valid pending deposit request with 8-char LBX-XXXX code
  const now = pastDate(1000);
  await assertSucceeds(
    aliceDb.collection("depositRequests").doc("dep_1").set({
      userId: ALICE_UID,
      playerName: "AliceBGMI",
      amount: 100,
      uniqueCode: "LBX-4829",
      utrNumber: "",
      paymentSubmitted: false,
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid code format, amount < 10, or pre-approved status rejected
  await assertFails(
    aliceDb.collection("depositRequests").doc("dep_bad_code").set({
      userId: ALICE_UID,
      playerName: "AliceBGMI",
      amount: 100,
      uniqueCode: "BAD-1234",
      utrNumber: "",
      paymentSubmitted: false,
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("depositRequests").doc("dep_low_amt").set({
      userId: ALICE_UID,
      playerName: "AliceBGMI",
      amount: 5,
      uniqueCode: "LBX-1111",
      utrNumber: "",
      paymentSubmitted: false,
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("depositRequests").doc("dep_pre_approved").set({
      userId: ALICE_UID,
      playerName: "AliceBGMI",
      amount: 100,
      uniqueCode: "LBX-2222",
      utrNumber: "",
      paymentSubmitted: true,
      status: "approved",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can attach optional UTR and mark paymentSubmitted = true while pending
  await assertSucceeds(
    aliceDb.collection("depositRequests").doc("dep_1").update({
      utrNumber: "412398765432",
      paymentSubmitted: true,
      updatedAt: pastDate(800),
    })
  );

  // Owner scoped list succeeds; cross-user get/list and self-approval fail
  await assertSucceeds(aliceDb.collection("depositRequests").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("depositRequests").doc("dep_1").get());
  await assertFails(bobDb.collection("depositRequests").get());
  await assertFails(
    aliceDb.collection("depositRequests").doc("dep_1").update({
      status: "approved",
      adminNote: "Self approved",
      updatedAt: pastDate(700),
    })
  );

  // Admin can list all deposits and atomically approve + credit user depositBalance + log Success transaction
  await assertSucceeds(adminDb.collection("depositRequests").get());
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("depositRequests").doc("dep_1"), {
    status: "approved",
    adminNote: "Verified UPI credit (LBX-4829)",
    updatedAt: pastDate(600),
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    depositBalance: 100,
    updatedAt: pastDate(600),
  });
  approveBatch.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dep_1"), {
    userId: ALICE_UID,
    type: "deposit",
    amount: 100,
    balanceBucket: "deposit",
    status: "success",
    referenceId: "LBX-4829",
    description: "UPI Deposit Verified (LBX-4829 • UTR 412398765432)",
    createdAt: pastDate(600),
  });
  await assertSucceeds(approveBatch.commit());

  // Terminal state lock: approved deposit cannot be modified again (prevents double credit)
  await assertFails(
    adminDb.collection("depositRequests").doc("dep_1").update({
      status: "rejected",
      adminNote: "Reversing",
      updatedAt: pastDate(400),
    })
  );

  // Reject flow: pending deposit rejected with reason and locked
  await assertSucceeds(
    aliceDb.collection("depositRequests").doc("dep_2").set({
      userId: ALICE_UID,
      playerName: "AliceBGMI",
      amount: 200,
      uniqueCode: "LBX-7315",
      utrNumber: "",
      paymentSubmitted: true,
      status: "pending",
      adminNote: "",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("depositRequests").doc("dep_2").update({
      status: "rejected",
      adminNote: "Payment not received in UPI statement",
      updatedAt: pastDate(300),
    })
  );
  await assertFails(
    adminDb.collection("depositRequests").doc("dep_2").update({
      status: "approved",
      adminNote: "Late override",
      updatedAt: pastDate(200),
    })
  );
});

test("Manual Game UID & Level Verification flow, tamper protection, and UID-change reset", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(makeUserProfile(BOB_UID)));

  // Player CANNOT create profile pre-verified or self-verify on /users/{uid}
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      uidVerificationStatus: "verified",
      verifiedLevel: 65,
      updatedAt: pastDate(2000),
    })
  );

  // Alice submits a valid pending UID verification request (writes /verificationRequests/{uid} + /users/{uid})
  const submitNow = pastDate(1800);
  const submitBatch = aliceDb.batch();
  submitBatch.set(aliceDb.collection("verificationRequests").doc(ALICE_UID), {
    userId: ALICE_UID,
    displayName: "ClutchPlayer",
    game: "FREE_FIRE",
    ign: "AliceFF",
    gameUid: "2233445566",
    status: "pending",
    verifiedLevel: 0,
    adminNote: "",
    submittedAt: submitNow,
    updatedAt: submitNow,
  });
  submitBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    ign: "AliceFF",
    gameUid: "2233445566",
    verifiedGame: "FREE_FIRE",
    uidVerificationStatus: "pending",
    verifiedLevel: 0,
    verificationNote: "",
    updatedAt: submitNow,
  });
  await assertSucceeds(submitBatch.commit());

  // Cross-user privacy & tamper protection
  await assertFails(bobDb.collection("verificationRequests").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("verificationRequests").get());
  await assertFails(
    aliceDb.collection("verificationRequests").doc(ALICE_UID).update({
      status: "verified",
      verifiedLevel: 55,
      adminNote: "Self approve",
      updatedAt: pastDate(1500),
    })
  );

  // Bob submits a verification request that Admin will reject (below Level 40)
  await assertSucceeds(
    bobDb.collection("verificationRequests").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "ClutchPlayer",
      game: "BGMI",
      ign: "BobNewbie",
      gameUid: "599887766",
      status: "pending",
      verifiedLevel: 0,
      adminNote: "",
      submittedAt: submitNow,
      updatedAt: submitNow,
    })
  );

  // Admin can list all verification requests, approve Alice (Level 54), and reject Bob
  await assertSucceeds(adminDb.collection("verificationRequests").get());

  const approveBatch = adminDb.batch();
  const approveNow = pastDate(1000);
  approveBatch.update(adminDb.collection("verificationRequests").doc(ALICE_UID), {
    status: "verified",
    verifiedLevel: 54,
    adminNote: "Verified Level 54",
    updatedAt: approveNow,
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    uidVerificationStatus: "verified",
    verifiedGame: "FREE_FIRE",
    verifiedLevel: 54,
    verificationNote: "Verified Level 54",
    updatedAt: approveNow,
  });
  await assertSucceeds(approveBatch.commit());

  const rejectBatch = adminDb.batch();
  rejectBatch.update(adminDb.collection("verificationRequests").doc(BOB_UID), {
    status: "rejected",
    verifiedLevel: 24,
    adminNote: "Account below Level 40",
    updatedAt: approveNow,
  });
  rejectBatch.update(adminDb.collection("users").doc(BOB_UID), {
    uidVerificationStatus: "rejected",
    verifiedGame: "BGMI",
    verifiedLevel: 24,
    verificationNote: "Account below Level 40",
    updatedAt: approveNow,
  });
  await assertSucceeds(rejectBatch.commit());

  // Changing Game UID in Profile atomically resets verification status to unverified on both docs
  const resetNow = pastDate(500);
  const resetBatch = aliceDb.batch();
  resetBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    displayName: "ClutchPlayer",
    ign: "AliceFF",
    gameUid: "9988776655",
    whatsappNumber: "9876543210",
    whatsappOptIn: true,
    uidVerificationStatus: "unverified",
    verifiedLevel: 0,
    verificationNote: "",
    updatedAt: resetNow,
  });
  resetBatch.update(aliceDb.collection("verificationRequests").doc(ALICE_UID), {
    displayName: "ClutchPlayer",
    ign: "AliceFF",
    gameUid: "9988776655",
    status: "unverified",
    verifiedLevel: 0,
    adminNote: "",
    submittedAt: resetNow,
    updatedAt: resetNow,
  });
  await assertSucceeds(resetBatch.commit());
});


