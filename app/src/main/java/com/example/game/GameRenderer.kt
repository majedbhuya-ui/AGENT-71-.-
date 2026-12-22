package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.GameCatalog
import com.example.data.GraphicsQuality
import com.example.data.WeaponId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object GameRenderer {
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 18f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val zoneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(120, 241, 245, 249)
        textSize = 34f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.14f
    }

    private val dmgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 24f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val dashEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)

    fun drawWorld(
        scope: DrawScope,
        engine: GameEngine,
        quality: GraphicsQuality,
        isBn: Boolean
    ) = with(scope) {
        val map = engine.worldMap
        val vw = size.width
        val vh = size.height
        val scale = (minOf(vw, vh) / 560f).coerceIn(0.68f, 1.35f)
        val rngShake = if (engine.screenShake > 0.1f) {
            val sh = engine.screenShake
            Offset((Random.nextFloat() * 2f - 1f) * sh, (Random.nextFloat() * 2f - 1f) * sh)
        } else Offset.Zero

        val halfViewW = (vw * 0.5f) / scale
        val halfViewH = (vh * 0.5f) / scale
        val camLeft = engine.cameraX - halfViewW
        val camTop = engine.cameraY - halfViewH
        val camRight = engine.cameraX + halfViewW
        val camBottom = engine.cameraY + halfViewH

        // Deep ocean backdrop
        drawRect(color = Color(0xFF0A2E3F))

        translate(left = vw * 0.5f + rngShake.x, top = vh * 0.5f + rngShake.y) {
            drawContext.canvas.scale(scale, scale)
            translate(left = -engine.cameraX, top = -engine.cameraY) {
                // Base delta island terrain
                drawRect(color = Color(0xFF3E5936), topLeft = Offset.Zero, size = Size(map.width, map.beachTopY))

                // Zone terrain patches
                for ((rect, zone) in map.zoneRects) {
                    if (rect.right < camLeft || rect.left > camRight || rect.bottom < camTop || rect.top > camBottom) continue
                    drawRect(
                        color = Color(zone.groundColor),
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height)
                    )
                    if (zone == ZoneType.MILITARY_BASE && quality != GraphicsQuality.LOW) {
                        // Subtle helipad marking in Military Base
                        val hx = rect.left + 320f
                        val hy = rect.top + 380f
                        drawCircle(Color(0x55FFB800), radius = 58f, center = Offset(hx, hy), style = Stroke(4f))
                        drawLine(Color(0x55FFB800), Offset(hx - 20f, hy - 26f), Offset(hx - 20f, hy + 26f), 6f)
                        drawLine(Color(0x55FFB800), Offset(hx + 20f, hy - 26f), Offset(hx + 20f, hy + 26f), 6f)
                        drawLine(Color(0x55FFB800), Offset(hx - 20f, hy), Offset(hx + 20f, hy), 6f)
                    }
                }

                // Southern golden sandy beach + surf ocean
                drawRect(color = Color(0xFFC2A36B), topLeft = Offset(0f, map.beachTopY), size = Size(map.width, map.height - map.beachTopY))
                val waveShift = sin(engine.worldTime * 2.1f) * 9f
                drawRect(color = Color(0xFF0E6470), topLeft = Offset(0f, map.height - 135f + waveShift), size = Size(map.width, 190f))
                drawLine(Color(0x88E0F2FE), Offset(0f, map.height - 132f + waveShift), Offset(map.width, map.height - 132f + waveShift), strokeWidth = 6f)

                // Winding Padma River
                val riverPath = Path()
                val hw = map.riverHalfWidth
                map.riverCenter.forEachIndexed { idx, pt ->
                    if (idx == 0) riverPath.moveTo(pt.x, pt.y - hw) else riverPath.lineTo(pt.x, pt.y - hw)
                }
                for (i in map.riverCenter.lastIndex downTo 0) {
                    val pt = map.riverCenter[i]
                    riverPath.lineTo(pt.x, pt.y + hw)
                }
                riverPath.close()
                // Sandy banks
                drawPath(riverPath, color = Color(0xFFA88F5E), style = Stroke(width = 28f))
                drawPath(riverPath, color = Color(0xFF0F5E6E))
                if (quality != GraphicsQuality.LOW) {
                    val rippleColor = Color(0x2867E8F9)
                    for (i in 0 until map.riverCenter.lastIndex step 2) {
                        val pt = map.riverCenter[i]
                        if (pt.x < camLeft - 120f || pt.x > camRight + 120f) continue
                        val flow = ((engine.worldTime * 42f + i * 35f) % 120f) - 60f
                        drawLine(rippleColor, Offset(pt.x + flow, pt.y - 26f), Offset(pt.x + flow + 56f, pt.y - 20f), 3f, StrokeCap.Round)
                        drawLine(rippleColor, Offset(pt.x - flow, pt.y + 30f), Offset(pt.x - flow + 46f, pt.y + 24f), 3f, StrokeCap.Round)
                    }
                }

                // Roads & dashed lane markings
                for (road in map.roads) {
                    val color = if (road.isPaved) Color(0xFF232830) else Color(0xFF6B5B45)
                    drawLine(color, Offset(road.x1, road.y1), Offset(road.x2, road.y2), strokeWidth = road.width, cap = StrokeCap.Square)
                    if (road.isPaved && quality != GraphicsQuality.LOW) {
                        drawLine(Color(0x55E2E8F0), Offset(road.x1, road.y1), Offset(road.x2, road.y2), strokeWidth = 2.5f, pathEffect = dashEffect)
                    }
                }

                // Steel truss bridges
                for (bridge in map.bridges) {
                    val br = bridge.rect
                    drawRect(Color(0xFF3A4452), topLeft = Offset(br.left, br.top), size = Size(br.width, br.height))
                    // Side girders
                    drawRect(Color(0xFFFF6B00), topLeft = Offset(br.left, br.top), size = Size(6f, br.height))
                    drawRect(Color(0xFFFF6B00), topLeft = Offset(br.right - 6f, br.top), size = Size(6f, br.height))
                    drawLine(Color(0x77FFFFFF), Offset(br.centerX, br.top), Offset(br.centerX, br.bottom), strokeWidth = 2f, pathEffect = dashEffect)
                }

                // Swaying grass tufts
                if (quality != GraphicsQuality.LOW) {
                    val grassColor = Color(0x6684CC16)
                    for (g in map.grassTufts) {
                        if (g.x < camLeft - 20f || g.x > camRight + 20f || g.y < camTop - 20f || g.y > camBottom + 20f) continue
                        val sway = if (quality == GraphicsQuality.HIGH) sin(engine.worldTime * 2.2f + g.phase) * 3f else 0f
                        drawLine(grassColor, Offset(g.x, g.y), Offset(g.x - g.size * 0.5f + sway, g.y - g.size), 2f, StrokeCap.Round)
                        drawLine(grassColor, Offset(g.x, g.y), Offset(g.x + g.size * 0.5f + sway, g.y - g.size * 0.85f), 2f, StrokeCap.Round)
                    }
                }

                // Zone watermarks on ground
                for (zl in map.zoneLabels) {
                    if (zl.x < camLeft - 200f || zl.x > camRight + 200f || zl.y < camTop - 80f || zl.y > camBottom + 80f) continue
                    drawContext.canvas.nativeCanvas.drawText(
                        if (isBn) zl.zone.labelBn else zl.zone.labelEn.uppercase(),
                        zl.x,
                        zl.y,
                        zoneLabelPaint
                    )
                }

                // Building interiors & walls
                for (b in map.buildings) {
                    if (b.rect.right < camLeft - 20f || b.rect.left > camRight + 20f || b.rect.bottom < camTop - 20f || b.rect.top > camBottom + 20f) continue
                    if (quality != GraphicsQuality.LOW) {
                        drawRect(Color(0x44000000), topLeft = Offset(b.rect.left + 8f, b.rect.top + 8f), size = Size(b.rect.width, b.rect.height))
                    }
                    drawRect(Color(b.floorColor), topLeft = Offset(b.rect.left, b.rect.top), size = Size(b.rect.width, b.rect.height))
                    for (wall in b.walls) {
                        drawRect(Color(0xFF94A3B8), topLeft = Offset(wall.left, wall.top), size = Size(wall.width, wall.height))
                    }
                }

                // Floor loot
                for (item in engine.lootItems) {
                    if (item.collected) continue
                    if (item.x < camLeft - 20f || item.x > camRight + 20f || item.y < camTop - 20f || item.y > camBottom + 20f) continue
                    drawLootItem(item, engine.worldTime)
                }

                // Supply crates with sparkle
                for (crate in engine.supplyCrates) {
                    if (crate.x < camLeft - 40f || crate.x > camRight + 40f || crate.y < camTop - 40f || crate.y > camBottom + 40f) continue
                    drawSupplyCrate(crate, engine.worldTime, quality)
                }

                // Combatants
                for (c in engine.combatants) {
                    if (!c.alive) continue
                    if (c.x < camLeft - 60f || c.x > camRight + 60f || c.y < camTop - 60f || c.y > camBottom + 60f) continue
                    drawCombatant(c, engine.player.teamId, quality)
                }

                // Obstacles (trees, rocks, containers, tanks)
                for (obs in map.obstacles) {
                    if (obs.x < camLeft - 80f || obs.x > camRight + 80f || obs.y < camTop - 80f || obs.y > camBottom + 80f) continue
                    drawObstacle(obs, quality)
                }

                // Semi-transparent fading building roofs when player is outside vs inside
                for (b in map.buildings) {
                    if (b.rect.right < camLeft - 20f || b.rect.left > camRight + 20f || b.rect.bottom < camTop - 20f || b.rect.top > camBottom + 20f) continue
                    val playerInside = b.rect.contains(engine.player.x, engine.player.y)
                    val roofAlpha = if (playerInside) 0.14f else 0.90f
                    drawRect(
                        Color(b.roofColor).copy(alpha = roofAlpha),
                        topLeft = Offset(b.rect.left + 6f, b.rect.top + 6f),
                        size = Size(b.rect.width - 12f, b.rect.height - 12f)
                    )
                    if (!playerInside) {
                        drawLine(
                            Color.White.copy(alpha = 0.08f),
                            Offset(b.rect.left + 12f, b.rect.centerY),
                            Offset(b.rect.right - 12f, b.rect.centerY),
                            strokeWidth = 3f
                        )
                    }
                }

                // Bullet tracers
                for (p in engine.projectiles) {
                    val strokeW = if (p.isSniper) 4.5f else 3f
                    val tailX = p.x - p.vx * 0.028f
                    val tailY = p.y - p.vy * 0.028f
                    drawLine(p.color.copy(alpha = 0.45f), Offset(tailX, tailY), Offset(p.x, p.y), strokeWidth = strokeW * 1.9f, cap = StrokeCap.Round)
                    drawLine(p.color, Offset((tailX + p.x) * 0.5f, (tailY + p.y) * 0.5f), Offset(p.x, p.y), strokeWidth = strokeW, cap = StrokeCap.Round)
                }

                // Particles
                for (pt in engine.particles) {
                    val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                    drawCircle(pt.color.copy(alpha = alpha), radius = pt.size * alpha + 1f, center = Offset(pt.x, pt.y))
                }

                // Next safe zone dashed guide circle
                val sz = engine.safeZone
                drawCircle(
                    color = Color(0x88F8FAFC),
                    radius = sz.nextRadius,
                    center = Offset(sz.nextCenterX, sz.nextCenterY),
                    style = Stroke(width = 4f, pathEffect = dashEffect)
                )

                // Current emerald safe zone glow ring
                drawCircle(
                    color = Color(0x3310B981),
                    radius = sz.radius + 14f,
                    center = Offset(sz.centerX, sz.centerY),
                    style = Stroke(width = 24f)
                )
                drawCircle(
                    color = Color(0xFF10B981),
                    radius = sz.radius,
                    center = Offset(sz.centerX, sz.centerY),
                    style = Stroke(width = 6f)
                )

                // Floating damage numbers
                for (dn in engine.damageNumbers) {
                    val alpha = ((dn.life / dn.maxLife) * 255).toInt().coerceIn(0, 255)
                    dmgPaint.color = android.graphics.Color.argb(
                        alpha,
                        (dn.color.red * 255).toInt(),
                        (dn.color.green * 255).toInt(),
                        (dn.color.blue * 255).toInt()
                    )
                    drawContext.canvas.nativeCanvas.drawText(dn.value.toString(), dn.x, dn.y, dmgPaint)
                }
            }
        }

        // Hit marker reticle pulse on center screen
        if (engine.hitMarkerTimer > 0f) {
            val cx = vw * 0.5f
            val cy = vh * 0.5f
            val m = 11f
            val g = 4f
            val c = Color(0xFFFF6B00)
            drawLine(c, Offset(cx - m, cy - m), Offset(cx - g, cy - g), 3f)
            drawLine(c, Offset(cx + m, cy - m), Offset(cx + g, cy - g), 3f)
            drawLine(c, Offset(cx - m, cy + m), Offset(cx - g, cy + g), 3f)
            drawLine(c, Offset(cx + m, cy + m), Offset(cx + g, cy + g), 3f)
        }

        // Outside zone danger vignette
        val dPlayer = kotlin.math.hypot((engine.player.x - engine.safeZone.centerX).toDouble(), (engine.player.y - engine.safeZone.centerY).toDouble()).toFloat()
        if (dPlayer > engine.safeZone.radius) {
            val pulse = (0.14f + sin(engine.worldTime * 5f) * 0.06f).coerceIn(0.08f, 0.24f)
            drawRect(Color(0xFFEF4444).copy(alpha = pulse))
        }
    }

    private fun DrawScope.drawLootItem(item: LootItem, time: Float) {
        val pulse = 1f + sin(time * 4f + item.id) * 0.1f
        val baseColor = when (item.kind) {
            LootKind.WEAPON -> Color(0xFFFF6B00)
            LootKind.AMMO -> Color(0xFFFFB800)
            LootKind.MEDKIT -> Color(0xFF10B981)
            LootKind.ARMOR_LV1 -> Color(0xFF94A3B8)
            LootKind.ARMOR_LV2 -> Color(0xFF38BDF8)
            LootKind.ARMOR_LV3 -> Color(0xFFA855F7)
            LootKind.BACKPACK -> Color(0xFFEAB308)
        }
        drawCircle(baseColor.copy(alpha = 0.25f), radius = 14f * pulse, center = Offset(item.x, item.y))
        when (item.kind) {
            LootKind.MEDKIT -> {
                drawRoundRect(Color.White, Offset(item.x - 8f, item.y - 8f), Size(16f, 16f), CornerRadius(3f, 3f))
                drawRect(Color(0xFFEF4444), Offset(item.x - 2f, item.y - 6f), Size(4f, 12f))
                drawRect(Color(0xFFEF4444), Offset(item.x - 6f, item.y - 2f), Size(12f, 4f))
            }
            LootKind.WEAPON -> {
                drawRoundRect(baseColor, Offset(item.x - 11f, item.y - 4f), Size(22f, 8f), CornerRadius(2f, 2f))
                drawRect(Color(0xFF0F172A), Offset(item.x - 6f, item.y - 2f), Size(12f, 4f))
            }
            else -> {
                drawCircle(baseColor, radius = 7.5f, center = Offset(item.x, item.y))
                drawCircle(Color(0xFF0B1320), radius = 3.2f, center = Offset(item.x, item.y))
            }
        }
    }

    private fun DrawScope.drawSupplyCrate(crate: SupplyCrate, time: Float, quality: GraphicsQuality) {
        val c = if (crate.opened) Color(0xFF475569) else if (crate.tier >= 3) Color(0xFFFFB800) else Color(0xFFFF6B00)
        drawRoundRect(Color(0x66000000), Offset(crate.x - 16f, crate.y - 12f), Size(36f, 32f), CornerRadius(4f, 4f))
        drawRoundRect(c, Offset(crate.x - 18f, crate.y - 16f), Size(36f, 32f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0xFF0F172A), Offset(crate.x - 14f, crate.y - 12f), Size(28f, 24f), CornerRadius(3f, 3f), style = Stroke(2.5f))
        drawLine(Color(0xFF0F172A), Offset(crate.x - 14f, crate.y), Offset(crate.x + 14f, crate.y), 2.5f)
        if (!crate.opened && quality != GraphicsQuality.LOW) {
            val sp = (sin(time * 5.2f + crate.sparklePhase) * 0.5f + 0.5f)
            drawCircle(Color(0xFFFFF0A6).copy(alpha = sp * 0.85f), radius = 4f + sp * 4f, center = Offset(crate.x + 12f, crate.y - 12f))
        }
    }

    private fun DrawScope.drawObstacle(obs: Obstacle, quality: GraphicsQuality) {
        when (obs.kind) {
            ObstacleKind.TREE -> {
                if (quality != GraphicsQuality.LOW) {
                    drawCircle(Color(0x44000000), radius = obs.radius + 3f, center = Offset(obs.x + 6f, obs.y + 7f))
                }
                drawCircle(Color(0xFF14532D), radius = obs.radius, center = Offset(obs.x, obs.y))
                drawCircle(Color(0xFF166534), radius = obs.radius * 0.72f, center = Offset(obs.x - 3f, obs.y - 3f))
                drawCircle(Color(0xFF22C55E).copy(alpha = 0.25f), radius = obs.radius * 0.42f, center = Offset(obs.x - 5f, obs.y - 5f))
            }
            ObstacleKind.ROCK -> {
                drawCircle(Color(0x44000000), radius = obs.radius, center = Offset(obs.x + 4f, obs.y + 4f))
                drawCircle(Color(0xFF64748B), radius = obs.radius * 0.85f, center = Offset(obs.x, obs.y))
                drawCircle(Color(0xFF94A3B8), radius = obs.radius * 0.48f, center = Offset(obs.x - 4f, obs.y - 4f))
            }
            ObstacleKind.HAY_BALE -> {
                drawRoundRect(Color(0xFFCA8A04), Offset(obs.x - obs.radius, obs.y - obs.radius * 0.75f), Size(obs.radius * 2f, obs.radius * 1.5f), CornerRadius(6f, 6f))
                drawLine(Color(0xFF854D0E), Offset(obs.x - obs.radius + 6f, obs.y - obs.radius * 0.75f), Offset(obs.x - obs.radius + 6f, obs.y + obs.radius * 0.75f), 2.5f)
                drawLine(Color(0xFF854D0E), Offset(obs.x + obs.radius - 6f, obs.y - obs.radius * 0.75f), Offset(obs.x + obs.radius - 6f, obs.y + obs.radius * 0.75f), 2.5f)
            }
            ObstacleKind.FUEL_TANK -> {
                drawCircle(Color(0x44000000), radius = obs.radius + 4f, center = Offset(obs.x + 6f, obs.y + 6f))
                drawCircle(Color(0xFF94A3B8), radius = obs.radius, center = Offset(obs.x, obs.y))
                drawCircle(Color(0xFFEF4444), radius = obs.radius, center = Offset(obs.x, obs.y), style = Stroke(5f))
                drawCircle(Color(0xFF475569), radius = obs.radius * 0.35f, center = Offset(obs.x, obs.y))
            }
            ObstacleKind.CONTAINER_ORANGE, ObstacleKind.CONTAINER_BLUE, ObstacleKind.CONTAINER_GREEN -> {
                val col = when (obs.kind) {
                    ObstacleKind.CONTAINER_ORANGE -> Color(0xFFC2410C)
                    ObstacleKind.CONTAINER_BLUE -> Color(0xFF1D4ED8)
                    else -> Color(0xFF15803D)
                }
                drawRect(Color(0x44000000), Offset(obs.x - obs.halfW + 6f, obs.y - obs.halfH + 6f), Size(obs.halfW * 2f, obs.halfH * 2f))
                drawRect(col, Offset(obs.x - obs.halfW, obs.y - obs.halfH), Size(obs.halfW * 2f, obs.halfH * 2f))
                for (rx in (-obs.halfW + 12f).toInt()..(obs.halfW - 10f).toInt() step 14) {
                    drawLine(Color.Black.copy(alpha = 0.2f), Offset(obs.x + rx, obs.y - obs.halfH), Offset(obs.x + rx, obs.y + obs.halfH), 2f)
                }
            }
            ObstacleKind.WATCHTOWER -> {
                drawRect(Color(0xFF475569), Offset(obs.x - obs.radius, obs.y - obs.radius), Size(obs.radius * 2f, obs.radius * 2f))
                drawRect(Color(0xFF1E293B), Offset(obs.x - obs.radius + 6f, obs.y - obs.radius + 6f), Size((obs.radius - 6f) * 2f, (obs.radius - 6f) * 2f))
                drawCircle(Color(0xFFFF6B00), radius = 5f, center = Offset(obs.x, obs.y))
            }
        }
    }

    private fun DrawScope.drawCombatant(c: Combatant, playerTeamId: Int, quality: GraphicsQuality) {
        val skin = GameCatalog.skinById(c.skinId)
        val wSkin = GameCatalog.weaponSkinById(c.weaponSkinId)
        val w = c.activeSlot.weapon
        val deg = (c.aimAngle * 180f / PI.toFloat())
        val isAlly = !c.isPlayer && c.teamId == playerTeamId

        // Dash halo
        if (c.dashTimer > 0f) {
            drawCircle(Color(0x5538BDF8), radius = PLAYER_RADIUS + 12f, center = Offset(c.x, c.y))
        }
        // Heal aura
        if (c.isHealing) {
            drawCircle(Color(0x6610B981), radius = PLAYER_RADIUS + 9f, center = Offset(c.x, c.y), style = Stroke(4f))
        }

        // Shadow
        if (quality != GraphicsQuality.LOW) {
            drawCircle(Color(0x55000000), radius = PLAYER_RADIUS + 2f, center = Offset(c.x + 3f, c.y + 4f))
        }

        // Team / Player / Live Remote Human highlight ring
        if (c.isPlayer) {
            drawCircle(Color(0x99FF6B00), radius = PLAYER_RADIUS + 6f, center = Offset(c.x, c.y), style = Stroke(2.5f))
        } else if (c.isRemoteHuman) {
            drawCircle(Color(0xCC38BDF8), radius = PLAYER_RADIUS + 7f, center = Offset(c.x, c.y), style = Stroke(2.8f))
        } else if (isAlly) {
            drawCircle(Color(0xAA10B981), radius = PLAYER_RADIUS + 6f, center = Offset(c.x, c.y), style = Stroke(2.5f))
        }

        val bob = sin(c.walkCycle) * 2.5f
        rotate(degrees = deg, pivot = Offset(c.x, c.y)) {
            // Feet walk bob
            drawCircle(Color(0xFF0F172A), radius = 5f, center = Offset(c.x + bob, c.y - 9f))
            drawCircle(Color(0xFF0F172A), radius = 5f, center = Offset(c.x - bob, c.y + 9f))

            // Shoulders / body
            val bodyCol = if (c.hitFlashTimer > 0f) Color.White else skin.bodyColor
            drawRoundRect(
                color = bodyCol,
                topLeft = Offset(c.x - 10f, c.y - 16f),
                size = Size(20f, 32f),
                cornerRadius = CornerRadius(9f, 9f)
            )
            // Armor vest
            drawRoundRect(
                color = if (c.hitFlashTimer > 0f) Color.White else skin.vestColor,
                topLeft = Offset(c.x - 7f, c.y - 12f),
                size = Size(14f, 24f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Accent shoulder stripe
            drawRect(skin.accentColor, Offset(c.x - 2f, c.y - 15f), Size(4f, 6f))
            drawRect(skin.accentColor, Offset(c.x - 2f, c.y + 9f), Size(4f, 6f))

            // Weapon barrel with equipped weapon skin + recoil
            val kick = c.recoilOffset
            val barrelLen = w.barrelLength
            drawRoundRect(
                color = wSkin.primaryColor,
                topLeft = Offset(c.x + 6f - kick, c.y + 3f),
                size = Size(barrelLen, if (w == WeaponId.SUNDARBAN_SHOTGUN) 6.5f else 5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRect(
                color = wSkin.accentColor,
                topLeft = Offset(c.x + 11f - kick, c.y + 4f),
                size = Size(barrelLen * 0.35f, 2.5f)
            )

            // Muzzle flash
            if (c.muzzleFlashTimer > 0f) {
                val mx = c.x + 8f + barrelLen - kick
                drawCircle(Color(0xFFFFF0A6), radius = 10f, center = Offset(mx, c.y + 5.5f))
                drawCircle(Color(0xFFFF6B00), radius = 6f, center = Offset(mx + 4f, c.y + 5.5f))
            }

            // Helmet & visor
            drawCircle(if (c.hitFlashTimer > 0f) Color.White else skin.helmetColor, radius = 9.5f, center = Offset(c.x, c.y))
            drawRoundRect(skin.visorColor, Offset(c.x + 4f, c.y - 5.5f), Size(5f, 11f), CornerRadius(2f, 2f))
        }

        // Overhead micro HP bar for wounded enemies & allies
        if (!c.isPlayer && (c.health < c.maxHealth || isAlly)) {
            val barW = 30f
            val bx = c.x - barW * 0.5f
            val by = c.y - 26f
            drawRect(Color(0xAA000000), Offset(bx, by), Size(barW, 4f))
            val hpFrac = (c.health / c.maxHealth).coerceIn(0f, 1f)
            drawRect(if (isAlly) Color(0xFF10B981) else Color(0xFFEF4444), Offset(bx, by), Size(barW * hpFrac, 4f))
        }

        // [LIVE] real human callsign tag vs [BOT] tag
        if (c.isRemoteHuman) {
            textPaint.color = android.graphics.Color.rgb(56, 189, 248)
            drawContext.canvas.nativeCanvas.drawText("[LIVE] ${c.name}", c.x, c.y - 31f, textPaint)
        } else if (isAlly || (c.isBot && c.hitFlashTimer > 0f)) {
            textPaint.color = if (isAlly) android.graphics.Color.rgb(52, 211, 153) else android.graphics.Color.rgb(255, 184, 0)
            drawContext.canvas.nativeCanvas.drawText(if (isAlly) "[BOT]" else c.name, c.x, c.y - 31f, textPaint)
        }
    }
}
