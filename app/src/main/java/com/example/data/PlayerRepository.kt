package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MatchResultPayload(
    val mode: GameMode,
    val rank: Int,
    val kills: Int,
    val damage: Int,
    val survivalSeconds: Int,
    val coinsEarned: Int,
    val gemsEarned: Int = 0,
    val rpDelta: Int = 0,
    val xpEarned: Int
)

class PlayerRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rankPoints }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryRecord>> = flow {
        val path = "users/$userId/match_history"
        emitAll(
            db.collection("users").document(userId)
                .collection("match_history")
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("isPublicLeaderboard", true)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(rawName: String?, email: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            val existing = userRef.get().await()
            val cleanName = sanitizeDisplayName(rawName ?: email?.substringBefore("@") ?: "Agent 71")
            val safeEmail = (email ?: "").take(160)
            val shortUid = GameCatalog.shortUidFrom(uid)
            val today = todayDateKey()

            if (!existing.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to safeEmail,
                    "shortUid" to shortUid,
                    "avatarData" to "",
                    "level" to 1L,
                    "xp" to 0L,
                    "coins" to 300L,
                    "gems" to 50L,
                    "rankPoints" to 1000L,
                    "wins" to 0L,
                    "kills" to 0L,
                    "matchesPlayed" to 0L,
                    "totalDamage" to 0L,
                    "selectedSkin" to GameCatalog.DEFAULT_SKIN_ID,
                    "selectedOutfit" to GameCatalog.DEFAULT_OUTFIT_ID,
                    "selectedEmote" to GameCatalog.DEFAULT_EMOTE_ID,
                    "selectedWeaponSkin" to GameCatalog.DEFAULT_WEAPON_SKIN_ID,
                    "unlockedSkins" to listOf(GameCatalog.DEFAULT_SKIN_ID),
                    "unlockedOutfits" to listOf(GameCatalog.DEFAULT_OUTFIT_ID),
                    "unlockedEmotes" to listOf(GameCatalog.DEFAULT_EMOTE_ID),
                    "unlockedWeaponSkins" to listOf(GameCatalog.DEFAULT_WEAPON_SKIN_ID),
                    "preferredMode" to GameMode.SOLO.name,
                    "claimedMissions" to emptyList<String>(),
                    "dailyDateKey" to today,
                    "dailyKills" to 0L,
                    "dailyMatches" to 0L,
                    "dailyDamage" to 0L,
                    "dailyWins" to 0L,
                    "dailyTopTen" to 0L,
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            } else if (existing.getString("shortUid").isNullOrBlank()) {
                runCatching {
                    userRef.update(mapOf("shortUid" to shortUid, "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }

            val boardExisting = boardRef.get().await()
            if (!boardExisting.exists()) {
                val profile = userRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val boardPayload = mapOf(
                    "userId" to uid,
                    "displayName" to sanitizeDisplayName(profile?.displayName ?: cleanName),
                    "shortUid" to (profile?.displayUid ?: shortUid),
                    "avatarData" to (profile?.avatarData ?: ""),
                    "level" to (profile?.level ?: 1L).coerceIn(1L, 500L),
                    "rankPoints" to (profile?.rankPoints ?: 1000L).coerceIn(0L, 50000L),
                    "wins" to (profile?.wins ?: 0L).coerceAtLeast(0L),
                    "kills" to (profile?.kills ?: 0L).coerceAtLeast(0L),
                    "matchesPlayed" to (profile?.matchesPlayed ?: 0L).coerceAtLeast(0L),
                    "selectedSkin" to (profile?.selectedSkin ?: GameCatalog.DEFAULT_SKIN_ID),
                    "isPublicLeaderboard" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                boardRef.set(boardPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val clean = sanitizeDisplayName(newName)
            require(clean.length in 2..24) { "Display name must be 2–24 characters" }
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            path = userRef.path

            val snap = userRef.get().await()
            val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val rem = profile?.remainingNameCooldownMs() ?: 0L
            if (rem > 0L) {
                val days = ((rem / 86_400_000L) + 1L).coerceAtLeast(1L)
                error("Name can be changed again in $days day(s).")
            }

            userRef.update(
                mapOf(
                    "displayName" to clean,
                    "lastNameChangeAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf("displayName" to clean, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAvatar(base64Thumbnail: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(base64Thumbnail.length <= 24_000) { "Avatar image too large" }
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("avatarData" to base64Thumbnail, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf("avatarData" to base64Thumbnail, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredMode(mode: GameMode): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("preferredMode" to mode.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipSkin(skinId: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("selectedSkin" to skinId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf("selectedSkin" to skinId, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipOutfit(outfitId: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("selectedOutfit" to outfitId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipEmote(emoteId: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("selectedEmote" to emoteId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipWeaponSkin(weaponSkinId: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("selectedWeaponSkin" to weaponSkinId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseAgentSkin(skin: AgentSkin): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                if (skin.id in profile.unlockedSkins) return@runTransaction
                check(profile.coins >= skin.price) { "Insufficient Coins" }
                val newCoins = profile.coins - skin.price
                val newUnlocked = (profile.unlockedSkins + skin.id).distinct()
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "unlockedSkins" to newUnlocked,
                        "selectedSkin" to skin.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf("selectedSkin" to skin.id, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseOutfit(outfit: OutfitDef): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                if (outfit.id in profile.unlockedOutfits) return@runTransaction
                check(profile.gems >= outfit.priceGems) { "Insufficient Gems" }
                val newGems = profile.gems - outfit.priceGems
                val newUnlocked = (profile.unlockedOutfits + outfit.id).distinct()
                tx.update(
                    userRef,
                    mapOf(
                        "gems" to newGems,
                        "unlockedOutfits" to newUnlocked,
                        "selectedOutfit" to outfit.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseEmote(emote: EmoteDef): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                if (emote.id in profile.unlockedEmotes) return@runTransaction
                check(profile.gems >= emote.priceGems) { "Insufficient Gems" }
                val newGems = profile.gems - emote.priceGems
                val newUnlocked = (profile.unlockedEmotes + emote.id).distinct()
                tx.update(
                    userRef,
                    mapOf(
                        "gems" to newGems,
                        "unlockedEmotes" to newUnlocked,
                        "selectedEmote" to emote.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseWeaponSkin(skin: WeaponSkin): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                if (skin.id in profile.unlockedWeaponSkins) return@runTransaction
                check(profile.coins >= skin.price) { "Insufficient Coins" }
                val newCoins = profile.coins - skin.price
                val newUnlocked = (profile.unlockedWeaponSkins + skin.id).distinct()
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "unlockedWeaponSkins" to newUnlocked,
                        "selectedWeaponSkin" to skin.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimMission(mission: MissionDef): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val today = todayDateKey()
            val claimKey = mission.missionClaimKeyCompat(today)
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            path = userRef.path
            var updatedLevel = 1L
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                if (claimKey in profile.claimedMissions) error("Already claimed")
                val progress = profile.missionProgress(mission, today)
                check(progress >= mission.target) { "Mission not complete yet" }
                val newCoins = profile.coins + mission.rewardCoins.coerceIn(0, 1000)
                val newGems = profile.gems + mission.rewardGems.coerceIn(0, 200)
                val newXp = profile.xp + mission.rewardXp.coerceIn(0, 1000)
                val newLevel = GameCatalog.levelFromXp(newXp).toLong().coerceAtMost(profile.level + 5L)
                updatedLevel = newLevel
                val prunedClaimed = (profile.claimedMissions.filter { !it.startsWith("d_") || it.endsWith("_$today") } + claimKey)
                    .distinct()
                    .takeLast(40)
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "gems" to newGems,
                        "xp" to newXp,
                        "level" to newLevel,
                        "claimedMissions" to prunedClaimed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf("level" to updatedLevel, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(result: MatchResultPayload): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val today = todayDateKey()
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            val historyRef = userRef.collection("match_history").document()
            path = userRef.path

            val safeRank = result.rank.coerceIn(1, 50)
            val safeKills = result.kills.coerceIn(0, 25)
            val safeDamage = result.damage.coerceIn(0, 50000)
            val safeSurvival = result.survivalSeconds.coerceIn(0, 3600)
            val safeCoins = result.coinsEarned.coerceIn(0, 2000)
            val safeGems = result.gemsEarned.coerceIn(0, 100)
            val safeRpDelta = result.rpDelta.coerceIn(-60, 120)
            val safeXp = result.xpEarned.coerceIn(0, 2500)
            val isWin = if (safeRank == 1) 1L else 0L
            val isTop5 = if (safeRank <= 5) 1L else 0L

            var finalDisplayName = "Agent 71"
            var finalShortUid = GameCatalog.shortUidFrom(uid)
            var finalAvatar = ""
            var finalSkin = GameCatalog.DEFAULT_SKIN_ID
            var finalLevel = 1L
            var finalRp = 1000L
            var finalWins = 0L
            var finalKills = 0L
            var finalMatches = 0L

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val p = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                val sameDay = p.dailyDateKey == today
                val newCoins = p.coins + safeCoins
                val newGems = p.gems + safeGems
                val newRp = (p.rankPoints + safeRpDelta).coerceIn(0L, 50000L)
                val newXp = p.xp + safeXp
                val newLevel = GameCatalog.levelFromXp(newXp).toLong().coerceAtMost(p.level + 5L)
                val newWins = p.wins + isWin
                val newKills = p.kills + safeKills
                val newMatches = p.matchesPlayed + 1L
                val newTotalDamage = p.totalDamage + safeDamage

                val newDailyKills = (if (sameDay) p.dailyKills else 0L) + safeKills
                val newDailyMatches = (if (sameDay) p.dailyMatches else 0L) + 1L
                val newDailyDamage = (if (sameDay) p.dailyDamage else 0L) + safeDamage
                val newDailyWins = (if (sameDay) p.dailyWins else 0L) + isWin
                val newDailyTopTen = (if (sameDay) p.dailyTopTen else 0L) + isTop5

                val prunedClaims = if (sameDay) p.claimedMissions else p.claimedMissions.filter { !it.startsWith("d_") }

                finalDisplayName = sanitizeDisplayName(p.displayName)
                finalShortUid = p.displayUid
                finalAvatar = p.avatarData
                finalSkin = p.selectedSkin
                finalLevel = newLevel
                finalRp = newRp
                finalWins = newWins
                finalKills = newKills
                finalMatches = newMatches

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "gems" to newGems,
                        "rankPoints" to newRp,
                        "xp" to newXp,
                        "level" to newLevel,
                        "wins" to newWins,
                        "kills" to newKills,
                        "matchesPlayed" to newMatches,
                        "totalDamage" to newTotalDamage,
                        "dailyDateKey" to today,
                        "dailyKills" to newDailyKills,
                        "dailyMatches" to newDailyMatches,
                        "dailyDamage" to newDailyDamage,
                        "dailyWins" to newDailyWins,
                        "dailyTopTen" to newDailyTopTen,
                        "claimedMissions" to prunedClaims,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            historyRef.set(
                mapOf(
                    "mode" to result.mode.name,
                    "rank" to safeRank.toLong(),
                    "kills" to safeKills.toLong(),
                    "damage" to safeDamage.toLong(),
                    "survivalSeconds" to safeSurvival.toLong(),
                    "coinsEarned" to safeCoins.toLong(),
                    "gemsEarned" to safeGems.toLong(),
                    "rpDelta" to safeRpDelta.toLong(),
                    "xpEarned" to safeXp.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf(
                        "displayName" to finalDisplayName,
                        "shortUid" to finalShortUid,
                        "avatarData" to finalAvatar,
                        "level" to finalLevel,
                        "rankPoints" to finalRp,
                        "wins" to finalWins,
                        "kills" to finalKills,
                        "matchesPlayed" to finalMatches,
                        "selectedSkin" to finalSkin,
                        "isPublicLeaderboard" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                boardRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to finalDisplayName,
                        "shortUid" to finalShortUid,
                        "avatarData" to finalAvatar,
                        "level" to finalLevel,
                        "rankPoints" to finalRp,
                        "wins" to finalWins,
                        "kills" to finalKills,
                        "matchesPlayed" to finalMatches,
                        "selectedSkin" to finalSkin,
                        "isPublicLeaderboard" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN FULL CONTROL (Strictly enforced by Firestore isAdmin() = verified majedbhuya@gmail.com) ---
    suspend fun adminUpdateUser(
        targetUid: String,
        newName: String? = null,
        coins: Long? = null,
        gems: Long? = null,
        rankPoints: Long? = null,
        level: Long? = null,
        banned: Boolean? = null,
        unlockAll: Boolean = false
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            newName?.let { updates["displayName"] = sanitizeDisplayName(it) }
            coins?.let { updates["coins"] = it.coerceAtLeast(0L) }
            gems?.let { updates["gems"] = it.coerceAtLeast(0L) }
            rankPoints?.let { updates["rankPoints"] = it.coerceIn(0L, 50000L) }
            level?.let { updates["level"] = it.coerceIn(1L, 500L) }
            banned?.let { updates["banned"] = it }
            if (unlockAll) {
                updates["unlockedSkins"] = GameCatalog.agentSkins.map { it.id }
                updates["unlockedOutfits"] = GameCatalog.outfits.map { it.id }
                updates["unlockedEmotes"] = GameCatalog.emotes.map { it.id }
                updates["unlockedWeaponSkins"] = GameCatalog.weaponSkins.map { it.id }
            }
            db.collection("users").document(targetUid).update(updates).await()
            // Sync leaderboard display fields if doc exists
            val boardRef = db.collection("leaderboard").document(targetUid)
            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                val bUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                newName?.let { bUpdates["displayName"] = sanitizeDisplayName(it) }
                rankPoints?.let { bUpdates["rankPoints"] = it.coerceIn(0L, 50000L) }
                level?.let { bUpdates["level"] = it.coerceIn(1L, 500L) }
                boardRef.update(bUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUser(targetUid: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.collection("users").document(targetUid).delete().await()
            runCatching { db.collection("leaderboard").document(targetUid).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDisplayName(input: String): String {
        val trimmed = input.trim().replace(Regex("\\s+"), " ").take(24)
        return if (trimmed.length < 2) "Agent 71" else trimmed
    }

    private fun MissionDef.missionClaimKeyCompat(today: String): String =
        if (isDaily) "${id}_$today" else id
}
