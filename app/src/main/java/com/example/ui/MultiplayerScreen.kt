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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartToy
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.MatchRoom
import com.example.data.RoomPlayerState
import com.example.data.RoomStatus
import com.example.data.UserProfile
import com.example.i18n.LocalStrings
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
fun MultiplayerScreen(
    mpViewModel: MultiplayerViewModel,
    profile: UserProfile,
    onBack: () -> Unit,
    onLaunchOnlineMatch: (MatchRoom, List<RoomPlayerState>) -> Unit
) {
    val strings = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val publicRooms by mpViewModel.publicRooms.collectAsStateWithLifecycle()
    val myRooms by mpViewModel.myRooms.collectAsStateWithLifecycle()
    val adminAllRooms by mpViewModel.adminAllRooms.collectAsStateWithLifecycle()
    val activeRoom by mpViewModel.activeRoom.collectAsStateWithLifecycle()
    val activePlayers by mpViewModel.activeRoomPlayers.collectAsStateWithLifecycle()
    val activeRoomId by mpViewModel.activeRoomId.collectAsStateWithLifecycle()
    val isBusy by mpViewModel.isBusy.collectAsStateWithLifecycle()
    val statusMsg by mpViewModel.statusMessage.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var joinCodeInput by remember { mutableStateOf("") }
    var launchedRoomId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMsg) {
        statusMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mpViewModel.clearMessage()
        }
    }

    // Automatically launch live match when host starts the room
    LaunchedEffect(activeRoom?.status, activeRoom?.id) {
        val room = activeRoom
        if (room != null && room.parsedStatus == RoomStatus.PLAYING && launchedRoomId != room.id) {
            launchedRoomId = room.id
            onLaunchOnlineMatch(room, activePlayers)
        }
    }

    BackHandler {
        if (activeRoomId != null) mpViewModel.clearActiveRoom() else onBack()
    }

    Scaffold(
        containerColor = TacticalBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TacticalBgDeep)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (activeRoomId != null) mpViewModel.clearActiveRoom() else onBack() },
                    modifier = Modifier.testTag("mp_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = ArmorCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (activeRoom != null) "${strings.mpOnlineTag}: ${activeRoom?.roomCode}" else strings.mpTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = strings.mpSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArmorCyan.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (mpViewModel.isVerifiedAdmin) {
                    Surface(
                        color = RewardGold.copy(alpha = 0.18f),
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
        }
    ) { padding ->
        val room = activeRoom
        if (room != null && activeRoomId != null) {
            RoomWaitingLounge(
                modifier = Modifier.fillMaxSize().padding(padding),
                room = room,
                players = activePlayers,
                myUid = mpViewModel.currentUserId,
                isBusy = isBusy,
                onCopyCode = {
                    clipboard.setText(AnnotatedString(room.roomCode))
                    scope.launch { snackbarHostState.showSnackbar(strings.mpCodeCopied) }
                },
                onToggleReady = { ready -> mpViewModel.setReady(ready) },
                onUpdateOptions = { m, f, p -> mpViewModel.updateOptions(m, f, p) },
                onStartMatch = { mpViewModel.startMatch() },
                onLeaveRoom = { mpViewModel.leaveActiveRoom() }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Create & Join Friend Room Action Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TacticalSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ArmorCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { showCreateDialog = true },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mp_create_room_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.mpCreateRoom, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = joinCodeInput,
                                    onValueChange = { raw ->
                                        joinCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                    },
                                    label = { Text(strings.mpRoomCodeHint) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("mp_join_code_input")
                                )
                                Button(
                                    onClick = {
                                        mpViewModel.joinRoomByCode(joinCodeInput, profile)
                                    },
                                    enabled = !isBusy && joinCodeInput.length == 6,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ArmorCyan, contentColor = Color(0xFF06131E)),
                                    modifier = Modifier.height(54.dp).testTag("mp_join_code_button")
                                ) {
                                    Text(strings.mpJoinBtn, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }

                // My Active Rooms
                if (myRooms.isNotEmpty()) {
                    item {
                        Text(strings.mpMyRooms, style = MaterialTheme.typography.titleSmall, color = DeltaEmerald)
                    }
                    items(myRooms, key = { "my_${it.id}" }) { r ->
                        RoomListCard(
                            room = r,
                            isBusy = isBusy,
                            showDelete = mpViewModel.isVerifiedAdmin,
                            onJoin = { mpViewModel.selectRoom(r.id) },
                            onDelete = { mpViewModel.deleteRoomAsAdmin(r.id) }
                        )
                    }
                }

                // Open Public Rooms
                item {
                    Text(strings.mpPublicRooms, style = MaterialTheme.typography.titleSmall, color = ArmorCyan)
                }
                if (publicRooms.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TacticalSurface.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = strings.mpNoPublicRooms,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(publicRooms, key = { "pub_${it.id}" }) { r ->
                        RoomListCard(
                            room = r,
                            isBusy = isBusy,
                            showDelete = mpViewModel.isVerifiedAdmin,
                            onJoin = { mpViewModel.joinRoomByCode(r.roomCode, profile) },
                            onDelete = { mpViewModel.deleteRoomAsAdmin(r.id) }
                        )
                    }
                }

                // Admin Room Console — strictly visible ONLY to verified majedbhuya@gmail.com
                if (mpViewModel.isVerifiedAdmin) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF281F06),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, RewardGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.AdminPanelSettings, null, tint = RewardGold, modifier = Modifier.size(18.dp))
                                    Text(strings.mpAdminConsole, style = MaterialTheme.typography.titleSmall, color = RewardGold)
                                }
                                Text(strings.mpAdminBadge, style = MaterialTheme.typography.labelSmall, color = RewardGold.copy(alpha = 0.85f))
                            }
                        }
                    }
                    if (adminAllRooms.isEmpty()) {
                        item {
                            Text(strings.mpNoRoomsFound, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(adminAllRooms, key = { "adm_${it.id}" }) { r ->
                            RoomListCard(
                                room = r,
                                isBusy = isBusy,
                                showDelete = true,
                                onJoin = { mpViewModel.selectRoom(r.id) },
                                onDelete = { mpViewModel.deleteRoomAsAdmin(r.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            defaultMode = enumValues<GameMode>().firstOrNull { it.name == profile.preferredMode } ?: GameMode.SOLO,
            onDismiss = { showCreateDialog = false },
            onConfirm = { mode, privateRoom, fillBots, maxPlayers ->
                showCreateDialog = false
                mpViewModel.createRoom(profile, mode, privateRoom, fillBots, maxPlayers)
            }
        )
    }
}

@Composable
private fun RoomWaitingLounge(
    modifier: Modifier,
    room: MatchRoom,
    players: List<RoomPlayerState>,
    myUid: String,
    isBusy: Boolean,
    onCopyCode: () -> Unit,
    onToggleReady: (Boolean) -> Unit,
    onUpdateOptions: (GameMode, Boolean, Boolean) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val strings = LocalStrings.current
    val isHost = room.hostId == myUid
    val myState = players.firstOrNull { it.playerId == myUid }
    val amReady = myState?.ready == true

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Big shareable Room Code banner
        item {
            Surface(
                onClick = onCopyCode,
                shape = RoundedCornerShape(20.dp),
                color = TacticalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, ArmorCyan, RoundedCornerShape(20.dp))
                    .testTag("mp_copy_code_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            if (room.privateRoom) Icons.Filled.Lock else Icons.Filled.Public,
                            contentDescription = null,
                            tint = if (room.privateRoom) RewardGold else DeltaEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (room.privateRoom) strings.mpPrivateRoom else strings.mpPublicRoom,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (room.privateRoom) RewardGold else DeltaEmerald
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = room.roomCode,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = MonoFontFamily,
                                letterSpacing = 6.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Icon(Icons.Filled.ContentCopy, contentDescription = strings.mpCopyCode, tint = ArmorCyan)
                    }
                    Text(strings.mpCopyCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InfoPill(room.mode, TacticalOrange)
                        InfoPill("${room.playerCount}/${room.maxPlayers} ${strings.mpPlayers}", ArmorCyan)
                        if (room.fillBots) InfoPill("[BOT] ON", DeltaEmerald)
                    }
                }
            }
        }

        // Host options toggle card
        if (isHost && room.parsedStatus == RoomStatus.WAITING) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TacticalSurface,
                    modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.SmartToy, null, tint = DeltaEmerald, modifier = Modifier.size(18.dp))
                                Text(strings.mpFillBots, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            }
                            Switch(
                                checked = room.fillBots,
                                onCheckedChange = { onUpdateOptions(room.parsedMode, it, room.privateRoom) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Lock, null, tint = RewardGold, modifier = Modifier.size(18.dp))
                                Text(strings.mpPrivateRoom, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            }
                            Switch(
                                checked = room.privateRoom,
                                onCheckedChange = { onUpdateOptions(room.parsedMode, room.fillBots, it) }
                            )
                        }
                    }
                }
            }
        }

        // Live Roster
        item {
            Text("${strings.mpPlayers} (${players.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
        }
        items(players, key = { it.playerId }) { p ->
            val skin = GameCatalog.skinById(p.skinId)
            val isRoomHost = p.playerId == room.hostId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TacticalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (p.ready) DeltaEmerald.copy(alpha = 0.7f) else TacticalBorder,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(skin.bodyColor)
                            .border(2.dp, skin.visorColor, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(p.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            if (isRoomHost) InfoPill(strings.mpHostTag, RewardGold)
                        }
                        Text("TEAM ${p.teamId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (p.ready) {
                            Icon(Icons.Filled.CheckCircle, null, tint = DeltaEmerald, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = if (p.ready) strings.mpReady else strings.mpWaiting,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (p.ready) DeltaEmerald else RewardGold
                        )
                    }
                }
            }
        }

        // Primary action button (Start for host / Ready toggle for guest)
        item {
            Spacer(Modifier.height(6.dp))
            if (isHost) {
                Button(
                    onClick = onStartMatch,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("mp_start_match_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.mpStartMatch, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            } else {
                Button(
                    onClick = { onToggleReady(!amReady) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (amReady) Color(0xFF334155) else DeltaEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("mp_ready_button")
                ) {
                    Text(
                        text = if (amReady) strings.mpNotReady else strings.mpReady,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLeaveRoom,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mp_leave_room_button")
            ) {
                Text(strings.mpLeaveRoom, color = DangerCrimson)
            }
        }
    }
}

@Composable
private fun RoomListCard(
    room: MatchRoom,
    isBusy: Boolean,
    showDelete: Boolean,
    onJoin: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        onClick = onJoin,
        enabled = !isBusy,
        shape = RoundedCornerShape(14.dp),
        color = TacticalSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (room.privateRoom) RewardGold.copy(alpha = 0.45f) else TacticalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (room.privateRoom) Icons.Filled.Lock else Icons.Filled.Groups,
                contentDescription = null,
                tint = if (room.privateRoom) RewardGold else ArmorCyan,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    InfoPill(room.mode, TacticalOrange)
                    if (room.parsedStatus == RoomStatus.PLAYING) {
                        InfoPill(strings.mpInMatchBadge, DeltaEmerald)
                    }
                }
                Text(
                    text = "${room.hostName} • ${room.playerCount}/${room.maxPlayers}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("mp_delete_room_${room.roomCode}")) {
                    Icon(Icons.Filled.Delete, contentDescription = strings.mpDeleteRoom, tint = DangerCrimson)
                }
            } else {
                Text(
                    text = strings.mpJoinBtn,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ArmorCyan
                )
            }
        }
    }
}

