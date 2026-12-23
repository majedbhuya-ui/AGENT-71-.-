package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Agent 71",
    val email: String = "",
    val shortUid: String = "",
    val avatarData: String = "",
    val level: Long = 1L,
    val xp: Long = 0L,
    val coins: Long = 300L,
    val gems: Long = 50L,
    val rankPoints: Long = 1000L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val matchesPlayed: Long = 0L,
    val totalDamage: Long = 0L,
    val selectedSkin: String = GameCatalog.DEFAULT_SKIN_ID,
    val selectedOutfit: String = GameCatalog.DEFAULT_OUTFIT_ID,
    val selectedEmote: String = GameCatalog.DEFAULT_EMOTE_ID,
    val selectedWeaponSkin: String = GameCatalog.DEFAULT_WEAPON_SKIN_ID,
    val unlockedSkins: List<String> = listOf(GameCatalog.DEFAULT_SKIN_ID),
    val unlockedOutfits: List<String> = listOf(GameCatalog.DEFAULT_OUTFIT_ID),
    val unlockedEmotes: List<String> = listOf(GameCatalog.DEFAULT_EMOTE_ID),
    val unlockedWeaponSkins: List<String> = listOf(GameCatalog.DEFAULT_WEAPON_SKIN_ID),
    val preferredMode: String = GameMode.SOLO.name,
    val claimedMissions: List<String> = emptyList(),
    val dailyDateKey: String = "2026-01-01",
    val dailyKills: Long = 0L,
    val dailyMatches: Long = 0L,
    val dailyDamage: Long = 0L,
    val dailyWins: Long = 0L,
    val dailyTopTen: Long = 0L,
    val banned: Boolean = false,
    val lastNameChangeAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val displayUid: String
        get() = shortUid.ifBlank {
            val base = userId.ifBlank { id }
            if (base.isBlank()) "71000001" else GameCatalog.shortUidFrom(base)
        }

    val rankTier: RankTier get() = GameCatalog.rankTierFor(rankPoints)

    fun remainingNameCooldownMs(nowMs: Long = System.currentTimeMillis()): Long {
        val lastMs = lastNameChangeAt?.toDate()?.time ?: return 0L
        if (lastMs <= 0L) return 0L
        val elapsed = nowMs - lastMs
        return (GameCatalog.NAME_CHANGE_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
    }

    fun missionProgress(def: MissionDef, todayKey: String): Int {
        val isToday = dailyDateKey == todayKey
        return when (def.metric) {
            MissionMetric.DAILY_KILLS -> if (isToday) dailyKills.toInt() else 0
            MissionMetric.DAILY_MATCHES -> if (isToday) dailyMatches.toInt() else 0
            MissionMetric.DAILY_DAMAGE -> if (isToday) dailyDamage.toInt() else 0
            MissionMetric.DAILY_TOP_TEN -> if (isToday) dailyTopTen.toInt() else 0
            MissionMetric.TOTAL_WINS -> wins.toInt()
            MissionMetric.TOTAL_KILLS -> kills.toInt()
            MissionMetric.TOTAL_MATCHES -> matchesPlayed.toInt()
            MissionMetric.TOTAL_DAMAGE -> totalDamage.toInt()
        }
    }

    fun missionClaimKey(def: MissionDef, todayKey: String): String =
        if (def.isDaily) "${def.id}_$todayKey" else def.id
}

@Keep
@IgnoreExtraProperties
data class MatchHistoryRecord(
    @DocumentId val id: String = "",
    val mode: String = GameMode.SOLO.name,
    val rank: Long = 20L,
    val kills: Long = 0L,
    val damage: Long = 0L,
    val survivalSeconds: Long = 0L,
    val coinsEarned: Long = 0L,
    val gemsEarned: Long = 0L,
    val rpDelta: Long = 0L,
    val xpEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Agent 71",
    val shortUid: String = "",
    val avatarData: String = "",
    val level: Long = 1L,
    val rankPoints: Long = 1000L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val matchesPlayed: Long = 0L,
    val selectedSkin: String = GameCatalog.DEFAULT_SKIN_ID,
    @get:PropertyName("isPublicLeaderboard")
    @PropertyName("isPublicLeaderboard")
    val isPublicLeaderboard: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LeaderboardSort {
    RANK, WINS, KILLS, LEVEL
}

data class GameSettings(
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.45f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val joystickSensitivity: Float = 1.0f,
    val languageCode: String = "en",
    val showFps: Boolean = true
)
