package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.offlineProfileDataStore by preferencesDataStore(name = "agent71_offline_profile")

/**
 * Local fallback persistence strictly used when the APK is compiled without google-services.json
 * so users can still test Characters, Vault, Store, Daily Missions, Gallery Avatar, 7-day name lock,
 * Coins, Gems, and BR Rank without crashing. When Firebase is configured, Firestore is authoritative.
 */
class LocalProfileStore(private val context: Context) {
    private val kName = stringPreferencesKey("name")
    private val kUid = stringPreferencesKey("short_uid")
    private val kAvatar = stringPreferencesKey("avatar_data")
    private val kLevel = longPreferencesKey("level")
    private val kXp = longPreferencesKey("xp")
    private val kCoins = longPreferencesKey("coins")
    private val kGems = longPreferencesKey("gems")
    private val kRp = longPreferencesKey("rp")
    private val kWins = longPreferencesKey("wins")
    private val kKills = longPreferencesKey("kills")
    private val kMatches = longPreferencesKey("matches")
    private val kDamage = longPreferencesKey("damage")
    private val kSkin = stringPreferencesKey("skin")
    private val kOutfit = stringPreferencesKey("outfit")
    private val kEmote = stringPreferencesKey("emote")
    private val kWeaponSkin = stringPreferencesKey("wskin")
    private val kUnlockedSkins = stringPreferencesKey("unlocked_skins")
    private val kUnlockedOutfits = stringPreferencesKey("unlocked_outfits")
    private val kUnlockedEmotes = stringPreferencesKey("unlocked_emotes")
    private val kUnlockedWeaponSkins = stringPreferencesKey("unlocked_wskins")
    private val kClaimed = stringPreferencesKey("claimed_missions")
    private val kDailyKey = stringPreferencesKey("daily_key")
    private val kDailyKills = longPreferencesKey("daily_kills")
    private val kDailyMatches = longPreferencesKey("daily_matches")
    private val kDailyDmg = longPreferencesKey("daily_dmg")
    private val kDailyWins = longPreferencesKey("daily_wins")
    private val kDailyTop = longPreferencesKey("daily_top")
    private val kLastNameChange = longPreferencesKey("last_name_change_ms")
    private val kBanned = booleanPreferencesKey("banned")

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val profileFlow: Flow<UserProfile> = context.offlineProfileDataStore.data.map { p ->
        val uid = p[kUid] ?: "71004281"
        val lastMs = p[kLastNameChange] ?: 0L
        UserProfile(
            id = "offline_$uid",
            userId = "offline_$uid",
            shortUid = uid,
            displayName = p[kName] ?: "Player_71",
            email = "Offline Local Save",
            avatarData = p[kAvatar] ?: "",
            level = p[kLevel] ?: 1L,
            xp = p[kXp] ?: 0L,
            coins = p[kCoins] ?: 500L,
            gems = p[kGems] ?: 100L,
            rankPoints = p[kRp] ?: 1000L,
            wins = p[kWins] ?: 0L,
            kills = p[kKills] ?: 0L,
            matchesPlayed = p[kMatches] ?: 0L,
            totalDamage = p[kDamage] ?: 0L,
            selectedSkin = p[kSkin] ?: GameCatalog.DEFAULT_SKIN_ID,
            selectedOutfit = p[kOutfit] ?: GameCatalog.DEFAULT_OUTFIT_ID,
            selectedEmote = p[kEmote] ?: GameCatalog.DEFAULT_EMOTE_ID,
            selectedWeaponSkin = p[kWeaponSkin] ?: GameCatalog.DEFAULT_WEAPON_SKIN_ID,
            unlockedSkins = decodeList(p[kUnlockedSkins], listOf(GameCatalog.DEFAULT_SKIN_ID)),
            unlockedOutfits = decodeList(p[kUnlockedOutfits], listOf(GameCatalog.DEFAULT_OUTFIT_ID)),
            unlockedEmotes = decodeList(p[kUnlockedEmotes], listOf(GameCatalog.DEFAULT_EMOTE_ID)),
            unlockedWeaponSkins = decodeList(p[kUnlockedWeaponSkins], listOf(GameCatalog.DEFAULT_WEAPON_SKIN_ID)),
            claimedMissions = decodeList(p[kClaimed], emptyList()),
            dailyDateKey = p[kDailyKey] ?: todayKey(),
            dailyKills = p[kDailyKills] ?: 0L,
            dailyMatches = p[kDailyMatches] ?: 0L,
            dailyDamage = p[kDailyDmg] ?: 0L,
            dailyWins = p[kDailyWins] ?: 0L,
            dailyTopTen = p[kDailyTop] ?: 0L,
            banned = p[kBanned] ?: false,
            lastNameChangeAt = if (lastMs > 0L) Timestamp(Date(lastMs)) else null
        )
    }

