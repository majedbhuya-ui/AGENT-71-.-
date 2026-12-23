package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

object MinimapRenderer {
    private val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)

    fun drawMinimap(scope: DrawScope, engine: GameEngine) = with(scope) {
        val map = engine.worldMap
        val sx = size.width / map.width
        val sy = size.height / map.height

        // Bright sunlit tropical island minimap
        drawRect(Color(0xFF4F8A3A))

        // Beach strip & ocean
        drawRect(
            color = Color(0xFFE6C884),
            topLeft = Offset(0f, map.beachTopY * sy),
            size = Size(size.width, (map.height - map.beachTopY) * sy)
        )
        drawRect(
            color = Color(0xFF0EA5C7),
            topLeft = Offset(0f, (map.height - 135f) * sy),
            size = Size(size.width, 140f * sy)
        )

        for ((rect, zone) in map.zoneRects) {
            drawRect(
                color = Color(zone.groundColor).copy(alpha = 0.9f),
                topLeft = Offset(rect.left * sx, rect.top * sy),
                size = Size(rect.width * sx, rect.height * sy)
            )
        }

        // River path
        val rPath = Path()
        map.riverCenter.forEachIndexed { i, pt ->
            if (i == 0) rPath.moveTo(pt.x * sx, pt.y * sy) else rPath.lineTo(pt.x * sx, pt.y * sy)
        }
        drawPath(rPath, color = Color(0xFF19A5C7), style = Stroke(width = (map.riverHalfWidth * 2f * sy).coerceAtLeast(4f)))

        // Bridges
        for (b in map.bridges) {
            drawRect(
                Color(0xFFF59E0B),
                Offset(b.rect.left * sx, b.rect.top * sy),
                Size((b.rect.width * sx).coerceAtLeast(3f), (b.rect.height * sy).coerceAtLeast(3f))
            )
        }

        // Houses
        for (b in map.buildings) {
            drawRect(
                Color(0xFFF1ECE1).copy(alpha = 0.9f),
                Offset(b.rect.left * sx, b.rect.top * sy),
                Size((b.rect.width * sx).coerceAtLeast(2.2f), (b.rect.height * sy).coerceAtLeast(2.2f))
            )
        }

        // Supply crates
        for (cr in engine.supplyCrates) {
            if (!cr.opened) {
                drawCircle(Color(0xFFFFD54F), radius = 2.2f, center = Offset(cr.x * sx, cr.y * sy))
            }
        }

        // Airplane flight path line + tiny plane marker
        val fp = engine.flightPath
        if (fp.progress < 1.04f) {
            drawLine(
                Color.White.copy(alpha = 0.85f),
                Offset(fp.startX * sx, fp.startY * sy),
                Offset(fp.endX * sx, fp.endY * sy),
                strokeWidth = 1.4f,
                pathEffect = dashEffect
            )
            drawCircle(Color(0xFFFF6B00), radius = 3.2f, center = Offset(fp.planeX * sx, fp.planeY * sy))
            drawCircle(Color.White, radius = 1.8f, center = Offset(fp.planeX * sx, fp.planeY * sy))
        }

        // Safe zone & next zone
        val sz = engine.safeZone
        drawCircle(
            color = Color(0xCCFFFFFF),
            radius = sz.nextRadius * sx,
            center = Offset(sz.nextCenterX * sx, sz.nextCenterY * sy),
            style = Stroke(1.3f, pathEffect = dashEffect)
        )
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = sz.radius * sx,
            center = Offset(sz.centerX * sx, sz.centerY * sy),
            style = Stroke(2.0f)
        )

        // Gunfire pings
        for (ping in engine.gunfirePings) {
            val a = (ping.life / 1.4f).coerceIn(0f, 1f)
            drawCircle(Color(0xFFEF4444).copy(alpha = a), radius = 3.5f + (1f - a) * 4f, center = Offset(ping.x * sx, ping.y * sy))
        }

        // Airborne players dots during drop
        for (c in engine.combatants) {
            if (!c.alive || c.isPlayer) continue
            if (c.dropState == DropState.SKYDIVING || c.dropState == DropState.PARACHUTE) {
                drawCircle(Color(0xFFFFD54F), radius = 1.8f, center = Offset(c.x * sx, c.y * sy))
            } else if (c.isRemoteHuman) {
                drawCircle(Color(0xFF38BDF8), radius = 3.2f, center = Offset(c.x * sx, c.y * sy))
            }
        }

        // Player chevron
        val px = engine.player.x * sx
        val py = engine.player.y * sy
        val a = engine.player.aimAngle
        val tip = Offset(px + cos(a) * 6f, py + sin(a) * 6f)
        val left = Offset(px + cos(a + 2.4f) * 4.5f, py + sin(a + 2.4f) * 4.5f)
        val right = Offset(px + cos(a - 2.4f) * 4.5f, py + sin(a - 2.4f) * 4.5f)
        val pPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(pPath, Color(0xFFFF6B00))
        drawCircle(Color.White, radius = 1.6f, center = Offset(px, py))
    }
}
