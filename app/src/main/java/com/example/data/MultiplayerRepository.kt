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
import kotlin.random.Random

class MultiplayerRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val roomsCol = db.collection("match_rooms")

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google first.")

    fun isVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(GameCatalog.ADMIN_EMAIL, ignoreCase = true)
    }

    fun observePublicRooms(userId: String): Flow<List<MatchRoom>> = flow {
        emitAll(
            roomsCol
                .whereEqualTo("privateRoom", false)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.parsedStatus != RoomStatus.FINISHED }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, "match_rooms", userId)
                    throw error
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<MatchRoom>> = flow {
        emitAll(
            roomsCol
                .whereArrayContains("memberUids", userId)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, "match_rooms", userId)
                    throw error
                }
        )
    }

    fun observeAllRoomsForAdmin(userId: String): Flow<List<MatchRoom>> = flow {
        if (!isVerifiedAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            roomsCol
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, "match_rooms", userId)
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String, userId: String): Flow<MatchRoom?> = flow {
        emitAll(
            roomsCol.document(roomId)
                .snapshots()
                .map { snap ->
                    snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, "match_rooms/$roomId", userId)
                    throw error
                }
        )
    }

    fun observeRoomPlayers(roomId: String, userId: String): Flow<List<RoomPlayerState>> = flow {
        emitAll(
            roomsCol.document(roomId)
                .collection("players")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomPlayerState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.teamId }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, "match_rooms/$roomId/players", userId)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        profile: UserProfile,
        mode: GameMode,
        privateRoom: Boolean,
        fillBots: Boolean,
        maxPlayers: Int
    ): Result<String> {
        var path = "match_rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            val safeMax = maxPlayers.coerceIn(2, 16).toLong()
            val roomRef = roomsCol.document(code)
            val playerRef = roomRef.collection("players").document(uid)
            path = roomRef.path

            val seed = Random.nextInt(1000, 999999).toLong()
            val cleanName = sanitizeName(profile.displayName)
            val roomPayload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "hostName" to cleanName,
                "mode" to mode.name,
                "privateRoom" to privateRoom,
                "fillBots" to fillBots,
                "maxPlayers" to safeMax,
                "playerCount" to 1L,
                "memberUids" to listOf(uid),
                "status" to RoomStatus.WAITING.name,
                "mapSeed" to seed,
                "winnerUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(roomPayload).await()
            playerRef.set(initialPlayerPayload(uid, code, cleanName, profile, teamId = 1L, ready = true)).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(rawCode: String, profile: UserProfile): Result<String> {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (code.length != 6) return Result.failure(IllegalArgumentException("Enter a 6-character room code"))
        val path = "match_rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = roomsCol.document(code)
            val playerRef = roomRef.collection("players").document(uid)
            val cleanName = sanitizeName(profile.displayName)

            var assignedTeam = 1L
            var alreadyMember = false

            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) error("Room $code not found")
                val room = snap.toObject(MatchRoom::class.java) ?: error("Invalid room data")
                if (uid in room.memberUids) {
                    alreadyMember = true
                    return@runTransaction
                }
                if (room.parsedStatus != RoomStatus.WAITING) error("Match already started")
                if (room.memberUids.size >= room.maxPlayers.toInt()) error("Room is full")
                val newMembers = room.memberUids + uid
                assignedTeam = when (room.parsedMode) {
                    GameMode.SOLO -> newMembers.size.toLong().coerceIn(1L, 16L)
                    GameMode.DUO -> ((newMembers.size - 1) / 2 + 1).toLong().coerceIn(1L, 16L)
                    GameMode.SQUAD -> ((newMembers.size - 1) / 4 + 1).toLong().coerceIn(1L, 16L)
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "playerCount" to newMembers.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            if (!alreadyMember) {
                playerRef.set(initialPlayerPayload(uid, code, cleanName, profile, teamId = assignedTeam, ready = false)).await()
            }
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setReady(roomId: String, ready: Boolean): Result<Unit> {
        val path = "match_rooms/$roomId/players"
        return try {
            val uid = requireUserId()
            roomsCol.document(roomId).collection("players").document(uid)
                .update(mapOf("ready" to ready, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomOptions(
        roomId: String,
        mode: GameMode,
        fillBots: Boolean,
        privateRoom: Boolean
    ): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            requireUserId()
            roomsCol.document(roomId)
                .update(
                    mapOf(
                        "mode" to mode.name,
                        "fillBots" to fillBots,
                        "privateRoom" to privateRoom,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(roomId: String): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            requireUserId()
            roomsCol.document(roomId)
                .update(
                    mapOf(
                        "status" to RoomStatus.PLAYING.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            val uid = requireUserId()
            val roomRef = roomsCol.document(roomId)
            val playerRef = roomRef.collection("players").document(uid)
            val snap = roomRef.get().await()
            val room = snap.toObject(MatchRoom::class.java)
            if (room != null) {
                if (room.hostId == uid && room.parsedStatus == RoomStatus.WAITING) {
                    // Delete player doc first, then room doc
                    try { playerRef.delete().await() } catch (_: Exception) {}
                    roomRef.delete().await()
                } else if (uid in room.memberUids) {
                    val remaining = room.memberUids.filter { it != uid }
                    roomRef.update(
                        mapOf(
                            "memberUids" to remaining,
                            "playerCount" to remaining.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    try { playerRef.delete().await() } catch (_: Exception) {}
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoomAsAdmin(roomId: String): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            check(isVerifiedAdmin()) { "Admin access restricted to ${GameCatalog.ADMIN_EMAIL}" }
            val players = roomsCol.document(roomId).collection("players")
                .whereEqualTo("roomId", roomId)
                .get()
                .await()
            for (doc in players.documents) {
                try { doc.reference.delete().await() } catch (_: Exception) {}
            }
            roomsCol.document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPlayerLiveState(
        roomId: String,
        x: Float,
        y: Float,
        aimAngle: Float,
        health: Float,
        armor: Float,
        alive: Boolean,
        weaponCode: String,
        kills: Int,
        firing: Boolean,
        fireSeq: Long
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            roomsCol.document(roomId).collection("players").document(uid)
                .update(
                    mapOf(
                        "x" to x.toDouble().coerceIn(0.0, 3600.0),
                        "y" to y.toDouble().coerceIn(0.0, 3600.0),
                        "aimAngle" to aimAngle.toDouble().coerceIn(-7.0, 7.0),
                        "health" to health.toDouble().coerceIn(0.0, 100.0),
                        "armor" to armor.toDouble().coerceIn(0.0, 100.0),
                        "alive" to alive,
                        "weaponCode" to weaponCode.take(16),
                        "kills" to kills.toLong().coerceIn(0L, 49L),
                        "firing" to firing,
                        "fireSeq" to fireSeq.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Do not crash live 60 FPS match on transient sync hiccup; log structured error
            handleFirestoreError(e, OperationType.UPDATE, "match_rooms/$roomId/players/$uid")
        }
    }

    suspend fun markRoomFinished(roomId: String, winnerUid: String) {
        if (auth.currentUser == null) return
        try {
            roomsCol.document(roomId)
                .update(
                    mapOf(
                        "status" to RoomStatus.FINISHED.name,
                        "winnerUid" to winnerUid.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "match_rooms/$roomId")
        }
    }

    private fun initialPlayerPayload(
        uid: String,
        roomId: String,
        cleanName: String,
        profile: UserProfile,
        teamId: Long,
        ready: Boolean
    ): Map<String, Any> = mapOf(
        "playerId" to uid,
        "roomId" to roomId,
        "displayName" to cleanName,
        "skinId" to profile.selectedSkin,
        "weaponSkinId" to profile.selectedWeaponSkin,
        "teamId" to teamId,
        "ready" to ready,
        "alive" to true,
        "x" to 1700.0,
        "y" to 1000.0,
        "aimAngle" to 0.0,
        "health" to 100.0,
        "armor" to 25.0,
        "weaponCode" to "AR",
        "kills" to 0L,
        "firing" to false,
        "fireSeq" to 0L,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    private fun sanitizeName(raw: String): String {
        val t = raw.trim().replace(Regex("\\s+"), " ").take(24)
        return if (t.length < 2) "Agent 71" else t
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, userId: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val toLog = fsError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
