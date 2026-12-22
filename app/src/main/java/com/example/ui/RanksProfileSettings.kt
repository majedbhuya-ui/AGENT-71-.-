package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardSort
import com.example.data.MatchHistoryRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalBgDeep
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalSurface

@Composable
fun RanksTab(
    state: UiState<List<LeaderboardEntry>>,
    currentUserId: String
) {
    val strings = LocalStrings.current
    var sortBy by remember { mutableStateOf(LeaderboardSort.WINS) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(strings.leaderboard, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                LeaderboardSort.WINS to strings.sortWins,
                LeaderboardSort.KILLS to strings.sortKills,
                LeaderboardSort.LEVEL to strings.sortLevel
            ).forEach { (sort, label) ->
                val active = sort == sortBy
                Surface(
                    onClick = { sortBy = sort },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) RewardGold else TacticalSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, if (active) RewardGold else TacticalBorder, RoundedCornerShape(10.dp))
                        .testTag("rank_sort_${sort.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) TacticalBgDeep else Color.White
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when (state) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TacticalOrange)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.message, color = DangerCrimson, textAlign = TextAlign.Center)
            }
            is UiState.Success -> {
                val sorted = remember(state.data, sortBy) {
                    when (sortBy) {
                        LeaderboardSort.WINS -> state.data.sortedWith(compareByDescending<LeaderboardEntry> { it.wins }.thenByDescending { it.kills })
                        LeaderboardSort.KILLS -> state.data.sortedWith(compareByDescending<LeaderboardEntry> { it.kills }.thenByDescending { it.wins })
                        LeaderboardSort.LEVEL -> state.data.sortedWith(compareByDescending<LeaderboardEntry> { it.level }.thenByDescending { it.wins })
                    }
                }
                if (sorted.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.EmojiEvents, null, tint = RewardGold, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(strings.noRankingsYet, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(sorted, key = { _, e -> e.userId.ifBlank { e.id } }) { index, entry ->
                            val isMe = entry.userId == currentUserId
                            val medalColor = when (index) {
                                0 -> RewardGold
                                1 -> Color(0xFFCBD5E1)
                                2 -> Color(0xFFCD7F32)
                                else -> TacticalBorder
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isMe) TacticalOrange.copy(alpha = 0.16f) else TacticalSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, if (isMe) TacticalOrange else medalColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(medalColor.copy(alpha = 0.22f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "#${index + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (index < 3) medalColor else Color.White
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            entry.displayName + if (isMe) " (YOU)" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${strings.levelShort} ${entry.level} • ${entry.matchesPlayed} ${strings.statsMatches}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val metricValue = when (sortBy) {
                                        LeaderboardSort.WINS -> "${entry.wins}"
                                        LeaderboardSort.KILLS -> "${entry.kills}"
                                        LeaderboardSort.LEVEL -> "L${entry.level}"
                                    }
                                    Text(
                                        metricValue,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                        color = when (sortBy) {
                                            LeaderboardSort.WINS -> RewardGold
                                            LeaderboardSort.KILLS -> TacticalOrange
                                            LeaderboardSort.LEVEL -> DeltaEmerald
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileTab(
    profile: UserProfile,
    historyState: UiState<List<MatchHistoryRecord>>,
    isVerifiedAdmin: Boolean,
    onSaveName: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    val (minXp, maxXp) = GameCatalog.xpBoundsForLevel(profile.level.toInt())
    val xpProg = ((profile.xp - minXp).toFloat() / (maxXp - minXp).coerceAtLeast(1L)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TacticalSurface,
                modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.profileTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(
                                "${strings.savedAccount}: ${profile.email.ifBlank { "Google Account" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isVerifiedAdmin) {
                            Surface(
                                color = RewardGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, RewardGold, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, null, tint = RewardGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.adminBadge, style = MaterialTheme.typography.labelSmall, color = RewardGold)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.levelShort} ${profile.level}", style = MaterialTheme.typography.titleMedium, color = RewardGold)
                        Text("${profile.xp} / $maxXp XP", style = MaterialTheme.typography.labelSmall, color = DeltaEmerald)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { xpProg },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = DeltaEmerald,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { if (it.length <= 24) nameInput = it },
                            label = { Text(strings.callsign) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("profile_name_input")
                        )
                        Button(
                            onClick = { onSaveName(nameInput) },
                            enabled = nameInput.trim().length >= 2 && nameInput.trim() != profile.displayName,
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(54.dp).testTag("profile_save_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = strings.saveName)
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStatBox(strings.statsWins, "${profile.wins}", RewardGold, Modifier.weight(1f))
                ProfileStatBox(strings.statsKills, "${profile.kills}", TacticalOrange, Modifier.weight(1f))
                ProfileStatBox(strings.statsMatches, "${profile.matchesPlayed}", DeltaEmerald, Modifier.weight(1f))
                ProfileStatBox(strings.statsDamage, "${profile.totalDamage}", ArmorCyan, Modifier.weight(1f))
            }
        }

        item { SectionHeader(strings.matchHistory) }
        when (historyState) {
            UiState.Loading -> item { CircularProgressIndicator(color = TacticalOrange, modifier = Modifier.padding(12.dp)) }
            is UiState.Error -> item { Text(historyState.message, color = DangerCrimson) }
            is UiState.Success -> {
                if (historyState.data.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TacticalSurface,
                            modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                strings.noMatchesYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(historyState.data, key = { it.id.ifBlank { "${it.createdAt?.seconds}_${it.rank}" } }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TacticalSurface,
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (rec.rank == 1L) RewardGold else TacticalBorder, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "#${rec.rank}  •  ${rec.mode}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (rec.rank == 1L) RewardGold else Color.White
                                    )
                                    Text(
                                        "${rec.kills} ${strings.statsKills}  •  ${rec.damage} ${strings.statsDamage}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("+${rec.coinsEarned}c", style = MaterialTheme.typography.labelMedium, color = RewardGold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = DangerCrimson)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, color = DangerCrimson, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TacticalSurface,
        modifier = modifier.border(1.dp, TacticalBorder, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun SettingsDialog(
    settings: GameSettings,
    onSfxChange: (Float) -> Unit,
    onMusicChange: (Float) -> Unit,
    onGraphicsChange: (GraphicsQuality) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onShowFpsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(strings.settings, style = MaterialTheme.typography.headlineMedium, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SliderSettingRow(strings.sfxVolume, settings.sfxVolume, onSfxChange)
                SliderSettingRow(strings.musicVolume, settings.musicVolume, onMusicChange)
                SliderSettingRow(
                    label = "${strings.joystickSensitivity} (${"%.1f".format(settings.joystickSensitivity)}x)",
                    value = (settings.joystickSensitivity - 0.6f) / 0.9f,
                    onChange = { onSensitivityChange(0.6f + it * 0.9f) }
                )

                Text(strings.graphicsQuality, style = MaterialTheme.typography.labelLarge, color = Color.White)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = settings.graphicsQuality == q
                        val lbl = when (q) {
                            GraphicsQuality.LOW -> strings.gfxLow
                            GraphicsQuality.MEDIUM -> strings.gfxMedium
                            GraphicsQuality.HIGH -> strings.gfxHigh
                        }
                        Surface(
                            onClick = { onGraphicsChange(q) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) TacticalOrange else TacticalBgDeep,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                        }
                    }
                }

                Text(strings.language, style = MaterialTheme.typography.labelLarge, color = Color.White)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val active = settings.languageCode == lang.code
                        Surface(
                            onClick = { onLanguageChange(lang) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) DeltaEmerald else TacticalBgDeep,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lang.label, style = MaterialTheme.typography.labelLarge, color = if (active) TacticalBgDeep else Color.White)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.showFps, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Switch(
                        checked = settings.showFps,
                        onCheckedChange = onShowFpsChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeltaEmerald)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = TacticalOrange, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun SliderSettingRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = DeltaEmerald)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = TacticalOrange, activeTrackColor = TacticalOrange)
        )
    }
}
