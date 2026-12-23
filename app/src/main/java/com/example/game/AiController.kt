package com.example.game

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class AiDecision(
    val moveX: Float,
    val moveY: Float,
    val aimAngle: Float,
    val wantsFire: Boolean,
    val wantsHeal: Boolean,
    val wantsReload: Boolean
)

class AiController(private val rng: Random = Random.Default) {

    fun update(
        bot: Combatant,
        dt: Float,
        combatants: List<Combatant>,
        lootItems: List<LootItem>,
        safeZone: SafeZoneState,
        worldMap: WorldMap
    ): AiDecision {
        bot.aiThinkTimer -= dt
        if (bot.aiReactionTimer > 0f) bot.aiReactionTimer -= dt
        if (bot.aiBurstTimer > 0f) bot.aiBurstTimer -= dt

        // Reload immediately if mag empty
        val slot = bot.activeSlot
        val wantsReload = slot.magAmmo == 0 && slot.reserveAmmo > 0 && !bot.isReloading

        val nearestEnemy = findNearestEnemy(bot, combatants, maxRange = 480f)
        val enemyDist = if (nearestEnemy != null) dist(bot.x, bot.y, nearestEnemy.x, nearestEnemy.y) else Float.MAX_VALUE
        val distToZoneCenter = dist(bot.x, bot.y, safeZone.centerX, safeZone.centerY)
        val outsideZone = distToZoneCenter > safeZone.radius * 0.90f
        val wantsHeal = bot.health < 62f && bot.medkits > 0 && !bot.isHealing && enemyDist > 190f && !outsideZone

        if (bot.aiThinkTimer <= 0f) {
            bot.aiThinkTimer = 0.42f + rng.nextFloat() * 0.55f
            if (rng.nextFloat() < 0.42f) bot.aiStrafeDir = -bot.aiStrafeDir

            bot.aiState = when {
                outsideZone -> BotAiState.MOVE_TO_ZONE
                nearestEnemy != null && enemyDist < 440f -> {
                    if (bot.health < 36f && enemyDist < 300f) BotAiState.TAKE_COVER else BotAiState.ENGAGE
                }
                else -> {
                    val nearbyLoot = findNearestLoot(bot, lootItems, 320f)
                    if (nearbyLoot != null && (bot.armor < 70f || bot.medkits < 2)) BotAiState.LOOT else BotAiState.MOVE_TO_ZONE
                }
            }

            when (bot.aiState) {
                BotAiState.MOVE_TO_ZONE -> {
                    // Pick real buildings / POIs inside safe zone like a real player!
                    val zoneBuildings = worldMap.buildings.filter {
                        dist(it.rect.centerX, it.rect.centerY, safeZone.nextCenterX, safeZone.nextCenterY) < safeZone.nextRadius * 0.85f
                    }
                    if (zoneBuildings.isNotEmpty() && rng.nextFloat() < 0.65f) {
                        val b = zoneBuildings[rng.nextInt(zoneBuildings.size)]
                        bot.aiTargetX = b.rect.centerX + rng.nextFloat() * 80f - 40f
                        bot.aiTargetY = b.rect.centerY + rng.nextFloat() * 80f - 40f
                    } else {
                        val angle = rng.nextFloat() * 6.283f
                        val r = rng.nextFloat() * safeZone.nextRadius * 0.72f
                        bot.aiTargetX = (safeZone.nextCenterX + cos(angle) * r).coerceIn(140f, worldMap.width - 140f)
                        bot.aiTargetY = (safeZone.nextCenterY + sin(angle) * r).coerceIn(140f, worldMap.height - 220f)
                    }
                }
                BotAiState.LOOT -> {
                    val item = findNearestLoot(bot, lootItems, 320f)
                    if (item != null) {
                        bot.aiTargetX = item.x
                        bot.aiTargetY = item.y
                    }
                }
                BotAiState.ENGAGE, BotAiState.TAKE_COVER -> Unit
            }
        }

        var moveX = 0f
        var moveY = 0f
        var aimAngle = bot.aimAngle
        var wantsFire = false

        when (bot.aiState) {
            BotAiState.ENGAGE -> {
                if (nearestEnemy != null) {
                    val idealAngle = atan2(nearestEnemy.y - bot.y, nearestEnemy.x - bot.x)
                    val inaccuracy = ((enemyDist / 520f) * 0.14f + 0.04f) * (rng.nextFloat() * 2f - 1f)
                    aimAngle = lerpAngle(bot.aimAngle, idealAngle + inaccuracy * 0.55f, (dt * 8.5f).coerceAtMost(1f))
                    if (bot.aiTargetEnemyId != nearestEnemy.id) {
                        bot.aiTargetEnemyId = nearestEnemy.id
                        bot.aiReactionTimer = 0.22f + rng.nextFloat() * 0.25f
                        bot.aiBurstTimer = 0.55f + rng.nextFloat() * 0.45f
                    }
                    // Human-like strafing + spacing
                    val strafeAngle = idealAngle + 1.57f * bot.aiStrafeDir
                    val pushFactor = when {
                        enemyDist > 260f -> 0.58f
                        enemyDist < 110f -> -0.55f
                        else -> 0.1f
                    }
                    moveX = cos(strafeAngle) * 0.72f + cos(idealAngle) * pushFactor
                    moveY = sin(strafeAngle) * 0.72f + sin(idealAngle) * pushFactor

                    // Burst shooting feels much more human than continuous spraying
                    val burstActive = bot.aiBurstTimer > -0.22f
                    if (bot.aiBurstTimer <= -0.35f) {
                        bot.aiBurstTimer = 0.45f + rng.nextFloat() * 0.55f
                    }
                    wantsFire = bot.aiReactionTimer <= 0f && burstActive && enemyDist < slot.weapon.range * 0.92f && !bot.isHealing
                }
            }
            BotAiState.TAKE_COVER -> {
                if (nearestEnemy != null) {
                    val away = atan2(bot.y - nearestEnemy.y, bot.x - nearestEnemy.x) + 0.45f * bot.aiStrafeDir
                    moveX = cos(away)
                    moveY = sin(away)
                    aimAngle = lerpAngle(bot.aimAngle, atan2(nearestEnemy.y - bot.y, nearestEnemy.x - bot.x), (dt * 6.5f).coerceAtMost(1f))
                    wantsFire = enemyDist < 200f && bot.aiReactionTimer <= 0f
                }
            }
            BotAiState.MOVE_TO_ZONE, BotAiState.LOOT -> {
                val dx = bot.aiTargetX - bot.x
                val dy = bot.aiTargetY - bot.y
                val d = sqrt(dx * dx + dy * dy)
                if (d > 24f) {
                    var targetX = bot.aiTargetX
                    var targetY = bot.aiTargetY
                    val ry = worldMap.riverYAt(bot.x)
                    val targetRy = worldMap.riverYAt(targetX)
                    val crossesRiver = (bot.y < ry - 60f && targetY > targetRy + 60f) ||
                        (bot.y > ry + 60f && targetY < targetRy - 60f)
                    if (crossesRiver && !worldMap.isOnBridge(bot.x, bot.y)) {
                        val bridge = worldMap.bridges.minByOrNull { absFloat(it.rect.centerX - bot.x) }
                        if (bridge != null && absFloat(bridge.rect.centerX - bot.x) > 36f) {
                            targetX = bridge.rect.centerX
                            targetY = ry
                        }
                    }
                    val tdx = targetX - bot.x
                    val tdy = targetY - bot.y
                    val td = sqrt(tdx * tdx + tdy * tdy).coerceAtLeast(1f)
                    moveX = tdx / td
                    moveY = tdy / td
                    aimAngle = lerpAngle(bot.aimAngle, atan2(moveY, moveX), (dt * 6.5f).coerceAtMost(1f))
                }
            }
        }

        val mLen = sqrt(moveX * moveX + moveY * moveY)
        if (mLen > 1f) {
            moveX /= mLen
            moveY /= mLen
        }

        return AiDecision(
            moveX = moveX,
            moveY = moveY,
            aimAngle = aimAngle,
            wantsFire = wantsFire,
            wantsHeal = wantsHeal,
            wantsReload = wantsReload
        )
    }

    private fun findNearestEnemy(bot: Combatant, list: List<Combatant>, maxRange: Float): Combatant? {
        var best: Combatant? = null
        var bestD = maxRange
        for (other in list) {
            if (!other.alive || !other.isGrounded || other.id == bot.id || other.teamId == bot.teamId) continue
            val d = dist(bot.x, bot.y, other.x, other.y)
            if (d < bestD) {
                bestD = d
                best = other
            }
        }
        return best
    }

    private fun findNearestLoot(bot: Combatant, loot: List<LootItem>, maxRange: Float): LootItem? {
        var best: LootItem? = null
        var bestD = maxRange
        for (item in loot) {
            if (item.collected) continue
            val d = dist(bot.x, bot.y, item.x, item.y)
            if (d < bestD) {
                bestD = d
                best = item
            }
        }
        return best
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = b - a
        while (diff > Math.PI) diff -= (Math.PI * 2).toFloat()
        while (diff < -Math.PI) diff += (Math.PI * 2).toFloat()
        return a + diff * t
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    private fun absFloat(v: Float): Float = if (v < 0f) -v else v
}