@Composable
private fun CreateRoomDialog(
    defaultMode: GameMode,
    onDismiss: () -> Unit,
    onConfirm: (GameMode, Boolean, Boolean, Int) -> Unit
) {
    val strings = LocalStrings.current
    var mode by remember { mutableStateOf(defaultMode) }
    var privateRoom by remember { mutableStateOf(true) }
    var fillBots by remember { mutableStateOf(true) }
    var maxPlayers by remember { mutableIntStateOf(20) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(strings.mpCreateRoom, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameMode.entries.forEach { m ->
                        val active = m == mode
                        Surface(
                            onClick = { mode = m },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) TacticalOrange else TacticalBgDeep,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(m.displayCode, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.mpPrivateRoom, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = privateRoom, onCheckedChange = { privateRoom = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.mpFillBots, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = fillBots, onCheckedChange = { fillBots = it })
                }
                Column {
                    Text("${strings.mpMaxPlayers}: $maxPlayers", color = ArmorCyan, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = maxPlayers.toFloat(),
                        onValueChange = { maxPlayers = it.toInt().coerceIn(2, 20) },
                        valueRange = 2f..20f
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(mode, privateRoom, fillBots, maxPlayers) },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                modifier = Modifier.testTag("mp_confirm_create_button")
            ) { Text(strings.mpCreateBtn) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@Composable
private fun InfoPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
