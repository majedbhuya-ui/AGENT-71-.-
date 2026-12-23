package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.i18n.AppLanguage
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalBg
import com.example.ui.theme.TacticalBgDeep
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalSurface

@Composable
fun AdminPanelScreen(
    usersState: UiState<List<UserProfile>>,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenRoomsConsole: () -> Unit,
    onUpdateUser: (
        targetUid: String,
        newName: String?,
        coins: Long?,
        gems: Long?,
        rankPoints: Long?,
        level: Long?,
        banned: Boolean?,
        unlockAll: Boolean
    ) -> Unit,
    onDeleteUser: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var query by remember { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var deleteTarget by remember { mutableStateOf<UserProfile?>(null) }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = TacticalBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF281C04))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RewardGold)
                }
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = RewardGold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "অ্যাডমিন কন্ট্রোল সেন্টার" else "ADMIN CONTROL CENTER",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = RewardGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = GameCatalog.ADMIN_EMAIL,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDE68A),
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onOpenRoomsConsole,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("admin_open_rooms_button")
                ) {
                    Icon(Icons.Filled.Wifi, null, tint = ArmorCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "রুম" else "Rooms", color = ArmorCyan, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (usersState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RewardGold)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(usersState.message, color = DangerCrimson)
                }
                is UiState.Success -> {
                    val allUsers = usersState.data
                    val filtered = remember(allUsers, query) {
                        val q = query.trim().lowercase()
                        if (q.isEmpty()) allUsers else allUsers.filter { u ->
                            u.displayName.lowercase().contains(q) ||
                                u.displayUid.lowercase().contains(q) ||
                                u.email.lowercase().contains(q) ||
                                u.userId.lowercase().contains(q)
                        }
                    }
                    val bannedCount = allUsers.count { it.banned }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminMetricCard(
                            label = if (isBn) "মোট প্লেয়ার" else "Players",
                            value = "${allUsers.size}",
                            color = ArmorCyan,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = if (isBn) "ব্যানড" else "Banned",
                            value = "$bannedCount",
                            color = DangerCrimson,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = if (isBn) "মোট কয়েন" else "Total Coins",
                            value = "${allUsers.sumOf { it.coins }}",
                            color = RewardGold,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = if (isBn) "মোট জেমস" else "Total Gems",
                            value = "${allUsers.sumOf { it.gems }}",
                            color = GemsCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(if (isBn) "নাম, UID বা ইমেইল খুঁজুন..." else "Search by name, UID or email...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RewardGold) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (u.banned) Color(0xFF2B1014) else TacticalSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (u.banned) DangerCrimson else TacticalBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlayerAvatarView(
                                        avatarData = u.avatarData,
                                        fallbackName = u.displayName,
                                        sizeDp = 44.dp,
                                        borderColor = if (u.banned) DangerCrimson else u.rankTier.color
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = u.displayName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (u.banned) {
                                                Surface(color = DangerCrimson, shape = RoundedCornerShape(6.dp)) {
                                                    Text(
                                                        "BANNED",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "UID: ${u.displayUid} • ${u.email}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("LVL ${u.level}", style = MaterialTheme.typography.labelSmall, color = DeltaEmerald)
                                            Text("${u.rankPoints} RP", style = MaterialTheme.typography.labelSmall, color = u.rankTier.color)
                                            Text("${u.coins}c", style = MaterialTheme.typography.labelSmall, color = RewardGold)
                                            Text("${u.gems}g", style = MaterialTheme.typography.labelSmall, color = GemsCyan)
                                        }
                                    }
                                    IconButton(
                                        onClick = { editingUser = u },
                                        modifier = Modifier.testTag("admin_edit_${u.displayUid}")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit user", tint = RewardGold)
                                    }
                                    IconButton(
                                        onClick = { deleteTarget = u },
                                        modifier = Modifier.testTag("admin_delete_${u.displayUid}")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete user", tint = DangerCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        AdminEditUserDialog(
            user = target,
            isBn = isBn,
            onDismiss = { editingUser = null },
            onSave = { name, coins, gems, rp, level, banned, unlockAll ->
                val uid = target.userId.ifBlank { target.id }
                onUpdateUser(uid, name, coins, gems, rp, level, banned, unlockAll)
                editingUser = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = TacticalSurface,
            title = { Text(if (isBn) "অ্যাকাউন্ট মুছবেন?" else "Delete Player Account?", color = DangerCrimson) },
            text = {
                Text(
                    if (isBn) "${target.displayName} (${target.displayUid}) এর ডাটা ক্লাউড থেকে মুছে যাবে।"
                    else "Remove ${target.displayName} (UID: ${target.displayUid}) from Firestore?",
                    color = Color.White
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(target.userId.ifBlank { target.id })
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_confirm_delete_button")
                ) {
                    Text(if (isBn) "মুছুন" else "DELETE")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TacticalSurface,
        modifier = modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun AdminEditUserDialog(
    user: UserProfile,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?, Long?, Long?, Long?, Long?, Boolean?, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(user.displayName) }
    var coinsText by remember { mutableStateOf(user.coins.toString()) }
    var gemsText by remember { mutableStateOf(user.gems.toString()) }
    var rpText by remember { mutableStateOf(user.rankPoints.toString()) }
    var levelText by remember { mutableStateOf(user.level.toString()) }
    var banned by remember { mutableStateOf(user.banned) }
    var unlockAll by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = {
            Column {
                Text(if (isBn) "প্লেয়ার এডিট করুন" else "Edit Player", color = RewardGold)
                Text("UID: ${user.displayUid} • ${user.email}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text(if (isBn) "নাম (৭ দিনের লক বাইপাস)" else "Display Name (Admin bypasses 7d lock)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = coinsText,
                        onValueChange = { coinsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gemsText,
                        onValueChange = { gemsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Gems") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { coinsText = ((coinsText.toLongOrNull() ?: 0L) + 1000L).toString() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.MonetizationOn, null, tint = RewardGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("+1K", color = RewardGold)
                    }
                    OutlinedButton(
                        onClick = { gemsText = ((gemsText.toLongOrNull() ?: 0L) + 200L).toString() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        GemDiamondIcon(size = 14.dp)
                        Spacer(Modifier.width(3.dp))
                        Text("+200", color = GemsCyan)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rpText,
                        onValueChange = { rpText = it.filter { c -> c.isDigit() } },
                        label = { Text("Rank RP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = levelText,
                        onValueChange = { levelText = it.filter { c -> c.isDigit() } },
                        label = { Text("Level") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.LockOpen, null, tint = DeltaEmerald, modifier = Modifier.size(18.dp))
                        Text(if (isBn) "সব আইটেম আনলক" else "Unlock All Items", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = unlockAll, onCheckedChange = { unlockAll = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Block, null, tint = DangerCrimson, modifier = Modifier.size(18.dp))
                        Text(if (isBn) "অ্যাকাউন্ট ব্যান" else "Ban Account", color = DangerCrimson, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = banned, onCheckedChange = { banned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim().takeIf { it.length >= 2 && it != user.displayName },
                        coinsText.toLongOrNull(),
                        gemsText.toLongOrNull(),
                        rpText.toLongOrNull(),
                        levelText.toLongOrNull(),
                        banned,
                        unlockAll
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                modifier = Modifier.testTag("admin_save_user_button")
            ) {
                Text(if (isBn) "সেভ করুন" else "SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel", color = Color.White)
            }
        }
    )
}
