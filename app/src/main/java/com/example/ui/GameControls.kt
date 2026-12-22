package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * True multi-touch virtual joystick using awaitEachGesture with independent pointer ID tracking,
 * allowing simultaneous movement (left thumb) and aim-and-fire (right thumb).
 */
@Composable
fun VirtualJoystick(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 132.dp,
    accentColor: Color,
    isFiringRing: Boolean = false,
    onVectorChanged: (dx: Float, dy: Float, active: Boolean, angle: Float, magnitude: Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    var mag by remember { mutableStateOf(0f) }

    Canvas(
        modifier = modifier
            .size(sizeDp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxRadius = (minOf(size.width, size.height) * 0.36f).coerceAtLeast(24f)

                    fun emitPos(pos: Offset) {
                        val delta = pos - center
                        val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
                        val clamped = if (dist > maxRadius) Offset(delta.x / dist * maxRadius, delta.y / dist * maxRadius) else delta
                        knobOffset = clamped
                        val m = (dist / maxRadius).coerceIn(0f, 1f)
                        mag = m
                        active = true
                        val angle = atan2(delta.y, delta.x)
                        onVectorChanged(clamped.x / maxRadius, clamped.y / maxRadius, true, angle, m)
                    }

                    emitPos(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        change.consume()
                        emitPos(change.position)
                    }
                    knobOffset = Offset.Zero
                    active = false
                    mag = 0f
                    onVectorChanged(0f, 0f, false, 0f, 0f)
                }
            }
    ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val outerR = size.minDimension * 0.45f
        val knobR = size.minDimension * 0.19f
        val firingHot = isFiringRing && mag > 0.34f

        drawCircle(
            color = if (firingHot) Color(0x44FF6B00) else Color(0x330F1928),
            radius = outerR,
            center = center
        )
        drawCircle(
            color = if (firingHot) Color(0xFFFF6B00) else accentColor.copy(alpha = if (active) 0.9f else 0.5f),
            radius = outerR,
            center = center,
            style = Stroke(width = if (firingHot) 5f else 3f)
        )

        if (isFiringRing) {
            // Subtle auto-fire threshold guide ring
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = outerR * 0.38f,
                center = center,
                style = Stroke(width = 1.5f)
            )
        }

        drawCircle(
            color = if (firingHot) Color(0xFFFF6B00) else accentColor.copy(alpha = if (active) 0.92f else 0.65f),
            radius = knobR,
            center = center + knobOffset
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = knobR * 0.42f,
            center = center + knobOffset
        )
    }
}
