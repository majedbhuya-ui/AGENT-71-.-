package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentSkin
import com.example.data.AvatarHelper
import com.example.data.EmoteDef
import com.example.data.OutfitDef
import com.example.data.RankTier
import com.example.data.WeaponSkin
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

val GemsCyan = Color(0xFF38BDF8)
val GemsDeep = Color(0xFF0369A1)

@Composable
fun GemDiamondIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = GemsCyan
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.14f)
            lineTo(w * 0.75f, h * 0.14f)
            lineTo(w * 0.96f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.92f)
            lineTo(w * 0.04f, h * 0.40f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(Color(0xFFE0F2FE), tint, Color(0xFF0284C7))
            )
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = w * 0.07f)
        )
        // Shine facet
        val facet = Path().apply {
            moveTo(w * 0.25f, h * 0.14f)
            lineTo(w * 0.50f, h * 0.40f)
            lineTo(w * 0.75f, h * 0.14f)
            close()
        }
        drawPath(facet, color = Color.White.copy(alpha = 0.45f))
    }
}

@Composable
fun PlayerAvatarView(
    avatarData: String,
    fallbackName: String,
    sizeDp: Dp = 40.dp,
    borderColor: Color = ArmorCyan,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarData) {
        AvatarHelper.decodeBase64(avatarData)?.asImageBitmap()
    }
    val initial = remember(fallbackName) {
        fallbackName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1E3A8A)))
            )
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = fallbackName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (sizeDp.value * 0.42f).sp
            )
        }
    }
}

@Composable
fun RankTierBadge(
    tier: RankTier,
    rankPoints: Long,
    isBn: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tier.color.copy(alpha = 0.18f),
        modifier = modifier.border(1.dp, tier.color.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = tier.nameEn,
                tint = tier.color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${if (isBn) tier.nameBn else tier.nameEn} • $rankPoints RP",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily
                ),
                color = tier.color,
                maxLines = 1
            )
        }
    }
}

/**
 * Vibrant Free Fire-style 2D full-body standing character showcase wearing the equipped
 * Character (skin tone, hair, accent), Outfit (top, trim, pants, shoes, badge),
 * Weapon finish, and playing the active Emote animation.
 */
