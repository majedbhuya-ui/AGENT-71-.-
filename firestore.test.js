const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_71";
const BOB_UID = "bob_71";
const ADMIN_EMAIL = "majedbhuya@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, email = "alice@example.com") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Agent Alice",
    email,
    level: 1,
    xp: 0,
    coins: 300,
    wins: 0,
    kills: 0,
    matchesPlayed: 0,
    totalDamage: 0,
    selectedSkin: "ranger_classic",
    selectedWeaponSkin: "std_matte",
    unlockedSkins: ["ranger_classic"],
    unlockedWeaponSkins: ["std_matte"],
    preferredMode: "SOLO",
    claimedMissions: [],
    dailyDateKey: "2026-12-22",
    dailyKills: 0,
    dailyMatches: 0,
    dailyDamage: 0,
    dailyWins: 0,
    dailyTopTen: 0,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write users, match_history, or leaderboard", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(db.collection("leaderboard").where("isPublicLeaderboard", "==", true).get());
});

test("Owner can create profile, update displayName, buy skin, record match, and write history", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Reject display name change with extra ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Shadow 71",
      coins: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid display name change
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Shadow 71",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject equipping unowned skin
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedSkin: "golden_hero_71",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid match record update (bounded deltas)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 650,
      xp: 420,
      level: 2,
      wins: 1,
      kills: 5,
      matchesPlayed: 1,
      totalDamage: 720,
      dailyDateKey: "2026-12-22",
      dailyKills: 5,
      dailyMatches: 1,
      dailyDamage: 720,
      dailyWins: 1,
      dailyTopTen: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid shop purchase spending coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 250,
      unlockedSkins: ["ranger_classic", "sundarban_ghost"],
      selectedSkin: "sundarban_ghost",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Match history create succeeds; update forbidden
  const matchRef = aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("m1");
  await assertSucceeds(
    matchRef.set({
      mode: "SOLO",
      rank: 1,
      kills: 5,
      damage: 720,
      survivalSeconds: 310,
      coinsEarned: 455,
      xpEarned: 590,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(matchRef.update({ rank: 2 }));
});

test("Cross-user isolation blocks Bob from reading Alice's private PII profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("match_history").get());
});

test("Leaderboard enforces public filter and rejects unfiltered queries or cross-user edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Agent Alice",
      level: 2,
      wins: 1,
      kills: 5,
      matchesPlayed: 1,
      selectedSkin: "ranger_classic",
      isPublicLeaderboard: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching Kotlin repository succeeds
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertSucceeds(bobDb.collection("leaderboard").where("isPublicLeaderboard", "==", true).get());

  // Unfiltered query rejected
  await assertFails(bobDb.collection("leaderboard").get());

  // Cross-user update rejected
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ wins: 99, updatedAt: now }));
});

test("Admin email guard requires verified majedbhuya@gmail.com ONLY (legacy /admins doc ignored)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Seed legacy /admins/{bob} doc — must NOT grant admin rights
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(BOB_UID).set({ role: "admin" });
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("admins").doc(BOB_UID).get());

  // Spoofed unverified admin email rejected
  const spoofAdmin = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofAdmin.collection("users").doc(ALICE_UID).get());

  // Verified majedbhuya@gmail.com allowed
  const realAdmin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(realAdmin.collection("users").doc(ALICE_UID).get());
});

function validRoom(code, hostId, privateRoom = false) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode: code,
    hostId,
    hostName: "Agent Alice",
    mode: "SQUAD",
    privateRoom,
    fillBots: true,
    maxPlayers: 8,
    playerCount: 1,
    memberUids: [hostId],
    status: "WAITING",
    mapSeed: 71071,
    winnerUid: "",
    createdAt: now,
    updatedAt: now,
  };
}

function validRoomPlayer(roomId, playerId, teamId = 1, ready = true) {
  const now = new Date(Date.now() - 1500);
  return {
    playerId,
    roomId,
    displayName: "Operative",
    skinId: "ranger_classic",
    weaponSkinId: "std_matte",
    teamId,
    ready,
    alive: true,
    x: 1700,
    y: 1000,
    aimAngle: 0.5,
    health: 100,
    armor: 25,
    weaponCode: "AR",
    kills: 0,
    firing: false,
    fireSeq: 0,
    updatedAt: now,
  };
}

test("Online & private friend rooms support create, join, live sync, start, finish lock, and admin delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const carolDb = testEnv.authenticatedContext("carol_71", { email: "carol@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const CODE = "A71XYZ";
  const now = new Date(Date.now() - 1000);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("match_rooms").doc(CODE).set(validRoom(CODE, ALICE_UID)));

  // Invalid room code rejected
  await assertFails(aliceDb.collection("match_rooms").doc("bad").set(validRoom("bad", ALICE_UID)));

  // Alice creates a private friend room
  await assertSucceeds(aliceDb.collection("match_rooms").doc(CODE).set(validRoom(CODE, ALICE_UID, true)));
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(CODE).collection("players").doc(ALICE_UID).set(validRoomPlayer(CODE, ALICE_UID, 1, true))
  );

  // Public room query succeeds for signed-in users; unfiltered list denied for non-admin
  await assertSucceeds(bobDb.collection("match_rooms").where("privateRoom", "==", false).get());
  await assertFails(bobDb.collection("match_rooms").get());

  // Bob joins friend room by exact 6-char code
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      playerCount: 2,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(CODE).collection("players").doc(BOB_UID).set(validRoomPlayer(CODE, BOB_UID, 2, false))
  );

  // Aligned players query succeeds; unfiltered query rejected
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(CODE).collection("players").where("roomId", "==", CODE).get()
  );
  await assertFails(
    aliceDb.collection("match_rooms").doc(CODE).collection("players").get()
  );

  // Bob cannot edit Alice's player state or start Alice's room
  await assertFails(
    bobDb.collection("match_rooms").doc(CODE).collection("players").doc(ALICE_UID).update({ health: 0, updatedAt: now })
  );
  await assertFails(
    bobDb.collection("match_rooms").doc(CODE).update({ status: "PLAYING", updatedAt: now })
  );

  // Bob updates his own ready/position/fireSeq
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(CODE).collection("players").doc(BOB_UID).update({
      ready: true,
      x: 1750,
      y: 1020,
      firing: true,
      fireSeq: 1,
      updatedAt: now,
    })
  );

  // Host starts the match
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(CODE).update({ status: "PLAYING", updatedAt: now })
  );

  // Active member reports match finished; subsequent non-admin edits are locked
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(CODE).update({ status: "FINISHED", winnerUid: BOB_UID, updatedAt: now })
  );
  await assertFails(
    aliceDb.collection("match_rooms").doc(CODE).update({ status: "WAITING", updatedAt: now })
  );

  // Carol cannot delete Alice's room; verified majedbhuya@gmail.com admin CAN list all & delete
  await assertFails(carolDb.collection("match_rooms").doc(CODE).delete());
  await assertSucceeds(adminDb.collection("match_rooms").get());
  await assertSucceeds(adminDb.collection("match_rooms").doc(CODE).delete());
});
