package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.MatchResultPayload
import com.example.data.WeaponId

const val WORLD_SIZE = 3400f
const val PARTICIPANT_COUNT = GameCatalog.BR_RANK_PLAYER_COUNT // 20 players in BR Rank
const val PLAYER_RADIUS = 16f

enum class GamePhase {
    COUNTDOWN,
    AIRPLANE,
    PLAYING,
    VICTORY,
    ELIMINATED
}

enum class DropState {
    ON_PLANE,
    SKYDIVING,
    PARACHUTE,
    LANDED
}

data class FlightPath(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val angleRad: Float,
    var progress: Float = 0f // 0f..1f across the island
) {
    val planeX: Float get() = startX + (endX - startX) * progress
    val planeY: Float get() = startY + (endY - startY) * progress
}

data class CloudPuff(
    var x: Float,
    var y: Float,
    val radius: Float,
    val speed: Float,
    val alpha: Float
)

enum class ZoneType(val labelEn: String, val labelBn: String, val groundColor: Long) {
    MODERN_CITY("Clock City", "ক্লক সিটি", 0xFF7D9368),
    SMALL_VILLAGE("Bimasakti Village", "গ্রাম অঞ্চল", 0xFF6B9C49),
    MILITARY_BASE("Mill Base", "মিলিটারি বেস", 0xFF839162),
    FOREST("Peak Forest", "পিক জঙ্গল", 0xFF3E7A38),
    WAREHOUSES("Factory", "ফ্যাক্টরি", 0xFF7A8772),
    OPEN_FIELDS("Open Meadows", "খোলা মাঠ", 0xFF69A842),
    BEACH("Golden Beach", "সমুদ্র সৈকত", 0xFFE6C884),
    INDUSTRIAL("Shipyard", "শিপইয়ার্ড", 0xFF76827D),
    RIVER("Padma River", "পদ্মা নদী", 0xFF19A5C7)
}

data class RectF(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width get() = right - left
    val height get() = bottom - top
    val centerX get() = (left + right) * 0.5f
    val centerY get() = (top + bottom) * 0.5f

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom
}

data class Building(
    val rect: RectF,
    val walls: List<RectF>,
    val roofColor: Long,
    val floorColor: Long,
    val zone: ZoneType,
    val label: String = ""
)

data class Bridge(
    val rect: RectF,
    val horizontal: Boolean
)

enum class ObstacleKind {
    TREE,
    ROCK,
    CONTAINER_ORANGE,
    CONTAINER_BLUE,
    CONTAINER_GREEN,
    FUEL_TANK,
    HAY_BALE,
    WATCHTOWER
}

data class Obstacle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val kind: ObstacleKind,
    val rotation: Float = 0f,
    val isRect: Boolean = false,
    val halfW: Float = radius,
    val halfH: Float = radius
)

data class RoadSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val width: Float,
    val isPaved: Boolean = true
)

data class GrassTuft(
    val x: Float,
    val y: Float,
    val size: Float,
    val phase: Float
)

data class ZoneLabel(
    val x: Float,
    val y: Float,
    val zone: ZoneType
)

data class RiverPoint(val x: Float, val y: Float)

data class WorldMap(
    val width: Float,
    val height: Float,
    val riverCenter: List<RiverPoint>,
    val riverHalfWidth: Float,
    val bridges: List<Bridge>,
    val roads: List<RoadSegment>,
    val buildings: List<Building>,
    val obstacles: List<Obstacle>,
    val grassTufts: List<GrassTuft>,
    val zoneLabels: List<ZoneLabel>,
    val beachTopY: Float,
    val zoneRects: List<Pair<RectF, ZoneType>>
) {
    fun riverYAt(x: Float): Float {
        if (riverCenter.isEmpty()) return height * 0.5f
        val clamped = x.coerceIn(riverCenter.first().x, riverCenter.last().x)
        for (i in 0 until riverCenter.lastIndex) {
            val a = riverCenter[i]
            val b = riverCenter[i + 1]
            if (clamped in a.x..b.x) {
                val t = if (b.x == a.x) 0f else (clamped - a.x) / (b.x - a.x)
                return a.y + (b.y - a.y) * t
            }
        }
        return riverCenter.last().y
    }

    fun isOnBridge(x: Float, y: Float): Boolean = bridges.any { it.rect.contains(x, y) }

    fun isInWater(x: Float, y: Float): Boolean {
        if (isOnBridge(x, y)) return false
        val ry = riverYAt(x)
        return kotlin.math.abs(y - ry) < riverHalfWidth
    }

    fun isInOcean(y: Float): Boolean = y > height - 110f

    fun zoneAt(x: Float, y: Float): ZoneType {
        if (isInWater(x, y)) return ZoneType.RIVER
        if (y >= beachTopY) return ZoneType.BEACH
        for ((rect, zone) in zoneRects) {
            if (rect.contains(x, y)) return zone
        }
        return ZoneType.OPEN_FIELDS
    }
}