@Composable
fun CharacterPreviewCanvas(
    skin: AgentSkin,
    outfit: OutfitDef,
    weaponSkin: WeaponSkin,
    emote: EmoteDef,
    emoteNonce: Int,
    modifier: Modifier = Modifier
) {
    val idleTransition = rememberInfiniteTransition(label = "char_idle")
    val breath by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val glowPulse by idleTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val emoteProgress = remember { Animatable(0f) }
    LaunchedEffect(emoteNonce) {
        if (emoteNonce > 0) {
            emoteProgress.snapTo(0f)
            emoteProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
            )
        }
    }

    val isEmoting = emoteNonce > 0 && emoteProgress.value > 0f && emoteProgress.value < 1f
    val t = emoteProgress.value

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val baseY = h * 0.89f
            val s = (h / 260f).coerceIn(0.45f, 1.85f)

            // Emote kinetic transforms
            val bounceY = when {
                !isEmoting -> -breath * 4f * s
                emote.id == "emote_dance" -> -kotlin.math.abs(sin(t * PI * 6)).toFloat() * 18f * s
                emote.id == "emote_crown" -> -sin(t * PI).toFloat() * 14f * s
                emote.id == "emote_flex" -> -sin(t * PI * 2).toFloat() * 8f * s
                else -> -sin(t * PI).toFloat() * 6f * s
            }
            val swayX = if (isEmoting && emote.id == "emote_dance") {
                sin(t * PI * 6).toFloat() * 9f * s
            } else 0f

            val rightArmAngle = when {
                !isEmoting -> 12f + breath * 3f
                emote.id == "emote_salute" -> -118f + sin(t * PI * 2).toFloat() * 6f
                emote.id == "emote_wave" -> -135f + sin(t * PI * 10).toFloat() * 24f
                emote.id == "emote_dance" -> -105f + sin(t * PI * 8).toFloat() * 35f
                emote.id == "emote_flex" -> -110f + sin(t * PI * 4).toFloat() * 12f
                emote.id == "emote_crown" -> -125f
                else -> 12f
            }
            val leftArmAngle = when {
                !isEmoting -> -14f - breath * 2f
                emote.id == "emote_dance" -> 105f - sin(t * PI * 8).toFloat() * 35f
                emote.id == "emote_flex" -> 110f - sin(t * PI * 4).toFloat() * 12f
                emote.id == "emote_crown" -> 125f
                else -> -14f
            }

            // Sunlit stage pedestal ring
            drawOval(
                color = Color(0xFF000000).copy(alpha = 0.28f),
                topLeft = Offset(cx - 56f * s, baseY - 10f * s),
                size = Size(112f * s, 22f * s)
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        outfit.trimColor.copy(alpha = 0.35f * glowPulse),
                        skin.accentColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, baseY),
                    radius = 74f * s
                ),
                topLeft = Offset(cx - 74f * s, baseY - 18f * s),
                size = Size(148f * s, 36f * s)
            )
            drawOval(
                color = outfit.badgeColor.copy(alpha = 0.85f * glowPulse),
                topLeft = Offset(cx - 48f * s, baseY - 8f * s),
                size = Size(96f * s, 16f * s),
                style = Stroke(width = 2.5f * s)
            )

            // Back aura rays for mythic feel / emote
            if (isEmoting) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(emote.accentColor.copy(alpha = 0.38f * sin(t * PI).toFloat()), Color.Transparent),
                        center = Offset(cx, h * 0.48f),
                        radius = 96f * s
                    ),
                    radius = 96f * s,
                    center = Offset(cx, h * 0.48f)
                )
            }

            val bodyTop = baseY - 152f * s + bounceY
            val pcx = cx + swayX

            // Legs / Pants (Outfit color)
            val hipY = bodyTop + 72f * s
            drawRoundRect(
                color = outfit.pantsColor,
                topLeft = Offset(pcx - 22f * s, hipY),
                size = Size(19f * s, 62f * s),
                cornerRadius = CornerRadius(7f * s, 7f * s)
            )
            drawRoundRect(
                color = outfit.pantsColor,
                topLeft = Offset(pcx + 3f * s, hipY),
                size = Size(19f * s, 62f * s),
                cornerRadius = CornerRadius(7f * s, 7f * s)
            )
            // Knee stripe accent
            drawRect(outfit.trimColor, Offset(pcx - 22f * s, hipY + 34f * s), Size(19f * s, 4f * s))
            drawRect(outfit.trimColor, Offset(pcx + 3f * s, hipY + 34f * s), Size(19f * s, 4f * s))

            // Sneakers / Boots
            drawRoundRect(
                color = outfit.shoeColor,
                topLeft = Offset(pcx - 27f * s, baseY - 18f * s),
                size = Size(26f * s, 14f * s),
                cornerRadius = CornerRadius(6f * s, 6f * s)
            )
            drawRoundRect(
                color = outfit.shoeColor,
                topLeft = Offset(pcx + 1f * s, baseY - 18f * s),
                size = Size(26f * s, 14f * s),
                cornerRadius = CornerRadius(6f * s, 6f * s)
            )
            // Shoe white soles
            drawRoundRect(Color.White, Offset(pcx - 27f * s, baseY - 7f * s), Size(26f * s, 4f * s), CornerRadius(2f * s))
            drawRoundRect(Color.White, Offset(pcx + 1f * s, baseY - 7f * s), Size(26f * s, 4f * s), CornerRadius(2f * s))

            // Left arm behind / holding weapon
            rotate(degrees = leftArmAngle, pivot = Offset(pcx - 27f * s, bodyTop + 14f * s)) {
                drawRoundRect(
                    color = outfit.topColor,
                    topLeft = Offset(pcx - 36f * s, bodyTop + 10f * s),
                    size = Size(16f * s, 48f * s),
                    cornerRadius = CornerRadius(8f * s, 8f * s)
                )
                drawRect(outfit.trimColor, Offset(pcx - 36f * s, bodyTop + 44f * s), Size(16f * s, 5f * s))
                drawCircle(skin.skinToneColor, 7f * s, Offset(pcx - 28f * s, bodyTop + 60f * s))
            }

            // Weapon slung diagonally across chest when not waving/flexing
            if (!isEmoting) {
                rotate(degrees = -22f, pivot = Offset(pcx, bodyTop + 48f * s)) {
                    drawRoundRect(
                        color = weaponSkin.primaryColor,
                        topLeft = Offset(pcx - 44f * s, bodyTop + 42f * s),
                        size = Size(86f * s, 11f * s),
                        cornerRadius = CornerRadius(3f * s, 3f * s)
                    )
                    drawRect(weaponSkin.accentColor, Offset(pcx - 14f * s, bodyTop + 44f * s), Size(28f * s, 6f * s))
                    // Barrel + mag
                    drawRect(Color(0xFF0F172A), Offset(pcx + 38f * s, bodyTop + 45f * s), Size(18f * s, 5f * s))
                    drawRoundRect(Color(0xFF1E293B), Offset(pcx - 4f * s, bodyTop + 52f * s), Size(9f * s, 18f * s), CornerRadius(2f * s))
                }
            }

            // Jacket / Torso (Outfit top)
            drawRoundRect(
                color = outfit.topColor,
                topLeft = Offset(pcx - 29f * s, bodyTop + 4f * s),
                size = Size(58f * s, 72f * s),
                cornerRadius = CornerRadius(14f * s, 14f * s)
            )
            // Center vest / zipper panel
            drawRoundRect(
                color = Color(0xFF0F172A).copy(alpha = 0.25f),
                topLeft = Offset(pcx - 12f * s, bodyTop + 6f * s),
                size = Size(24f * s, 68f * s),
                cornerRadius = CornerRadius(6f * s, 6f * s)
            )
            // Trim lines & emblem
            drawLine(
                color = outfit.trimColor,
                start = Offset(pcx, bodyTop + 6f * s),
                end = Offset(pcx, bodyTop + 74f * s),
                strokeWidth = 3f * s
            )
            drawRoundRect(
                color = outfit.badgeColor,
                topLeft = Offset(pcx + 8f * s, bodyTop + 22f * s),
                size = Size(13f * s, 8f * s),
                cornerRadius = CornerRadius(3f * s)
            )
            // Belt
            drawRoundRect(Color(0xFF18181B), Offset(pcx - 30f * s, hipY - 4f * s), Size(60f * s, 10f * s), CornerRadius(3f * s))
            drawRoundRect(Color(0xFFFFD54F), Offset(pcx - 7f * s, hipY - 3f * s), Size(14f * s, 8f * s), CornerRadius(2f * s))

            // Right arm
            rotate(degrees = rightArmAngle, pivot = Offset(pcx + 27f * s, bodyTop + 14f * s)) {
                drawRoundRect(
                    color = outfit.topColor,
                    topLeft = Offset(pcx + 20f * s, bodyTop + 10f * s),
                    size = Size(16f * s, 48f * s),
                    cornerRadius = CornerRadius(8f * s, 8f * s)
                )
                drawRect(outfit.trimColor, Offset(pcx + 20f * s, bodyTop + 44f * s), Size(16f * s, 5f * s))
                drawCircle(skin.skinToneColor, 7f * s, Offset(pcx + 28f * s, bodyTop + 60f * s))
            }

            // Neck
            drawRoundRect(
                color = skin.skinToneColor,
                topLeft = Offset(pcx - 8f * s, bodyTop - 6f * s),
                size = Size(16f * s, 16f * s),
                cornerRadius = CornerRadius(4f * s)
            )

            // Head
            val headCy = bodyTop - 26f * s
            drawCircle(
                color = skin.skinToneColor,
                radius = 23f * s,
                center = Offset(pcx, headCy)
            )
            // Hair (styled spiky crown)
            val hairPath = Path().apply {
                moveTo(pcx - 24f * s, headCy - 2f * s)
                lineTo(pcx - 25f * s, headCy - 18f * s)
                lineTo(pcx - 12f * s, headCy - 30f * s)
                lineTo(pcx + 2f * s, headCy - 25f * s)
                lineTo(pcx + 14f * s, headCy - 31f * s)
                lineTo(pcx + 25f * s, headCy - 16f * s)
                lineTo(pcx + 24f * s, headCy - 2f * s)
                quadraticTo(pcx, headCy - 14f * s, pcx - 24f * s, headCy - 2f * s)
                close()
            }
            drawPath(hairPath, color = skin.hairColor)

            // Expressive eyes / tactical visor band
            drawRoundRect(
                color = skin.visorColor,
                topLeft = Offset(pcx - 16f * s, headCy - 6f * s),
                size = Size(12f * s, 7f * s),
                cornerRadius = CornerRadius(3f * s)
            )
            drawRoundRect(
                color = skin.visorColor,
                topLeft = Offset(pcx + 4f * s, headCy - 6f * s),
                size = Size(12f * s, 7f * s),
                cornerRadius = CornerRadius(3f * s)
            )
            // Bridge of glasses
            drawLine(
                color = Color(0xFF0F172A),
                start = Offset(pcx - 4f * s, headCy - 2.5f * s),
                end = Offset(pcx + 4f * s, headCy - 2.5f * s),
                strokeWidth = 2.5f * s,
                cap = StrokeCap.Round
            )
            // Confident smirk
            val smile = Path().apply {
                moveTo(pcx - 7f * s, headCy + 9f * s)
                quadraticTo(pcx, headCy + 14f * s, pcx + 8f * s, headCy + 8f * s)
            }
            drawPath(smile, color = Color(0xFF451A03), style = Stroke(width = 2.2f * s, cap = StrokeCap.Round))

            // King crown emote visual above head
            if (isEmoting && emote.id == "emote_crown") {
                val cyCrown = headCy - 40f * s
                val crown = Path().apply {
                    moveTo(pcx - 16f * s, cyCrown + 12f * s)
                    lineTo(pcx - 18f * s, cyCrown - 6f * s)
                    lineTo(pcx - 6f * s, cyCrown + 2f * s)
                    lineTo(pcx, cyCrown - 12f * s)
                    lineTo(pcx + 6f * s, cyCrown + 2f * s)
                    lineTo(pcx + 18f * s, cyCrown - 6f * s)
                    lineTo(pcx + 16f * s, cyCrown + 12f * s)
                    close()
                }
                drawPath(crown, color = Color(0xFFFFD54F))
                drawPath(crown, color = Color(0xFFB45309), style = Stroke(2f * s))
            }
        }

        // Floating emote bubble overlay
        if (isEmoting) {
            val lift = (-sin(t * PI) * 28f).roundToInt()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .offset { IntOffset(0, lift) }
                    .border(2.dp, emote.accentColor, RoundedCornerShape(18.dp))
            ) {
                Text(
                    text = "${emote.emoji} ${emote.nameEn}",
                    color = Color(0xFF0F172A),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
