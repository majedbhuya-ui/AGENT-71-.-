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
        textSize = 16f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
    }

    private val emotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }

    private val zoneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(145, 255, 255, 255)
        textSize = 32f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.14f
        setShadowLayer(5f, 0f, 2f, android.graphics.Color.argb(120, 0, 0, 0))
    }

    private val dmgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 24f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
    }

    private val dashEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
    private val flightDashEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 18f), 0f)

    fun drawWorld(
        scope: DrawScope,
        engine: GameEngine,
        quality: GraphicsQuality,
        isBn: Boolean
    ) = with(scope) {
        val map = engine.worldMap
        val vw = size.width
        val vh = size.height

        // Dynamic altitude zoom-out while on the airplane / skydiving so player sees houses & bridges!
        val altZoomFactor = when (engine.player.dropState) {
            DropState.ON_PLANE -> 0.56f
            DropState.SKYDIVING -> 0.58f + (1f - engine.player.altitude) * 0.42f
            DropState.PARACHUTE -> 0.78f + (1f - engine.player.altitude) * 0.22f
            DropState.LANDED -> 1.0f
        }
        val scale = ((minOf(vw, vh) / 560f) * altZoomFactor).coerceIn(0.42f, 1.35f)
        val rngShake = if (engine.screenShake > 0.1f) {
            val sh = engine.screenShake
            Offset((Random.nextFloat() * 2f - 1f) * sh, (Random.nextFloat() * 2f - 1f) * sh)
        } else Offset.Zero

        val halfViewW = (vw * 0.5f) / scale
        val halfViewH = (vh * 0.5f) / scale
        val camLeft = engine.cameraX - halfViewW - 140f
        val camTop = engine.cameraY - halfViewH - 140f
        val camRight = engine.cameraX + halfViewW + 140f
        val camBottom = engine.cameraY + halfViewH + 140f

        // Bright tropical ocean backdrop (Free Fire Bermuda daytime vibe!)
        drawRect(color = Color(0xFF0EA5C7))

        translate(left = vw * 0.5f + rngShake.x, top = vh * 0.5f + rngShake.y) {
            drawContext.canvas.scale(scale, scale)
            translate(left = -engine.cameraX, top = -engine.cameraY) {
                // Lush sunlit emerald island grass base
                drawRect(color = Color(0xFF69A842), topLeft = Offset.Zero, size = Size(map.width, map.beachTopY))

                // Zone terrain patches
                for ((rect, zone) in map.zoneRects) {
                    if (rect.right < camLeft || rect.left > camRight || rect.bottom < camTop || rect.top > camBottom) continue
                    drawRect(
                        color = Color(zone.groundColor),
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height)
                    )
                    if (zone == ZoneType.MILITARY_BASE && quality != GraphicsQuality.LOW) {
                        val hx = rect.left + 320f
                        val hy = rect.top + 380f
                        drawCircle(Color(0x99FDE047), radius = 58f, center = Offset(hx, hy), style = Stroke(5f))
                        drawLine(Color(0x99FDE047), Offset(hx - 20f, hy - 26f), Offset(hx - 20f, hy + 26f), 6f)
                        drawLine(Color(0x99FDE047), Offset(hx + 20f, hy - 26f), Offset(hx + 20f, hy + 26f), 6f)
                        drawLine(Color(0x99FDE047), Offset(hx - 20f, hy), Offset(hx + 20f, hy), 6f)
                    }
                }

                // Golden sunlit beach & sparkling turquoise ocean surf
                drawRect(color = Color(0xFFE6C884), topLeft = Offset(0f, map.beachTopY), size = Size(map.width, map.height - map.beachTopY))
                val waveShift = sin(engine.worldTime * 2.1f) * 9f
                drawRect(color = Color(0xFF0EA5C7), topLeft = Offset(0f, map.height - 135f + waveShift), size = Size(map.width, 190f))
                drawLine(Color(0xCCE0F2FE), Offset(0f, map.height - 132f + waveShift), Offset(map.width, map.height - 132f + waveShift), strokeWidth = 8f)

                // Winding bright turquoise river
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
                // Warm golden sandy riverbanks
                drawPath(riverPath, color = Color(0xFFDCC07A), style = Stroke(width = 32f))
                drawPath(riverPath, color = Color(0xFF19A5C7))
                if (quality != GraphicsQuality.LOW) {
                    val rippleColor = Color(0x55E0F2FE)
                    for (i in 0 until map.riverCenter.lastIndex step 2) {
                        val pt = map.riverCenter[i]
                        if (pt.x < camLeft || pt.x > camRight) continue
                        val flow = ((engine.worldTime * 46f + i * 35f) % 120f) - 60f
                        drawLine(rippleColor, Offset(pt.x + flow, pt.y - 26f), Offset(pt.x + flow + 56f, pt.y - 20f), 3.5f, StrokeCap.Round)
                        drawLine(rippleColor, Offset(pt.x - flow, pt.y + 30f), Offset(pt.x - flow + 46f, pt.y + 24f), 3.5f, StrokeCap.Round)
                    }
                }

                // Bright sunlit highways & dirt village paths
                for (road in map.roads) {
                    val color = if (road.isPaved) Color(0xFF525E6B) else Color(0xFFB59467)
                    drawLine(color, Offset(road.x1, road.y1), Offset(road.x2, road.y2), strokeWidth = road.width, cap = StrokeCap.Square)
                    if (road.isPaved && quality != GraphicsQuality.LOW) {
                        drawLine(Color(0x99FDE047), Offset(road.x1, road.y1), Offset(road.x2, road.y2), strokeWidth = 3f, pathEffect = dashEffect)
                    }
                }

                // Iconic Steel Truss Bridges with crisp yellow railings
                for (bridge in map.bridges) {
                    val br = bridge.rect
                    drawRect(Color(0x44000000), topLeft = Offset(br.left + 10f, br.top + 8f), size = Size(br.width, br.height))
                    drawRect(Color(0xFF6B7280), topLeft = Offset(br.left, br.top), size = Size(br.width, br.height))
                    drawRect(Color(0xFFF59E0B), topLeft = Offset(br.left, br.top), size = Size(8f, br.height))
                    drawRect(Color(0xFFF59E0B), topLeft = Offset(br.right - 8f, br.top), size = Size(8f, br.height))
                    // Crossbeams
                    var by = br.top + 28f
                    while (by < br.bottom) {
                        drawLine(Color(0x55FFFFFF), Offset(br.left + 8f, by), Offset(br.right - 8f, by), 2f)
                        by += 36f
                    }
                    drawLine(Color(0xAAFEF08A), Offset(br.centerX, br.top), Offset(br.centerX, br.bottom), strokeWidth = 2.5f, pathEffect = dashEffect)
                }

                // Swaying lush green grass tufts
                if (quality != GraphicsQuality.LOW) {
                    val grassColor = Color(0x77365314)
                    for (g in map.grassTufts) {
                        if (g.x < camLeft || g.x > camRight || g.y < camTop || g.y > camBottom) continue
                        val sway = if (quality == GraphicsQuality.HIGH) sin(engine.worldTime * 2.2f + g.phase) * 3f else 0f
                        drawLine(grassColor, Offset(g.x, g.y), Offset(g.x - g.size * 0.5f + sway, g.y - g.size), 2.2f, StrokeCap.Round)
                        drawLine(grassColor, Offset(g.x, g.y), Offset(g.x + g.size * 0.5f + sway, g.y - g.size * 0.85f), 2.2f, StrokeCap.Round)
                    }
                }

                // Zone names painted across terrain
                for (zl in map.zoneLabels) {
                    if (zl.x < camLeft || zl.x > camRight || zl.y < camTop || zl.y > camBottom) continue
                    drawContext.canvas.nativeCanvas.drawText(
                        if (isBn) zl.zone.labelBn else zl.zone.labelEn.uppercase(),
                        zl.x,
                        zl.y,
                        zoneLabelPaint
                    )
                }

                // Building interiors & bright sunlit walls
                for (b in map.buildings) {
                    if (b.rect.right < camLeft || b.rect.left > camRight || b.rect.bottom < camTop || b.rect.top > camBottom) continue
                    if (quality != GraphicsQuality.LOW) {
                        drawRect(Color(0x44000000), topLeft = Offset(b.rect.left + 10f, b.rect.top + 12f), size = Size(b.rect.width, b.rect.height))
                    }
                    // Warm sunlit tile floor inside houses
                    drawRect(Color(0xFFD6CFC2), topLeft = Offset(b.rect.left, b.rect.top), size = Size(b.rect.width, b.rect.height))
                    for (wall in b.walls) {
                        drawRect(Color(0xFFF1ECE1), topLeft = Offset(wall.left, wall.top), size = Size(wall.width, wall.height))
                        drawRect(Color(0x44000000), topLeft = Offset(wall.left, wall.top), size = Size(wall.width, wall.height), style = Stroke(1.5f))
                    }
                }

                // Floor loot
                for (item in engine.lootItems) {
                    if (item.collected) continue
                    if (item.x < camLeft || item.x > camRight || item.y < camTop || item.y > camBottom) continue
                    drawLootItem(item, engine.worldTime)
                }

                // Golden airdrop supply crates
                for (crate in engine.supplyCrates) {
                    if (crate.x < camLeft || crate.x > camRight || crate.y < camTop || crate.y > camBottom) continue
                    drawSupplyCrate(crate, engine.worldTime, quality)
                }

                // Grounded combatants first
                for (c in engine.combatants) {
                    if (!c.alive || !c.isGrounded) continue
                    if (c.x < camLeft || c.x > camRight || c.y < camTop || c.y > camBottom) continue
                    drawCombatant(c, engine.player.teamId, quality, engine.worldTime)
                }

                // Trees, rocks, crates, fuel tanks
                for (obs in map.obstacles) {
                    if (obs.x < camLeft || obs.x > camRight || obs.y < camTop || obs.y > camBottom) continue
                    drawObstacle(obs, quality)
                }

                // Vibrant terracotta / blue / orange gabled roofs (fade when player walks inside!)
                for (b in map.buildings) {
                    if (b.rect.right < camLeft || b.rect.left > camRight || b.rect.bottom < camTop || b.rect.top > camBottom) continue
                    val playerInside = engine.player.isGrounded && b.rect.contains(engine.player.x, engine.player.y)
                    val roofAlpha = if (playerInside) 0.12f else 0.94f
                    val roofBase = brightRoofColor(b.zone)
                    drawRect(
                        roofBase.copy(alpha = roofAlpha),
                        topLeft = Offset(b.rect.left + 4f, b.rect.top + 4f),
                        size = Size(b.rect.width - 8f, b.rect.height - 8f)
                    )
                    if (!playerInside) {
                        // Sunlit ridge highlight across roof
                        drawRect(
                            Color.White.copy(alpha = 0.16f),
                            topLeft = Offset(b.rect.left + 4f, b.rect.top + 4f),
                            size = Size(b.rect.width - 8f, (b.rect.height - 8f) * 0.45f)
                        )
                        drawLine(
                            Color(0x66000000),
                            Offset(b.rect.left + 6f, b.rect.centerY),
                            Offset(b.rect.right - 6f, b.rect.centerY),
                            strokeWidth = 3f
                        )
                    }
                }

                // Bullet tracers
                for (p in engine.projectiles) {
                    val strokeW = if (p.isSniper) 4.8f else 3.2f
                    val tailX = p.x - p.vx * 0.028f
                    val tailY = p.y - p.vy * 0.028f
                    drawLine(p.color.copy(alpha = 0.55f), Offset(tailX, tailY), Offset(p.x, p.y), strokeWidth = strokeW * 1.9f, cap = StrokeCap.Round)
                    drawLine(Color.White, Offset((tailX + p.x) * 0.5f, (tailY + p.y) * 0.5f), Offset(p.x, p.y), strokeWidth = strokeW * 0.8f, cap = StrokeCap.Round)
                }

                // Particles
                for (pt in engine.particles) {
                    val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                    drawCircle(pt.color.copy(alpha = alpha), radius = pt.size * alpha + 1f, center = Offset(pt.x, pt.y))
                }

                // Safe Zone circles
                val sz = engine.safeZone
                drawCircle(
                    color = Color(0xBBFFFFFF),
                    radius = sz.nextRadius,
                    center = Offset(sz.nextCenterX, sz.nextCenterY),
                    style = Stroke(width = 4.5f, pathEffect = dashEffect)
                )
                drawCircle(
                    color = Color(0x332563EB),
                    radius = sz.radius + 16f,
                    center = Offset(sz.centerX, sz.centerY),
                    style = Stroke(width = 28f)
                )
                drawCircle(
                    color = Color(0xFF38BDF8),
                    radius = sz.radius,
                    center = Offset(sz.centerX, sz.centerY),
                    style = Stroke(width = 7f)
                )

                // Airborne skydivers & parachutes rendered ABOVE roofs & trees!
                for (c in engine.combatants) {
                    if (!c.alive || (c.dropState != DropState.SKYDIVING && c.dropState != DropState.PARACHUTE)) continue
                    drawAirborneCombatant(c, engine.worldTime)
                }

                // Flight path line & C-130 Airplane while crossing the island
                if (engine.flightPath.progress < 1.04f) {
                    drawLine(
                        Color.White.copy(alpha = 0.65f),
                        Offset(engine.flightPath.startX, engine.flightPath.startY),
                        Offset(engine.flightPath.endX, engine.flightPath.endY),
                        strokeWidth = 6f,
                        pathEffect = flightDashEffect
                    )
                    drawAirplane(engine.flightPath, engine.worldTime)
                }

                // Soft drifting white clouds (more prominent while flying/skydiving)
                val cloudBoost = if (engine.player.isGrounded) 0.45f else 1.0f
                for (cl in engine.clouds) {
                    if (cl.x + cl.radius < camLeft || cl.x - cl.radius > camRight || cl.y + cl.radius < camTop || cl.y - cl.radius > camBottom) continue
                    drawCircle(Color.White.copy(alpha = cl.alpha * cloudBoost), radius = cl.radius, center = Offset(cl.x, cl.y))
                    drawCircle(Color.White.copy(alpha = cl.alpha * 0.7f * cloudBoost), radius = cl.radius * 0.65f, center = Offset(cl.x + cl.radius * 0.45f, cl.y + 12f))
                }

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

        // Hit marker reticle pulse
        if (engine.hitMarkerTimer > 0f) {
            val cx = vw * 0.5f
            val cy = vh * 0.5f
            val m = 11f
            val g = 4f
            val c = Color(0xFFFFD54F)
            drawLine(c, Offset(cx - m, cy - m), Offset(cx - g, cy - g), 3.5f)
            drawLine(c, Offset(cx + m, cy - m), Offset(cx + g, cy - g), 3.5f)
            drawLine(c, Offset(cx - m, cy + m), Offset(cx - g, cy + g), 3.5f)
            drawLine(c, Offset(cx + m, cy + m), Offset(cx + g, cy + g), 3.5f)
        }

        // Outside zone danger vignette
        if (engine.player.isGrounded) {
            val dPlayer = kotlin.math.hypot((engine.player.x - engine.safeZone.centerX).toDouble(), (engine.player.y - engine.safeZone.centerY).toDouble()).toFloat()
            if (dPlayer > engine.safeZone.radius) {
                val pulse = (0.14f + sin(engine.worldTime * 5f) * 0.06f).coerceIn(0.08f, 0.24f)
                drawRect(Color(0xFFEF4444).copy(alpha = pulse))
            }
        }
    }

    private fun brightRoofColor(zone: ZoneType): Color = when (zone) {
        ZoneType.MODERN_CITY -> Color(0xFF3B82F6)
        ZoneType.SMALL_VILLAGE -> Color(0xFFC2410C)
        ZoneType.MILITARY_BASE -> Color(0xFF4D7C0F)
        ZoneType.WAREHOUSES -> Color(0xFF475569)
        ZoneType.INDUSTRIAL -> Color(0xFFB45309)
        ZoneType.FOREST -> Color(0xFF78350F)
        else -> Color(0xFFDC2626)
    }

    private fun DrawScope.drawAirplane(fp: FlightPath, time: Float) {
        val px = fp.planeX
        val py = fp.planeY
        val deg = fp.angleRad * 180f / PI.toFloat()

        // Far-below ground shadow
        rotate(degrees = deg, pivot = Offset(px + 95f, py + 115f)) {
            drawOval(Color(0x44000000), topLeft = Offset(px + 95f - 78f, py + 115f - 18f), size = Size(156f, 36f))
            drawRect(Color(0x44000000), topLeft = Offset(px + 95f - 16f, py + 115f - 108f), size = Size(34f, 216f))
        }

        // Giant C-130 Cargo Airplane
        rotate(degrees = deg, pivot = Offset(px, py)) {
            // Wings
            drawRoundRect(Color(0xFFCBD5E1), Offset(px - 22f, py - 118f), Size(44f, 236f), CornerRadius(10f, 10f))
            drawRect(Color(0xFFEA580C), Offset(px - 18f, py - 112f), Size(10f, 28f))
            drawRect(Color(0xFFEA580C), Offset(px - 18f, py + 84f), Size(10f, 28f))
            // Propellers (4 spinning discs)
            val spinAlpha = 0.55f + sin(time * 40f) * 0.25f
            listOf(-78f, -44f, 44f, 78f).forEach { wy ->
                drawRect(Color(0xFF334155), Offset(px + 14f, py + wy - 6f), Size(20f, 12f))
                drawRect(Color(0xFFFFFFFF).copy(alpha = spinAlpha), Offset(px + 33f, py + wy - 18f), Size(4f, 36f))
            }
            // Tail stabilizers
            drawRoundRect(Color(0xFF94A3B8), Offset(px - 88f, py - 48f), Size(26f, 96f), CornerRadius(6f, 6f))
            // Fuselage body
            drawRoundRect(Color(0xFFE2E8F0), Offset(px - 82f, py - 21f), Size(168f, 42f), CornerRadius(20f, 20f))
            drawRoundRect(Color(0xFF334155), Offset(px - 68f, py - 18f), Size(134f, 36f), CornerRadius(16f, 16f), style = Stroke(3f))
            // Accent stripe & "71" paint
            drawRect(Color(0xFFFF6B00), Offset(px - 58f, py - 4f), Size(118f, 8f))
            // Cockpit glass
            drawRoundRect(Color(0xFF0EA5E9), Offset(px + 54f, py - 12f), Size(22f, 24f), CornerRadius(8f, 8f))
            // Navigation strobes
            val strobe = (sin(time * 10f) > 0.2f)
            if (strobe) {
                drawCircle(Color(0xFFEF4444), radius = 7f, center = Offset(px - 10f, py - 118f))
                drawCircle(Color(0xFF22C55E), radius = 7f, center = Offset(px - 10f, py + 118f))
            }
        }
    }

    private fun DrawScope.drawAirborneCombatant(c: Combatant, time: Float) {
        val outfit = GameCatalog.outfitById(c.outfitId)
        val skin = GameCatalog.skinById(c.skinId)
        val isChute = c.dropState == DropState.PARACHUTE
        val altScale = 1f + c.altitude * 1.15f
        val sway = if (isChute) sin(time * 3.8f + c.id) * 9f else 0f

        // Ground shadow shrinking/sharpening as player gets closer to landing!
        val shadowOffset = 22f + c.altitude * 70f
        val shadowAlpha = (0.45f - c.altitude * 0.22f).coerceIn(0.18f, 0.45f)
        drawCircle(Color.Black.copy(alpha = shadowAlpha), radius = 14f + (1f - c.altitude) * 4f, center = Offset(c.x + shadowOffset, c.y + shadowOffset))

        val drawX = c.x + sway
        val drawY = c.y

        // Body silhouette scaled by altitude
        drawCircle(outfit.topColor, radius = 11f * altScale, center = Offset(drawX, drawY))
        drawCircle(skin.skinToneColor, radius = 7.5f * altScale, center = Offset(drawX, drawY - 4f * altScale))
        drawCircle(skin.hairColor, radius = 7.2f * altScale, center = Offset(drawX, drawY - 7f * altScale))

        // Parachute canopy & suspension cords!
        if (isChute) {
            val cw = 58f * altScale * 0.72f
            val ch = 26f * altScale * 0.72f
            val cy = drawY - 30f * altScale * 0.72f
            // Cords
            drawLine(Color.White.copy(alpha = 0.85f), Offset(drawX - cw * 0.45f, cy), Offset(drawX - 6f, drawY), 1.8f)
            drawLine(Color.White.copy(alpha = 0.85f), Offset(drawX + cw * 0.45f, cy), Offset(drawX + 6f, drawY), 1.8f)
            drawLine(Color.White.copy(alpha = 0.65f), Offset(drawX, cy - ch * 0.2f), Offset(drawX, drawY), 1.4f)
            // Canopy stripes
            val pColor = Color(c.parachuteColorHex)
            drawOval(pColor, Offset(drawX - cw * 0.5f, cy - ch * 0.5f), Size(cw, ch))
            drawOval(Color.White.copy(alpha = 0.85f), Offset(drawX - cw * 0.16f, cy - ch * 0.48f), Size(cw * 0.32f, ch * 0.96f))
            drawOval(Color(0xFF0F172A), Offset(drawX - cw * 0.5f, cy - ch * 0.5f), Size(cw, ch), style = Stroke(2f))
        }

        // Crisp ring for local player while dropping
        if (c.isPlayer) {
            drawCircle(Color(0xFFFFD54F), radius = 20f * altScale * 0.7f, center = Offset(drawX, drawY), style = Stroke(2.5f))
        }
        drawContext.canvas.nativeCanvas.drawText(c.name, drawX, drawY - (if (isChute) 54f else 26f), textPaint)
    }

    private fun DrawScope.drawLootItem(item: LootItem, time: Float) {
        val pulse = 1f + sin(time * 4f + item.id) * 0.12f
        val baseColor = when (item.kind) {
            LootKind.WEAPON -> Color(0xFFFF6B00)
            LootKind.AMMO -> Color(0xFFFACC15)
            LootKind.MEDKIT -> Color(0xFF10B981)
            LootKind.ARMOR_LV1 -> Color(0xFF94A3B8)
            LootKind.ARMOR_LV2 -> Color(0xFF0EA5E9)
            LootKind.ARMOR_LV3 -> Color(0xFFA855F7)
            LootKind.BACKPACK -> Color(0xFFEAB308)
        }
        drawCircle(baseColor.copy(alpha = 0.35f), radius = 15f * pulse, center = Offset(item.x, item.y))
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
                drawCircle(baseColor, radius = 8f, center = Offset(item.x, item.y))
                drawCircle(Color.White, radius = 3.2f, center = Offset(item.x, item.y))
            }
        }
    }

    private fun DrawScope.drawSupplyCrate(crate: SupplyCrate, time: Float, quality: GraphicsQuality) {
        val c = if (crate.opened) Color(0xFF64748B) else if (crate.tier >= 3) Color(0xFFF59E0B) else Color(0xFFDC2626)
        drawRoundRect(Color(0x55000000), Offset(crate.x - 16f, crate.y - 12f), Size(36f, 32f), CornerRadius(4f, 4f))
        drawRoundRect(c, Offset(crate.x - 18f, crate.y - 16f), Size(36f, 32f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0xFFFEF08A), Offset(crate.x - 14f, crate.y - 12f), Size(28f, 24f), CornerRadius(3f, 3f), style = Stroke(2.5f))
        drawLine(Color(0xFF0F172A), Offset(crate.x - 14f, crate.y), Offset(crate.x + 14f, crate.y), 2.5f)
        if (!crate.opened && quality != GraphicsQuality.LOW) {
            val sp = (sin(time * 5.2f + crate.sparklePhase) * 0.5f + 0.5f)
            drawCircle(Color(0xFFFFF0A6).copy(alpha = sp * 0.9f), radius = 4f + sp * 4f, center = Offset(crate.x + 12f, crate.y - 12f))
        }
    }

    private fun DrawScope.drawObstacle(obs: Obstacle, quality: GraphicsQuality) {
        when (obs.kind) {
            ObstacleKind.TREE -> {
                if (quality != GraphicsQuality.LOW) {
                    drawCircle(Color(0x38000000), radius = obs.radius + 4f, center = Offset(obs.x + 7f, obs.y + 8f))
                }
                drawCircle(Color(0xFF15803D), radius = obs.radius, center = Offset(obs.x, obs.y))
                drawCircle(Color(0xFF22C55E), radius = obs.radius * 0.72f, center = Offset(obs.x - 3f, obs.y - 3f))
                drawCircle(Color(0xFF86EFAC).copy(alpha = 0.45f), radius = obs.radius * 0.40f, center = Offset(obs.x - 6f, obs.y - 6f))
            }
            ObstacleKind.ROCK -> {
                drawCircle(Color(0x38000000), radius = obs.radius, center = Offset(obs.x + 4f, obs.y + 4f))
                drawCircle(Color(0xFF78716C), radius = obs.radius * 0.85f, center = Offset(obs.x, obs.y))
                drawCircle(Color(0xFFA8A29E), radius = obs.radius * 0.48f, center = Offset(obs.x - 4f, obs.y - 4f))
            }
            ObstacleKind.HAY_BALE -> {
                drawRoundRect(Color(0xFFEAB308), Offset(obs.x - obs.radius, obs.y - obs.radius * 0.75f), Size(obs.radius * 2f, obs.radius * 1.5f), CornerRadius(6f, 6f))
                drawLine(Color(0xFFA16207), Offset(obs.x - obs.radius + 6f, obs.y - obs.radius * 0.75f), Offset(obs.x - obs.radius + 6f, obs.y + obs.radius * 0.75f), 2.5f)
                drawLine(Color(0xFFA16207), Offset(obs.x + obs.radius - 6f, obs.y - obs.radius * 0.75f), Offset(obs.x + obs.radius - 6f, obs.y + obs.radius * 0.75f), 2.5f)
            }
            ObstacleKind.FUEL_TANK -> {
                drawCircle(Color(0x44000000), radius = obs.radius + 4f, center = Offset(obs.x + 6f, obs.y + 6f))
                drawCircle(Color(0xFFE2E8F0), radius = obs.radius, center = Offset(obs.x, obs.y))
                drawCircle(Color(0xFFDC2626), radius = obs.radius, center = Offset(obs.x, obs.y), style = Stroke(6f))
                drawCircle(Color(0xFF64748B), radius = obs.radius * 0.35f, center = Offset(obs.x, obs.y))
            }
            ObstacleKind.CONTAINER_ORANGE, ObstacleKind.CONTAINER_BLUE, ObstacleKind.CONTAINER_GREEN -> {
                val col = when (obs.kind) {
                    ObstacleKind.CONTAINER_ORANGE -> Color(0xFFEA580C)
                    ObstacleKind.CONTAINER_BLUE -> Color(0xFF2563EB)
                    else -> Color(0xFF16A34A)
                }
                drawRect(Color(0x44000000), Offset(obs.x - obs.halfW + 6f, obs.y - obs.halfH + 6f), Size(obs.halfW * 2f, obs.halfH * 2f))
                drawRect(col, Offset(obs.x - obs.halfW, obs.y - obs.halfH), Size(obs.halfW * 2f, obs.halfH * 2f))
                for (rx in (-obs.halfW + 12f).toInt()..(obs.halfW - 10f).toInt() step 14) {
                    drawLine(Color.Black.copy(alpha = 0.2f), Offset(obs.x + rx, obs.y - obs.halfH), Offset(obs.x + rx, obs.y + obs.halfH), 2f)
                }
            }
            ObstacleKind.WATCHTOWER -> {
                drawRect(Color(0xFF64748B), Offset(obs.x - obs.radius, obs.y - obs.radius), Size(obs.radius * 2f, obs.radius * 2f))
                drawRect(Color(0xFF334155), Offset(obs.x - obs.radius + 6f, obs.y - obs.radius + 6f), Size((obs.radius - 6f) * 2f, (obs.radius - 6f) * 2f))
                drawCircle(Color(0xFFFFD54F), radius = 5f, center = Offset(obs.x, obs.y))
            }
        }
    }

    private fun DrawScope.drawCombatant(c: Combatant, playerTeamId: Int, quality: GraphicsQuality, time: Float) {
        val skin = GameCatalog.skinById(c.skinId)
        val outfit = GameCatalog.outfitById(c.outfitId)
        val wSkin = GameCatalog.weaponSkinById(c.weaponSkinId)
        val w = c.activeSlot.weapon
        val deg = (c.aimAngle * 180f / PI.toFloat())
        val isAlly = !c.isPlayer && c.teamId == playerTeamId

        if (c.dashTimer > 0f) {
            drawCircle(Color(0x6638BDF8), radius = PLAYER_RADIUS + 12f, center = Offset(c.x, c.y))
        }
        if (c.isHealing) {
            drawCircle(Color(0x8810B981), radius = PLAYER_RADIUS + 9f, center = Offset(c.x, c.y), style = Stroke(4f))
        }
        if (quality != GraphicsQuality.LOW) {
            drawCircle(Color(0x44000000), radius = PLAYER_RADIUS + 3f, center = Offset(c.x + 3f, c.y + 5f))
        }

        if (c.isPlayer) {
            drawCircle(Color(0xDDFFD54F), radius = PLAYER_RADIUS + 6f, center = Offset(c.x, c.y), style = Stroke(2.8f))
        } else if (c.isRemoteHuman) {
            drawCircle(Color(0xEE38BDF8), radius = PLAYER_RADIUS + 7f, center = Offset(c.x, c.y), style = Stroke(2.8f))
        } else if (isAlly) {
            drawCircle(Color(0xCC10B981), radius = PLAYER_RADIUS + 6f, center = Offset(c.x, c.y), style = Stroke(2.5f))
        }

        val bob = sin(c.walkCycle) * 2.8f
        rotate(degrees = deg, pivot = Offset(c.x, c.y)) {
            // Boots/legs walk swing
            drawCircle(outfit.shoeColor, radius = 5.5f, center = Offset(c.x + bob, c.y - 9f))
            drawCircle(outfit.shoeColor, radius = 5.5f, center = Offset(c.x - bob, c.y + 9f))

            // Free Fire-style vibrant jacket/outfit shoulders
            val topCol = if (c.hitFlashTimer > 0f) Color.White else outfit.topColor
            drawRoundRect(
                color = topCol,
                topLeft = Offset(c.x - 10f, c.y - 16f),
                size = Size(20f, 32f),
                cornerRadius = CornerRadius(9f, 9f)
            )
            // Vest / trim stripe
            drawRoundRect(
                color = if (c.hitFlashTimer > 0f) Color.White else outfit.pantsColor,
                topLeft = Offset(c.x - 6f, c.y - 11f),
                size = Size(12f, 22f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRect(outfit.trimColor, Offset(c.x - 2f, c.y - 15f), Size(4f, 6f))
            drawRect(outfit.trimColor, Offset(c.x - 2f, c.y + 9f), Size(4f, 6f))

            // Weapon with equipped skin & recoil kick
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

            // Head (skin tone + styled hair + visor/bandana!)
            drawCircle(if (c.hitFlashTimer > 0f) Color.White else skin.skinToneColor, radius = 9.2f, center = Offset(c.x, c.y))
            drawCircle(skin.hairColor, radius = 8.4f, center = Offset(c.x - 2.2f, c.y))
            drawRoundRect(outfit.badgeColor, Offset(c.x + 3.5f, c.y - 6f), Size(4f, 12f), CornerRadius(2f, 2f))
        }

        // Overhead micro HP bar for wounded players & allies
        if (!c.isPlayer && (c.health < c.maxHealth || isAlly)) {
            val barW = 32f
            val bx = c.x - barW * 0.5f
            val by = c.y - 26f
            drawRect(Color(0xCC000000), Offset(bx, by), Size(barW, 4.5f))
            val hpFrac = (c.health / c.maxHealth).coerceIn(0f, 1f)
            drawRect(if (isAlly) Color(0xFF10B981) else Color(0xFFEF4444), Offset(bx, by), Size(barW * hpFrac, 4.5f))
        }

        // Show floating Emote bubble when triggered!
        if (c.emoteTimer > 0f && c.activeEmoteEmoji.isNotBlank()) {
            val bobY = sin(time * 8f) * 4f
            drawCircle(Color.White.copy(alpha = 0.92f), radius = 18f, center = Offset(c.x, c.y - 46f + bobY))
            drawContext.canvas.nativeCanvas.drawText(c.activeEmoteEmoji, c.x, c.y - 36f + bobY, emotePaint)
        }

        // Real human gamer names (NO [BOT] tag so matches feel like a real 20-player BR Rank lobby!)
        if (c.isRemoteHuman) {
            textPaint.color = android.graphics.Color.rgb(56, 189, 248)
            drawContext.canvas.nativeCanvas.drawText(c.name, c.x, c.y - 31f, textPaint)
        } else if (!c.isPlayer) {
            textPaint.color = if (c.hitFlashTimer > 0f) android.graphics.Color.rgb(255, 213, 79) else android.graphics.Color.WHITE
            drawContext.canvas.nativeCanvas.drawText(c.name, c.x, c.y - 31f, textPaint)
        }
    }
}