enum class LootKind {
    WEAPON,
    AMMO,
    ARMOR_LV1,
    ARMOR_LV2,
    ARMOR_LV3,
    MEDKIT,
    BACKPACK
}

data class LootItem(
    val id: Int,
    var x: Float,
    var y: Float,
    val kind: LootKind,
    val weapon: WeaponId? = null,
    val amount: Int = 1,
    var collected: Boolean = false
)

data class SupplyCrate(
    val id: Int,
    val x: Float,
    val y: Float,
    var opened: Boolean = false,
    val tier: Int = 2,
    val sparklePhase: Float = 0f
)

data class WeaponSlot(
    var weapon: WeaponId,
    var magAmmo: Int,
    var reserveAmmo: Int
)

enum class BotAiState {
    MOVE_TO_ZONE,
    LOOT,
    ENGAGE,
    TAKE_COVER
}

class Combatant(
    val id: Int,
    var name: String,
    val isPlayer: Boolean,
    val isBot: Boolean,
    val teamId: Int,
    var x: Float,
    var y: Float,
    var aimAngle: Float = 0f,
    var health: Float = 100f,
    var maxHealth: Float = 100f,
    var armor: Float = 0f,
    var armorTier: Int = 0,
    var medkits: Int = 1,
    var backpackLevel: Int = 1,
    var alive: Boolean = true,
    var kills: Int = 0,
    var damageDealt: Float = 0f,
    var skinId: String = GameCatalog.DEFAULT_SKIN_ID,
    var outfitId: String = GameCatalog.DEFAULT_OUTFIT_ID,
    var weaponSkinId: String = GameCatalog.DEFAULT_WEAPON_SKIN_ID,
    var speedBonus: Float = 0f,
    var reloadFactor: Float = 1f,
    val isRemoteHuman: Boolean = false,
    val remoteUid: String = "",
    var netTargetX: Float = x,
    var netTargetY: Float = y,
    var netTargetAim: Float = aimAngle,
    var netLastFireSeq: Long = 0L,
    var dropState: DropState = DropState.ON_PLANE,
    var altitude: Float = 1.0f, // 1.0 = plane altitude, <=0.40 = parachute opens, 0 = landed
    var jumpAtProgress: Float = 0.5f,
    var dropTargetX: Float = x,
    var dropTargetY: Float = y,
    var parachuteColorHex: Long = 0xFFFF6B00
) {
    val slots: Array<WeaponSlot?> = arrayOf(
        WeaponSlot(WeaponId.A71_RIFLE, WeaponId.A71_RIFLE.magSize, 60),
        null,
        WeaponSlot(WeaponId.DELTA_PISTOL, WeaponId.DELTA_PISTOL.magSize, 45)
    )
    var activeSlotIndex: Int = 0
    var fireCooldown: Float = 0f
    var reloadTimer: Float = 0f
    var isReloading: Boolean = false
    var healTimer: Float = 0f
    var isHealing: Boolean = false
    var dashTimer: Float = 0f
    var dashCooldown: Float = 0f
    var dashDirX: Float = 1f
    var dashDirY: Float = 0f
    var walkCycle: Float = 0f
    var muzzleFlashTimer: Float = 0f
    var hitFlashTimer: Float = 0f
    var recoilOffset: Float = 0f
    var stepSoundTimer: Float = 0f
    var lastHitById: Int = -1
    var inWater: Boolean = false
    var emoteTimer: Float = 0f
    var activeEmoteEmoji: String = ""
    var aiState: BotAiState = BotAiState.MOVE_TO_ZONE
    var aiThinkTimer: Float = 0f
    var aiStrafeDir: Float = 1f
    var aiReactionTimer: Float = 0f
    var aiBurstTimer: Float = 0f
    var aiTargetX: Float = x
    var aiTargetY: Float = y
    var aiTargetEnemyId: Int = -1

    val activeSlot: WeaponSlot
        get() = slots[activeSlotIndex] ?: slots[2] ?: slots[0]!!

    val isGrounded: Boolean get() = dropState == DropState.LANDED

    val ammoMultiplier: Float
        get() = when (backpackLevel) {
            3 -> 1.8f
            2 -> 1.4f
            else -> 1.0f
        }
}

