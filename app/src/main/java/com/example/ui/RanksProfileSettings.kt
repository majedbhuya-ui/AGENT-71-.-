package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AvatarHelper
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
import kotlinx.coroutines.launch

@Composable
fun RanksTab(
    state: UiState<List<LeaderboardEntry>>,
    currentUserId: String,
    language: AppLanguage = AppLanguage.EN
) {
    val strings = LocalStrings.current
    val isBn = language == AppLanguage.BN
    var sortBy by remember { mutableStateOf(LeaderboardSort.RANK) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(strings.leaderboard, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                LeaderboardSort.RANK to if (isBn) "র‍্যাংক RP" else "RP",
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
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) TacticalBgDeep else Color.White)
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
                        LeaderboardSort.RANK -> state.data.sortedWith(compareByDescending<LeaderboardEntry> { it.rankPoints }.thenByDescending { it.wins })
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
                            val tier = GameCatalog.rankTierFor(entry.rankPoints)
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
                                        modifier = Modifier.size(32.dp).background(medalColor.copy(alpha = 0.22f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "#${index + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (index < 3) medalColor else Color.White
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    PlayerAvatarView(
                                        avatarData = entry.avatarData,
                                        fallbackName = entry.displayName,
                                        sizeDp = 38.dp,
                                        borderColor = tier.color
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            entry.displayName + if (isMe) " (YOU)" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "UID: ${entry.shortUid.ifBlank { GameCatalog.shortUidFrom(entry.userId) }} • ${if (isBn) tier.nameBn else tier.nameEn} • ${strings.levelShort} ${entry.level}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    val metricValue = when (sortBy) {
                                        LeaderboardSort.RANK -> "${entry.rankPoints}"
                                        LeaderboardSort.WINS -> "${entry.wins}"
                                        LeaderboardSort.KILLS -> "${entry.kills}"
                                        LeaderboardSort.LEVEL -> "L${entry.level}"
                                    }
                                    Text(
                                        metricValue,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                        color = when (sortBy) {
                                            LeaderboardSort.RANK -> tier.color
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
    language: AppLanguage = AppLanguage.EN,
    isOfflineMode: Boolean = false,
    onSaveName: (String) -> Unit,
    onUpdateAvatar: (String) -> Unit,
    onOpenAdmin: () -> Unit = {},
    onToast: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var isEncodingPhoto by remember { mutableStateOf(false) }

    val cooldownMs = profile.remainingNameCooldownMs()
    val isNameLocked = cooldownMs > 0L && !isVerifiedAdmin
    val cooldownDays = (cooldownMs / 86_400_000L).toInt()
    val cooldownHours = ((cooldownMs % 86_400_000L) / 3_600_000L).toInt()

    // Zero-permission Android Photo Picker (Google Play compliant — no READ_MEDIA_IMAGES!)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingPhoto = true
            scope.launch {
                AvatarHelper.encodeGalleryUri(context, uri)
                    .onSuccess { b64 ->
                        onUpdateAvatar(b64)
                    }
                    .onFailure { err ->
                        onToast(err.localizedMessage ?: "Failed to load image")
                    }
                isEncodingPhoto = false
            }
        }
    }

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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Gallery-editable profile Avatar
                        Box(contentAlignment = Alignment.BottomEnd) {
                            PlayerAvatarView(
                                avatarData = profile.avatarData,
                                fallbackName = profile.displayName,
                                sizeDp = 72.dp,
                                borderColor = profile.rankTier.color
                            )
                            Surface(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = CircleShape,
                                color = TacticalOrange,
                                modifier = Modifier
                                    .size(30.dp)
                                    .border(2.dp, TacticalSurface, CircleShape)
                                    .testTag("profile_pick_avatar_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isEncodingPhoto) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            Icons.Filled.PhotoCamera,
                                            contentDescription = if (isBn) "গ্যালারি থেকে ছবি নিন" else "Change avatar from gallery",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(profile.displayName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                if (isVerifiedAdmin) {
                                    Surface(
                                        onClick = onOpenAdmin,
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
                            Spacer(Modifier.height(2.dp))
                            // Copyable UID chip
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(profile.displayUid))
                                    onToast(if (isBn) "UID কপি হয়েছে: ${profile.displayUid}" else "UID copied: ${profile.displayUid}")
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = TacticalBgDeep,
                                modifier = Modifier.border(1.dp, ArmorCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).testTag("profile_copy_uid_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "UID: ${profile.displayUid}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = ArmorCyan
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UID", tint = ArmorCyan, modifier = Modifier.size(13.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isOfflineMode) {
                                    if (isBn) "অফলাইন প্রোফাইল" else "Offline Profile"
                                } else {
                                    profile.email.ifBlank { "Gmail Account" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isOfflineMode) RewardGold.copy(alpha = 0.14f) else DeltaEmerald.copy(alpha = 0.15f),
                                modifier = Modifier.border(
                                    1.dp,
                                    if (isOfflineMode) RewardGold.copy(alpha = 0.5f) else DeltaEmerald.copy(alpha = 0.55f),
                                    RoundedCornerShape(6.dp)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isOfflineMode) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = if (isOfflineMode) RewardGold else DeltaEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (isOfflineMode) {
                                            if (isBn) "শুধু এই ফোনে সেভ • ডিলিট করলে মুছে যাবে"
                                            else "Local save only • Not backed up"
                                        } else {
                                            if (isBn) "Gmail ক্লাউডে সেভ • ডিলিট করলেও ফিরে পাবেন"
                                            else "Gmail Cloud Save • Safe after reinstall"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOfflineMode) RewardGold else DeltaEmerald
                                    )
                                }
                            }
                        }

                        RankTierBadge(profile.rankTier, profile.rankPoints, isBn)
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7), contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.PhotoCamera, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "গ্যালারি থেকে প্রোফাইল ছবি বদলান" else "Change Avatar from Gallery")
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
                            enabled = !isNameLocked,
                            label = { Text(if (isBn) "নাম (৭ দিনে ১ বার পরিবর্তন)" else "Display Name (Once every 7 days)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("profile_name_input")
                        )
                        Button(
                            onClick = { onSaveName(nameInput) },
                            enabled = !isNameLocked && nameInput.trim().length >= 2 && nameInput.trim() != profile.displayName,
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(54.dp).testTag("profile_save_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = strings.saveName)
                        }
                    }

                    if (isNameLocked) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Schedule, null, tint = RewardGold, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (isBn) "আবার নাম পরিবর্তন করতে পারবেন $cooldownDays দিন $cooldownHours ঘণ্টা পর।"
                                else "Next name change available in ${cooldownDays}d ${cooldownHours}h.",
                                style = MaterialTheme.typography.labelSmall,
                                color = RewardGold
                            )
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
                                        "#${rec.rank}/20  •  BR RANK",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (rec.rank == 1L) RewardGold else Color.White
                                    )
                                    Text(
                                        "${rec.kills} ${strings.statsKills}  •  ${rec.damage} ${strings.statsDamage}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${if (rec.rpDelta >= 0) "+" else ""}${rec.rpDelta} RP", style = MaterialTheme.typography.labelMedium, color = if (rec.rpDelta >= 0) DeltaEmerald else DangerCrimson)
                                    Text("+${rec.coinsEarned}c", style = MaterialTheme.typography.labelMedium, color = RewardGold)
                                    if (rec.gemsEarned > 0L) {
                                        Text("+${rec.gemsEarned}g", style = MaterialTheme.typography.labelMedium, color = GemsCyan)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            if (isOfflineMode) {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("offline_to_gmail_signin_button")
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isBn) "Gmail দিয়ে সাইন আপ / লগইন স্ক্রিনে যান" else "Go to Gmail Sign-Up / Login",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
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
