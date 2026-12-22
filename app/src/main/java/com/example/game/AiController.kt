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

        // Reload immediately if mag empty
        val slot = bot.activeSlot
        val wantsReload = slot.magAmmo == 0 && slot.reserveAmmo > 0 && !bot.isReloading

        // Check healing when low HP and safe
        val nearestEnemy = findNearestEnemy(bot, combatants, maxRange = 460f)
        val enemyDist = if (nearestEnemy != null) dist(bot.x, bot.y, nearestEnemy.x, nearestEnemy.y) else Float.MAX_VALUE
        val distToZoneCenter = dist(bot.x, bot.y, safeZone.centerX, safeZone.centerY)
        val outsideZone = distToZoneCenter > safeZone.radius * 0.92f
        val wantsHeal = bot.health < 56f && bot.medkits > 0 && !bot.isHealing && enemyDist > 210f && !outsideZone

        if (bot.aiThinkTimer <= 0f) {
            bot.aiThinkTimer = 0.45f + rng.nextFloat() * 0.55f
            if (rng.nextFloat() < 0.35f) bot.aiStrafeDir = -bot.aiStrafeDir

            // Determine state
            bot.aiState = when {
                outsideZone -> BotAiState.MOVE_TO_ZONE
                nearestEnemy != null && enemyDist < 420f -> {
                    if (bot.health < 35f && enemyDist < 280f) BotAiState.TAKE_COVER else BotAiState.ENGAGE
                }
                else -> {
                    val nearbyLoot = findNearestLoot(bot, lootItems, 240f)
                    if (nearbyLoot != null && bot.armor < 50f) BotAiState.LOOT else BotAiState.MOVE_TO_ZONE
                }
            }

            // Pick target waypoint
            val playerAlly = combatants.firstOrNull { it.isPlayer && it.alive && it.teamId == bot.teamId }
            when (bot.aiState) {
                BotAiState.MOVE_TO_ZONE -> {
                    if (playerAlly != null && !outsideZone && dist(bot.x, bot.y, playerAlly.x, playerAlly.y) > 220f) {
                        bot.aiTargetX = playerAlly.x + rng.nextFloat() * 90f - 45f
                        bot.aiTargetY = playerAlly.y + rng.nextFloat() * 90f - 45f
                    } else {
                        val angle = rng.nextFloat() * 6.283f
                        val r = rng.nextFloat() * safeZone.nextRadius * 0.72f
                        bot.aiTargetX = (safeZone.nextCenterX + cos(angle) * r).coerceIn(140f, worldMap.width - 140f)
                        bot.aiTargetY = (safeZone.nextCenterY + sin(angle) * r).coerceIn(140f, worldMap.height - 220f)
                    }
                }
                BotAiState.LOOT -> {
                    val item = findNearestLoot(bot, lootItems, 260f)
                    if (item != null) {
                        bot.aiTargetX = item.x
                        bot.aiTargetY = item.y
                    }
                }
                BotAiState.ENGAGE, BotAiState.TAKE_COVER -> Unit
            }
        }

        // Compute movement & aiming
        var moveX = 0f
        var moveY = 0f
        var aimAngle = bot.aimAngle
        var wantsFire = false

        when (bot.aiState) {
            BotAiState.ENGAGE -> {
                if (nearestEnemy != null) {
                    val idealAngle = atan2(nearestEnemy.y - bot.y, nearestEnemy.x - bot.x)
                    // Fair bot inaccuracy
                    val inaccuracy = ((enemyDist / 500f) * 0.16f + 0.05f) * (rng.nextFloat() * 2f - 1f)
                    aimAngle = lerpAngle(bot.aimAngle, idealAngle + inaccuracy * 0.55f, (dt * 7.5f).coerceAtMost(1f))
                    if (bot.aiTargetEnemyId != nearestEnemy.id) {
                        bot.aiTargetEnemyId = nearestEnemy.id
                        bot.aiReactionTimer = 0.25f + rng.nextFloat() * 0.3f
                    }
                    val strafeAngle = idealAngle + 1.57f * bot.aiStrafeDir
                    val pushFactor = when {
                        enemyDist > 260f -> 0.55f
                        enemyDist < 120f -> -0.5f
                        else -> 0f
                    }
                    moveX = cos(strafeAngle) * 0.65f + cos(idealAngle) * pushFactor
                    moveY = sin(strafeAngle) * 0.65f + sin(idealAngle) * pushFactor
                    wantsFire = bot.aiReactionTimer <= 0f && enemyDist < slot.weapon.range * 0.92f && !bot.isHealing
                }
            }
            BotAiState.TAKE_COVER -> {
                if (nearestEnemy != null) {
                    val away = atan2(bot.y - nearestEnemy.y, bot.x - nearestEnemy.x)
                    moveX = cos(away)
                    moveY = sin(away)
                    aimAngle = lerpAngle(bot.aimAngle, atan2(nearestEnemy.y - bot.y, nearestEnemy.x - bot.x), (dt * 6f).coerceAtMost(1f))
                    wantsFire = enemyDist < 220f && bot.aiReactionTimer <= 0f
                }
            }
            BotAiState.MOVE_TO_ZONE, BotAiState.LOOT -> {
                val dx = bot.aiTargetX - bot.x
                val dy = bot.aiTargetY - bot.y
                val d = sqrt(dx * dx + dy * dy)
                if (d > 24f) {
                    // Gently steer toward bridge when crossing river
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
                    aimAngle = lerpAngle(bot.aimAngle, atan2(moveY, moveX), (dt * 6f).coerceAtMost(1f))
                }
            }
        }

        // Normalize movement vector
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
            if (!other.alive || other.id == bot.id || other.teamId == bot.teamId) continue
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
