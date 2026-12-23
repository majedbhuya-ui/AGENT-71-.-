package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.UserProfile
import com.example.i18n.AppLanguage
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalOrange

@Composable
fun LobbyHomeTab(
    profile: UserProfile,
    language: AppLanguage,
    isVerifiedAdmin: Boolean,
    isOfflineMode: Boolean = false,
    onPlayClicked: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val skin = GameCatalog.skinById(profile.selectedSkin)
    val outfit = GameCatalog.outfitById(profile.selectedOutfit)
    val weaponSkin = GameCatalog.weaponSkinById(profile.selectedWeaponSkin)
    val emote = GameCatalog.emoteById(profile.selectedEmote)
    var emoteNonce by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Vibrant sunlit tropical island backdrop (Free Fire daytime vibe)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF0EA5E9),
                    0.38f to Color(0xFF38BDF8),
                    0.62f to Color(0xFFBAE6FD),
                    0.63f to Color(0xFF0284C7),
                    0.80f to Color(0xFF0F766E),
                    1.0f to Color(0xFF0F172A)
                )
            )
            // Warm sun disk
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A).copy(alpha = 0.6f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.18f),
                    radius = h * 0.30f
                ),
                radius = h * 0.30f,
                center = Offset(w * 0.72f, h * 0.18f)
            )
            // Soft clouds
            drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.08f, h * 0.12f), Size(w * 0.18f, h * 0.08f))
            drawOval(Color.White.copy(alpha = 0.45f), Offset(w * 0.36f, h * 0.08f), Size(w * 0.22f, h * 0.09f))
            drawOval(Color.White.copy(alpha = 0.5f), Offset(w * 0.76f, h * 0.26f), Size(w * 0.20f, h * 0.08f))

            // Distant tropical island silhouette
            val hill = Path().apply {
                moveTo(0f, h * 0.65f)
                quadraticTo(w * 0.14f, h * 0.44f, w * 0.30f, h * 0.60f)
                quadraticTo(w * 0.48f, h * 0.38f, w * 0.68f, h * 0.58f)
                quadraticTo(w * 0.85f, h * 0.42f, w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                hill,
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF15803D).copy(alpha = 0.72f),
                    0.5f to Color(0xFF166534).copy(alpha = 0.88f),
                    1.0f to Color(0xFF0F172A)
                )
            )

            // Lobby spotlight floor deck
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF1E293B).copy(alpha = 0.92f), Color(0xFF0F172A).copy(alpha = 0.80f), Color.Transparent),
                    center = Offset(w * 0.46f, h * 0.88f),
                    radius = w * 0.28f
                ),
                topLeft = Offset(w * 0.18f, h * 0.72f),
                size = Size(w * 0.56f, h * 0.30f)
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // LEFT RAIL: Quick Lobby Buttons (Vault, Store, Missions, Rooms, Admin)
                    Column(
                        modifier = Modifier
                            .width(132.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        LobbyShortcutButton(
                            label = if (isBn) "ভল্ট" else "VAULT",
                            subtitle = if (isBn) "পোশাক ও ক্যারেক্টার" else "Loadout & Looks",
                            icon = Icons.Filled.Checkroom,
                            accent = Color(0xFF34D399),
                            tag = "lobby_vault_button",
                            onClick = onOpenVault
                        )
                        LobbyShortcutButton(
                            label = if (isBn) "স্টোর" else "STORE",
                            subtitle = if (isBn) "কয়েন ও জেমস" else "Coins & Gems",
                            icon = Icons.Filled.Storefront,
                            accent = Color(0xFFFFB800),
                            tag = "lobby_store_button",
                            onClick = onOpenStore
                        )
                        LobbyShortcutButton(
                            label = if (isBn) "মিশন" else "MISSIONS",
                            subtitle = if (isBn) "ফ্রি জেমস নিন" else "Daily Tasks",
                            icon = Icons.Filled.Assignment,
                            accent = Color(0xFF38BDF8),
                            tag = "lobby_missions_button",
                            onClick = onOpenMissions
                        )
                        if (!isOfflineMode) {
                            LobbyShortcutButton(
                                label = if (isBn) "অনলাইন রুম" else "ROOMS",
                                subtitle = if (isBn) "বন্ধুদের সাথে" else "Friend Code",
                                icon = Icons.Filled.Wifi,
                                accent = Color(0xFFA78BFA),
                                tag = "open_multiplayer_button",
                                onClick = onOpenMultiplayer
                            )
                        }
                        if (isVerifiedAdmin) {
                            LobbyShortcutButton(
                                label = if (isBn) "অ্যাডমিন" else "ADMIN",
                                subtitle = if (isBn) "সব কন্ট্রোল" else "Full Control",
                                icon = Icons.Filled.AdminPanelSettings,
                                accent = RewardGold,
                                tag = "lobby_admin_button",
                                onClick = onOpenAdmin
                            )
                        }
                    }

                    // CENTER STAGE: Full-body Animated Character wearing equipped Outfit + Emote
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // Top rank badge over sky
                        RankTierBadge(
                            tier = profile.rankTier,
                            rankPoints = profile.rankPoints,
                            isBn = isBn,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
                        )

                        CharacterPreviewCanvas(
                            skin = skin,
                            outfit = outfit,
                            weaponSkin = weaponSkin,
                            emote = emote,
                            emoteNonce = emoteNonce,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 24.dp, bottom = 52.dp)
                        )

                        // Floating Emote trigger button
                        Surface(
                            onClick = { emoteNonce++ },
                            shape = CircleShape,
                            color = Color(0xFF0F172A).copy(alpha = 0.86f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = 62.dp)
                                .size(50.dp)
                                .border(2.dp, emote.accentColor, CircleShape)
                                .testTag("lobby_emote_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emote.emoji, fontSize = 22.sp)
                            }
                        }

                        // Character Name + Perk chip
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.84f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .border(1.dp, skin.accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isBn) skin.nameBn else skin.nameEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text("•", color = Color.White.copy(alpha = 0.4f))
                                Text(
                                    text = if (isBn) outfit.nameBn else outfit.nameEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = outfit.badgeColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("•", color = Color.White.copy(alpha = 0.4f))
                                Text(
                                    text = if (isBn) skin.perkBn else skin.perkEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeltaEmerald,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // RIGHT ACTION PANEL: Single BR RANK (20 Players) Mode + Big Golden START
                    Column(
                        modifier = Modifier
                            .width(206.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.End
                    ) {
                        if (isOfflineMode) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF78350F).copy(alpha = 0.9f),
                                modifier = Modifier.fillMaxWidth().border(1.dp, RewardGold, RoundedCornerShape(10.dp))
                            ) {
                                Text(
                                    text = if (isBn) "অফলাইন লোকাল সেভ মোড" else "Local Save Mode (No Cloud)",
                                    color = Color(0xFFFEF3C7),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Compact Career Mini-Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LobbyMiniStat(if (isBn) "জয়" else "WINS", "${profile.wins}", RewardGold, Modifier.weight(1f))
                            LobbyMiniStat(if (isBn) "কিল" else "KILLS", "${profile.kills}", TacticalOrange, Modifier.weight(1f))
                            LobbyMiniStat(if (isBn) "ম্যাচ" else "MATCH", "${profile.matchesPlayed}", ArmorCyan, Modifier.weight(1f))
                        }

                        // Single BR RANK mode banner
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = RewardGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "BR RANK",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.5.sp
                                        ),
                                        color = Color.White
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Surface(color = DeltaEmerald.copy(alpha = 0.22f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "20/20",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily),
                                            color = DeltaEmerald,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isBn) "প্লেন ড্রপ • প্যারাশুট • ২০ জন প্লেয়ার"
                                    else "Plane Drop • Parachute • 20 Players",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFBAE6FD)
                                )
                            }
                        }

                        // Big Free Fire-style Golden START button
                        Button(
                            onClick = onPlayClicked,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFB800),
                                contentColor = Color(0xFF1C1917)
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .border(2.dp, Color(0xFFFFFBEB), RoundedCornerShape(16.dp))
                                .testTag("play_deploy_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "START" else "START",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 2.5.sp
                                )
                            )
                        }
                    }
                }
            } else {
                // Compact portrait fallback
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RankTierBadge(profile.rankTier, profile.rankPoints, isBn)
                    Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                        CharacterPreviewCanvas(
                            skin = skin,
                            outfit = outfit,
                            weaponSkin = weaponSkin,
                            emote = emote,
                            emoteNonce = emoteNonce,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            onClick = { emoteNonce++ },
                            shape = CircleShape,
                            color = Color(0xFF0F172A).copy(alpha = 0.86f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp)
                                .border(2.dp, emote.accentColor, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(emote.emoji, fontSize = 20.sp) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenVault, modifier = Modifier.weight(1f).height(48.dp)) { Text(if (isBn) "ভল্ট" else "VAULT") }
                        Button(onClick = onOpenStore, modifier = Modifier.weight(1f).height(48.dp)) { Text(if (isBn) "স্টোর" else "STORE") }
                    }
                    Button(
                        onClick = onPlayClicked,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB800), contentColor = Color(0xFF1C1917)),
                        modifier = Modifier.fillMaxWidth().height(56.dp).testTag("play_deploy_button")
                    ) {
                        Text("BR RANK • START", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyShortcutButton(
    label: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0F172A).copy(alpha = 0.82f),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LobbyMiniStat(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0F172A).copy(alpha = 0.80f),
        modifier = modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2E8F0))
        }
    }
}
