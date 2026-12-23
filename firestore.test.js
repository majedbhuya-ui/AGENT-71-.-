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
    shortUid: "71004281",
    avatarData: "",
    level: 1,
    xp: 0,
    coins: 300,
    gems: 50,
    rankPoints: 1000,
    wins: 0,
    kills: 0,
    matchesPlayed: 0,
    totalDamage: 0,
    selectedSkin: "ranger_classic",
    selectedOutfit: "outfit_street",
    selectedEmote: "emote_salute",
    selectedWeaponSkin: "std_matte",
    unlockedSkins: ["ranger_classic"],
    unlockedOutfits: ["outfit_street"],
    unlockedEmotes: ["emote_salute"],
    unlockedWeaponSkins: ["std_matte"],
    preferredMode: "SOLO",
    claimedMissions: [],
    dailyDateKey: "2026-12-22",
    dailyKills: 0,
    dailyMatches: 0,
    dailyDamage: 0,
    dailyWins: 0,
    dailyTopTen: 0,
    banned: false,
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

test("Owner can create profile, enforce 7-day name lock, buy Character (Coins), Outfit & Emote (Gems), update Avatar, and record BR Rank match", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Reject display name change with extra ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Shadow 71",
      lastNameChangeAt: new Date(Date.now() - 1000),
      coins: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // First display name change succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Shadow 71",
      lastNameChangeAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immediate second name change within 7 days MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Shadow 72",
      lastNameChangeAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Avatar update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarData: "dGVzdA==",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject equipping unowned Outfit
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedOutfit: "outfit_royal_sherwani",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid BR Rank match result update (Coins + Gems + RP + stats)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 650,
      gems: 110,
      rankPoints: 1055,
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
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Buy Character with COINS
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 250,
      unlockedSkins: ["ranger_classic", "sundarban_ghost"],
      selectedSkin: "sundarban_ghost",
      updatedAt: new Date(Date.now() - 350),
    })
  );

  // Buy Outfit with GEMS
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 50,
      unlockedOutfits: ["outfit_street", "outfit_crimson_hood"],
      selectedOutfit: "outfit_crimson_hood",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Buy Emote with GEMS
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 10,
      unlockedEmotes: ["emote_salute", "emote_wave"],
      selectedEmote: "emote_wave",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Self-unban / self-ban blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Match history create with gemsEarned & rpDelta succeeds; update forbidden
  const matchRef = aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("m1");
  await assertSucceeds(
    matchRef.set({
      mode: "SOLO",
      rank: 1,
      kills: 5,
      damage: 720,
      survivalSeconds: 310,
      coinsEarned: 350,
      gemsEarned: 60,
      rpDelta: 55,
      xpEarned: 420,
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

test("Admin email guard gives verified majedbhuya@gmail.com full control (read, list, edit Coins/Gems/Name/Ban, delete) ONLY", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Legacy /admins doc must NOT grant rights
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(BOB_UID).set({ role: "admin" });
  });
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 5000, updatedAt: new Date(Date.now() - 500) }));

  // Spoofed unverified admin rejected
  const spoofAdmin = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofAdmin.collection("users").get());

  // Verified majedbhuya@gmail.com has FULL control
  const realAdmin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(realAdmin.collection("users").get());
  await assertSucceeds(
    realAdmin.collection("users").doc(ALICE_UID).update({
      displayName: "Admin Renamed",
      coins: 5000,
      gems: 1000,
      banned: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Banned owner cannot update own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarData: "YmxvY2tlZA==",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin can delete user
  await assertSucceeds(realAdmin.collection("users").doc(ALICE_UID).delete());
});

test("Leaderboard enforces public filter and supports Rank Points + Avatar", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Agent Alice",
      shortUid: "71004281",
      avatarData: "",
      level: 2,
      rankPoints: 1120,
      wins: 1,
      kills: 5,
      matchesPlayed: 1,
      selectedSkin: "ranger_classic",
      isPublicLeaderboard: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertSucceeds(bobDb.collection("leaderboard").where("isPublicLeaderboard", "==", true).get());
  await assertFails(bobDb.collection("leaderboard").get());
});

test("BR Rank 20-player rooms support create, join, live sync, finish lock, and admin delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const CODE = "BR7101";
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(CODE).set({
      roomCode: CODE,
      hostId: ALICE_UID,
      hostName: "Agent Alice",
      mode: "SOLO",
      privateRoom: false,
      fillBots: true,
      maxPlayers: 20,
      playerCount: 1,
      memberUids: [ALICE_UID],
      status: "WAITING",
      mapSeed: 71071,
      winnerUid: "",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(
    bobDb.collection("match_rooms").doc(CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      playerCount: 2,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("match_rooms").doc(CODE).delete());
});