class Projectile(
    var x: Float,
    var y: Float,
    var prevX: Float,
    var prevY: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val ownerId: Int,
    val ownerTeamId: Int,
    val color: Color,
    var life: Float,
    val maxRange: Float,
    var traveled: Float = 0f,
    val isSniper: Boolean = false
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val size: Float,
    var life: Float,
    val maxLife: Float
)

class DamageNumber(
    var x: Float,
    var y: Float,
    val value: Int,
    val color: Color,
    var life: Float,
    val maxLife: Float = 0.7f
)

data class KillFeedEntry(
    val killerName: String,
    val victimName: String,
    val weaponCode: String,
    val killerIsPlayer: Boolean,
    val timestamp: Float
)

data class GunfirePing(
    val x: Float,
    val y: Float,
    var life: Float
)

data class SafeZoneState(
    var phase: Int = 1,
    var centerX: Float = WORLD_SIZE * 0.5f,
    var centerY: Float = WORLD_SIZE * 0.5f,
    var radius: Float = WORLD_SIZE * 0.68f,
    var nextCenterX: Float = WORLD_SIZE * 0.5f,
    var nextCenterY: Float = WORLD_SIZE * 0.5f,
    var nextRadius: Float = WORLD_SIZE * 0.42f,
    var startCenterX: Float = WORLD_SIZE * 0.5f,
    var startCenterY: Float = WORLD_SIZE * 0.5f,
    var startRadius: Float = WORLD_SIZE * 0.68f,
    var timer: Float = 26f,
    var shrinking: Boolean = false,
    var damagePerSec: Float = 2.0f
)

data class HudWeaponSlotState(
    val weapon: WeaponId?,
    val magAmmo: Int,
    val reserveAmmo: Int
)

data class MatchHudSnapshot(
    val phase: GamePhase = GamePhase.COUNTDOWN,
    val countdownSeconds: Int = 2,
    val mode: GameMode = GameMode.SOLO,
    val aliveCount: Int = PARTICIPANT_COUNT,
    val onPlaneCount: Int = PARTICIPANT_COUNT,
    val dropState: DropState = DropState.ON_PLANE,
    val altitudePercent: Int = 100,
    val planeProgress: Float = 0f,
    val kills: Int = 0,
    val damageDealt: Int = 0,
    val survivalSeconds: Int = 0,
    val health: Int = 100,
    val maxHealth: Int = 100,
    val armor: Int = 0,
    val armorTier: Int = 0,
    val medkits: Int = 1,
    val backpackLevel: Int = 1,
    val activeSlot: Int = 0,
    val slots: List<HudWeaponSlotState> = emptyList(),
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val dashCooldownFraction: Float = 0f,
    val zoneTimer: Int = 26,
    val zoneShrinking: Boolean = false,
    val outsideSafeZone: Boolean = false,
    val currentZone: ZoneType = ZoneType.OPEN_FIELDS,
    val nearLootLabel: String? = null,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val fps: Int = 60,
    val rank: Int = PARTICIPANT_COUNT,
    val matchResult: MatchResultPayload? = null,
    val inWater: Boolean = false
)

interface MatchTransport {
    fun sendInput(moveX: Float, moveY: Float, aimAngle: Float, firing: Boolean)
    fun onMatchEnded(result: MatchResultPayload)
}