    suspend fun updateName(raw: String): Result<Unit> {
        val clean = raw.trim().replace(Regex("\\s+"), " ").take(24)
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Name must be 2–24 characters"))
        val cur = profileFlow.first()
        val rem = cur.remainingNameCooldownMs()
        if (rem > 0L) {
            val days = ((rem / 86_400_000L) + 1L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Name locked for $days more day(s)."))
        }
        context.offlineProfileDataStore.edit {
            it[kName] = clean
            it[kLastNameChange] = System.currentTimeMillis()
        }
        return Result.success(Unit)
    }

    suspend fun updateAvatar(base64: String) {
        context.offlineProfileDataStore.edit { it[kAvatar] = base64 }
    }

    suspend fun equipSkin(id: String) = context.offlineProfileDataStore.edit { it[kSkin] = id }
    suspend fun equipOutfit(id: String) = context.offlineProfileDataStore.edit { it[kOutfit] = id }
    suspend fun equipEmote(id: String) = context.offlineProfileDataStore.edit { it[kEmote] = id }
    suspend fun equipWeaponSkin(id: String) = context.offlineProfileDataStore.edit { it[kWeaponSkin] = id }

    suspend fun buyCharacter(skin: AgentSkin): Result<Unit> {
        val cur = profileFlow.first()
        if (skin.id in cur.unlockedSkins) { equipSkin(skin.id); return Result.success(Unit) }
        if (cur.coins < skin.price) return Result.failure(IllegalStateException("Not enough Coins"))
        context.offlineProfileDataStore.edit {
            it[kCoins] = cur.coins - skin.price
            it[kUnlockedSkins] = encodeList((cur.unlockedSkins + skin.id).distinct())
            it[kSkin] = skin.id
        }
        return Result.success(Unit)
    }

    suspend fun buyOutfit(outfit: OutfitDef): Result<Unit> {
        val cur = profileFlow.first()
        if (outfit.id in cur.unlockedOutfits) { equipOutfit(outfit.id); return Result.success(Unit) }
        if (cur.gems < outfit.priceGems) return Result.failure(IllegalStateException("Not enough Gems"))
        context.offlineProfileDataStore.edit {
            it[kGems] = cur.gems - outfit.priceGems
            it[kUnlockedOutfits] = encodeList((cur.unlockedOutfits + outfit.id).distinct())
            it[kOutfit] = outfit.id
        }
        return Result.success(Unit)
    }

    suspend fun buyEmote(emote: EmoteDef): Result<Unit> {
        val cur = profileFlow.first()
        if (emote.id in cur.unlockedEmotes) { equipEmote(emote.id); return Result.success(Unit) }
        if (cur.gems < emote.priceGems) return Result.failure(IllegalStateException("Not enough Gems"))
        context.offlineProfileDataStore.edit {
            it[kGems] = cur.gems - emote.priceGems
            it[kUnlockedEmotes] = encodeList((cur.unlockedEmotes + emote.id).distinct())
            it[kEmote] = emote.id
        }
        return Result.success(Unit)
    }

    suspend fun buyWeaponSkin(skin: WeaponSkin): Result<Unit> {
        val cur = profileFlow.first()
        if (skin.id in cur.unlockedWeaponSkins) { equipWeaponSkin(skin.id); return Result.success(Unit) }
        if (cur.coins < skin.price) return Result.failure(IllegalStateException("Not enough Coins"))
        context.offlineProfileDataStore.edit {
            it[kCoins] = cur.coins - skin.price
            it[kUnlockedWeaponSkins] = encodeList((cur.unlockedWeaponSkins + skin.id).distinct())
            it[kWeaponSkin] = skin.id
        }
        return Result.success(Unit)
    }

    suspend fun claimMission(mission: MissionDef): Result<Unit> {
        val cur = profileFlow.first()
        val today = todayKey()
        val key = cur.missionClaimKey(mission, today)
        if (key in cur.claimedMissions) return Result.failure(IllegalStateException("Already claimed"))
        if (cur.missionProgress(mission, today) < mission.target) return Result.failure(IllegalStateException("Not completed yet"))
        val newXp = cur.xp + mission.rewardXp
        val newLvl = GameCatalog.levelFromXp(newXp).toLong()
        context.offlineProfileDataStore.edit {
            it[kCoins] = cur.coins + mission.rewardCoins
            it[kGems] = cur.gems + mission.rewardGems
            it[kXp] = newXp
            it[kLevel] = newLvl
            it[kClaimed] = encodeList((cur.claimedMissions + key).distinct().takeLast(40))
        }
        return Result.success(Unit)
    }

    suspend fun recordMatch(result: MatchResultPayload) {
        val cur = profileFlow.first()
        val today = todayKey()
        val sameDay = cur.dailyDateKey == today
        val isWin = if (result.rank == 1) 1L else 0L
        val isTop5 = if (result.rank <= 5) 1L else 0L
        val newXp = cur.xp + result.xpEarned
        val newLvl = GameCatalog.levelFromXp(newXp).toLong()
        context.offlineProfileDataStore.edit {
            it[kCoins] = cur.coins + result.coinsEarned
            it[kGems] = cur.gems + result.gemsEarned
            it[kRp] = (cur.rankPoints + result.rpDelta).coerceAtLeast(0L)
            it[kXp] = newXp
            it[kLevel] = newLvl
            it[kWins] = cur.wins + isWin
            it[kKills] = cur.kills + result.kills
            it[kMatches] = cur.matchesPlayed + 1L
            it[kDamage] = cur.totalDamage + result.damage
            it[kDailyKey] = today
            it[kDailyKills] = (if (sameDay) cur.dailyKills else 0L) + result.kills
            it[kDailyMatches] = (if (sameDay) cur.dailyMatches else 0L) + 1L
            it[kDailyDmg] = (if (sameDay) cur.dailyDamage else 0L) + result.damage
            it[kDailyWins] = (if (sameDay) cur.dailyWins else 0L) + isWin
            it[kDailyTop] = (if (sameDay) cur.dailyTopTen else 0L) + isTop5
            if (!sameDay) {
                it[kClaimed] = encodeList(cur.claimedMissions.filter { k -> !k.startsWith("d_") })
            }
        }
    }

    private fun encodeList(items: List<String>): String = items.joinToString(",")
    private fun decodeList(raw: String?, fallback: List<String>): List<String> =
        raw?.split(",")?.filter { it.isNotBlank() } ?: fallback
}
