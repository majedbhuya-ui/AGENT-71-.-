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
            val today = todayDateKey()

            if (!existing.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to safeEmail,
                    "level" to 1L,
                    "xp" to 0L,
                    "coins" to 300L,
                    "wins" to 0L,
                    "kills" to 0L,
                    "matchesPlayed" to 0L,
                    "totalDamage" to 0L,
                    "selectedSkin" to GameCatalog.DEFAULT_SKIN_ID,
                    "selectedWeaponSkin" to GameCatalog.DEFAULT_WEAPON_SKIN_ID,
                    "unlockedSkins" to listOf(GameCatalog.DEFAULT_SKIN_ID),
                    "unlockedWeaponSkins" to listOf(GameCatalog.DEFAULT_WEAPON_SKIN_ID),
                    "preferredMode" to GameMode.SOLO.name,
                    "claimedMissions" to emptyList<String>(),
                    "dailyDateKey" to today,
                    "dailyKills" to 0L,
                    "dailyMatches" to 0L,
                    "dailyDamage" to 0L,
                    "dailyWins" to 0L,
                    "dailyTopTen" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            }

            val boardExisting = boardRef.get().await()
            if (!boardExisting.exists()) {
                val profile = userRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val boardPayload = mapOf(
                    "userId" to uid,
                    "displayName" to sanitizeDisplayName(profile?.displayName ?: cleanName),
                    "level" to (profile?.level ?: 1L).coerceIn(1L, 500L),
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
            require(clean.length in 2..24) { "Display name must be 2-24 characters" }
            val userRef = db.collection("users").document(uid)
            val boardRef = db.collection("leaderboard").document(uid)
            path = userRef.path
            userRef.update(
                mapOf("displayName" to clean, "updatedAt" to FieldValue.serverTimestamp())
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
                val profile = snap.toObject(UserProfile::class.java)
                    ?: error("Profile missing")
                if (skin.id in profile.unlockedSkins) {
                    return@runTransaction
                }
                check(profile.coins >= skin.price) { "Insufficient coins" }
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

    suspend fun purchaseWeaponSkin(skin: WeaponSkin): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java)
                    ?: error("Profile missing")
                if (skin.id in profile.unlockedWeaponSkins) {
                    return@runTransaction
                }
                check(profile.coins >= skin.price) { "Insufficient coins" }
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
            val safeKills = result.kills.coerceIn(0, 49)
            val safeDamage = result.damage.coerceIn(0, 50000)
            val safeSurvival = result.survivalSeconds.coerceIn(0, 3600)
            val safeCoins = result.coinsEarned.coerceIn(0, 2000)
            val safeXp = result.xpEarned.coerceIn(0, 2500)
            val isWin = if (safeRank == 1) 1L else 0L
            val isTop10 = if (safeRank <= 10) 1L else 0L

            var finalDisplayName = "Agent 71"
            var finalSkin = GameCatalog.DEFAULT_SKIN_ID
            var finalLevel = 1L
            var finalWins = 0L
            var finalKills = 0L
            var finalMatches = 0L

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val p = snap.toObject(UserProfile::class.java) ?: error("Profile missing")
                val sameDay = p.dailyDateKey == today
                val newCoins = p.coins + safeCoins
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
                val newDailyTopTen = (if (sameDay) p.dailyTopTen else 0L) + isTop10

                val prunedClaims = if (sameDay) p.claimedMissions else p.claimedMissions.filter { !it.startsWith("d_") }

                finalDisplayName = sanitizeDisplayName(p.displayName)
                finalSkin = p.selectedSkin
                finalLevel = newLevel
                finalWins = newWins
                finalKills = newKills
                finalMatches = newMatches

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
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
                    "xpEarned" to safeXp.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val boardSnap = boardRef.get().await()
            if (boardSnap.exists()) {
                boardRef.update(
                    mapOf(
                        "displayName" to finalDisplayName,
                        "level" to finalLevel,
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
                        "level" to finalLevel,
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

    private fun sanitizeDisplayName(input: String): String {
        val trimmed = input.trim().replace(Regex("\\s+"), " ").take(24)
        return if (trimmed.length < 2) "Agent 71" else trimmed
    }

    private fun MissionDef.missionClaimKeyCompat(today: String): String =
        if (isDaily) "${id}_$today" else id
}
