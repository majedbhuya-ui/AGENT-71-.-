package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoomStatus {
    WAITING, STARTING, PLAYING, FINISHED
}

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "Agent 71",
    val mode: String = GameMode.SOLO.name,
    val privateRoom: Boolean = false,
    val fillBots: Boolean = true,
    val maxPlayers: Long = 8L,
    val playerCount: Long = 1L,
    val memberUids: List<String> = emptyList(),
    val status: String = RoomStatus.WAITING.name,
    val mapSeed: Long = 71L,
    val winnerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMode: GameMode
        get() = enumValues<GameMode>().firstOrNull { it.name == mode } ?: GameMode.SOLO

    val parsedStatus: RoomStatus
        get() = enumValues<RoomStatus>().firstOrNull { it.name == status } ?: RoomStatus.WAITING
}

@Keep
@IgnoreExtraProperties
data class RoomPlayerState(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val roomId: String = "",
    val displayName: String = "Agent 71",
    val skinId: String = GameCatalog.DEFAULT_SKIN_ID,
    val weaponSkinId: String = GameCatalog.DEFAULT_WEAPON_SKIN_ID,
    val teamId: Long = 1L,
    val ready: Boolean = false,
    val alive: Boolean = true,
    val x: Double = 1700.0,
    val y: Double = 1000.0,
    val aimAngle: Double = 0.0,
    val health: Double = 100.0,
    val armor: Double = 25.0,
    val weaponCode: String = "AR",
    val kills: Long = 0L,
    val firing: Boolean = false,
    val fireSeq: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
