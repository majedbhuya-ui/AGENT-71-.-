package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalBgDeep
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalSurface

@Composable
fun LobbyHomeTab(
    profile: UserProfile,
    selectedMode: GameMode,
    language: AppLanguage,
    onSelectMode: (GameMode) -> Unit,
    onPlayClicked: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenMultiplayer: () -> Unit
) {
    val strings = LocalStrings.current
    val skin = GameCatalog.skinById(profile.selectedSkin)
    val weaponSkin = GameCatalog.weaponSkinById(profile.selectedWeaponSkin)
    val isBn = language == AppLanguage.BN

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OperativeHeroCard(
                    profile = profile,
                    skinName = if (isBn) skin.nameBn else skin.nameEn,
                    weaponSkinName = if (isBn) weaponSkin.nameBn else weaponSkin.nameEn,
                    skinAccent = skin.visorColor,
                    onClick = onOpenArmory,
                    modifier = Modifier.weight(0.42f).fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HeroBannerStrip(strings.appTitle, strings.tagline)
                    ModeSelectorCard(selectedMode, onSelectMode)
                    DeployActionButton(strings.play, onPlayClicked)
                    OnlineRoomsActionCard(onClick = onOpenMultiplayer)
                    QuickStatsRow(profile)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeroBannerStrip(strings.appTitle, strings.tagline)

                Row(
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OperativeHeroCard(
                        profile = profile,
                        skinName = if (isBn) skin.nameBn else skin.nameEn,
                        weaponSkinName = if (isBn) weaponSkin.nameBn else weaponSkin.nameEn,
                        skinAccent = skin.visorColor,
                        onClick = onOpenArmory,
                        modifier = Modifier.weight(0.52f).fillMaxSize()
                    )
                    Column(
                        modifier = Modifier.weight(0.48f).fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStatCard(strings.statsWins, "${profile.wins}", RewardGold, Icons.Filled.EmojiEvents)
                        MiniStatCard(strings.statsKills, "${profile.kills}", TacticalOrange, Icons.Filled.Shield)
                        MiniStatCard(strings.statsMatches, "${profile.matchesPlayed}", DeltaEmerald, Icons.Filled.Groups)
                    }
                }

                ModeSelectorCard(selectedMode, onSelectMode)
                DeployActionButton(strings.play, onPlayClicked)
                OnlineRoomsActionCard(onClick = onOpenMultiplayer)
            }
        }
    }
}

@Composable
private fun HeroBannerStrip(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, TacticalBorder, RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = "Bangladesh Delta Arena",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to TacticalBgDeep.copy(alpha = 0.88f),
                        0.6f to TacticalBgDeep.copy(alpha = 0.45f),
                        1f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.5.sp),
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DeltaEmerald
            )
        }
    }
}

@Composable
private fun OperativeHeroCard(
    profile: UserProfile,
    skinName: String,
    weaponSkinName: String,
    skinAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = TacticalSurface,
        modifier = modifier.border(1.5.dp, skinAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_agent_card),
                contentDescription = "AGENT 71 Operative",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to TacticalBgDeep.copy(alpha = 0.35f),
                            1f to TacticalBgDeep.copy(alpha = 0.94f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Surface(
                    color = skinAccent.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = skinName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = skinAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = weaponSkinName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModeSelectorCard(selectedMode: GameMode, onSelectMode: (GameMode) -> Unit) {
    val strings = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TacticalBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameMode.entries.forEach { mode ->
                    val active = mode == selectedMode
                    val label = when (mode) {
                        GameMode.SOLO -> strings.modeSolo
                        GameMode.DUO -> strings.modeDuo
                        GameMode.SQUAD -> strings.modeSquad
                    }
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) TacticalOrange else TacticalBgDeep,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .border(
                                1.dp,
                                if (active) Color(0xFFFFB800) else TacticalBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .testTag("mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (mode == GameMode.SOLO) Icons.Filled.Person else Icons.Filled.Groups,
                                contentDescription = null,
                                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = DeltaEmerald, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.modeBotHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DeployActionButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
        contentPadding = PaddingValues(vertical = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .border(1.5.dp, RewardGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .testTag("play_deploy_button")
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TacticalBorder, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = Color.White)
            }
        }
    }
}

@Composable
private fun OnlineRoomsActionCard(onClick: () -> Unit) {
    val strings = LocalStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A2233),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, ArmorCyan.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .testTag("open_multiplayer_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = ArmorCyan.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Wifi,
                    contentDescription = strings.mpTitle,
                    tint = ArmorCyan,
                    modifier = Modifier.padding(10.dp).size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.mpTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.mpFriendsRoomHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArmorCyan.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = ArmorCyan,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.mpLiveTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF06131E),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickStatsRow(profile: UserProfile) {
    val strings = LocalStrings.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f)) { MiniStatCard(strings.statsWins, "${profile.wins}", RewardGold, Icons.Filled.EmojiEvents) }
        Box(Modifier.weight(1f)) { MiniStatCard(strings.statsKills, "${profile.kills}", TacticalOrange, Icons.Filled.Shield) }
        Box(Modifier.weight(1f)) { MiniStatCard(strings.statsMatches, "${profile.matchesPlayed}", DeltaEmerald, Icons.Filled.Groups) }
    }
}
