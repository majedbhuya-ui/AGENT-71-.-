package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.signOutUser
import com.example.game.SoundEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalBg
import com.example.ui.theme.TacticalBgDeep
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

internal data class NavTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun MainMenuScreen(
    viewModel: AgentViewModel,
    mpViewModel: MultiplayerViewModel,
    soundEngine: SoundEngine
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val liveRoomPlayers by mpViewModel.activeRoomPlayers.collectAsStateWithLifecycle()

    val currentLang = if (settings.languageCode == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN
    val isBn = currentLang == AppLanguage.BN

    var activeTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var inMatch by remember { mutableStateOf(false) }
    var inMultiplayer by remember { mutableStateOf(false) }
    var inAdmin by remember { mutableStateOf(false) }
    var activeOnlineRoom by remember { mutableStateOf<com.example.data.MatchRoom?>(null) }
    var initialOnlineRoster by remember { mutableStateOf<List<com.example.data.RoomPlayerState>>(emptyList()) }
    var matchNonce by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(settings.sfxVolume, settings.musicVolume) {
        soundEngine.sfxVolume = settings.sfxVolume
        soundEngine.musicVolume = settings.musicVolume
    }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data
    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val isVerifiedAdmin = currentUser?.isEmailVerified == true &&
        currentUser.email.equals(GameCatalog.ADMIN_EMAIL, ignoreCase = true)

    // Block suspended non-admin accounts cleanly
    if (profile != null && profile.banned && !isVerifiedAdmin) {
        Box(
            modifier = Modifier.fillMaxSize().background(TacticalBgDeep).padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TacticalSurface,
                modifier = Modifier.border(2.dp, DangerCrimson, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(48.dp))
                    Text(
                        text = if (isBn) "অ্যাকাউন্ট স্থগিত করা হয়েছে" else "Account Suspended",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = DangerCrimson
                    )
                    Text(
                        text = if (isBn) "এই অ্যাকাউন্টটি অ্যাডমিন দ্বারা স্থগিত করা হয়েছে। সহায়তার জন্য অ্যাডমিনের সাথে যোগাযোগ করুন।"
                        else "This account has been suspended by an administrator.",
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { signOutUser(credentialManager, scope) },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }
        return
    }

    if (inMatch && profile != null) {
        val onlineRoom = activeOnlineRoom
        androidx.compose.runtime.key(matchNonce) {
            GameScreen(
                mode = onlineRoom?.parsedMode ?: GameMode.SOLO,
                playerName = profile.displayName,
                playerSkinId = profile.selectedSkin,
                playerOutfitId = profile.selectedOutfit,
                playerEmoteId = profile.selectedEmote,
                playerWeaponSkinId = profile.selectedWeaponSkin,
                settings = settings,
                soundEngine = soundEngine,
                syncStatus = syncStatus,
                onlineRoom = onlineRoom,
                onlinePlayers = if (onlineRoom != null) liveRoomPlayers.ifEmpty { initialOnlineRoster } else emptyList(),
                myUid = viewModel.currentUserId,
                multiplayerRepo = if (onlineRoom != null) mpViewModel.repository else null,
                onMatchFinished = { result -> viewModel.recordMatchResult(result) },
                onExitToLobby = {
                    viewModel.resetSyncStatus()
                    if (onlineRoom != null) {
                        mpViewModel.clearActiveRoom()
                        activeOnlineRoom = null
                        initialOnlineRoster = emptyList()
                    }
                    inMatch = false
                },
                onPlayAgain = {
                    viewModel.resetSyncStatus()
                    if (onlineRoom != null) {
                        mpViewModel.clearActiveRoom()
                        activeOnlineRoom = null
                        initialOnlineRoster = emptyList()
                        inMatch = false
                        inMultiplayer = true
                    } else {
                        matchNonce++
                    }
                }
            )
        }
        return
    }

    if (inAdmin && isVerifiedAdmin) {
        AdminPanelScreen(
            usersState = allUsersState,
            language = currentLang,
            onBack = { inAdmin = false },
            onOpenRoomsConsole = {
                inAdmin = false
                inMultiplayer = true
            },
            onUpdateUser = { uid, name, coins, gems, rp, level, banned, unlockAll ->
                viewModel.adminUpdateUser(uid, name, coins, gems, rp, level, banned, unlockAll)
            },
            onDeleteUser = { uid -> viewModel.adminDeleteUser(uid) }
        )
        return
    }

    if (inMultiplayer && profile != null) {
        MultiplayerScreen(
            mpViewModel = mpViewModel,
            profile = profile,
            onBack = { inMultiplayer = false },
            onLaunchOnlineMatch = { room, roster ->
                viewModel.resetSyncStatus()
                activeOnlineRoom = room
                initialOnlineRoster = roster
                matchNonce++
                inMultiplayer = false
                inMatch = true
            }
        )
        return
    }

    val navItems = listOf(
        NavTabItem(if (isBn) "লবি" else "Lobby", Icons.Filled.Home, Icons.Outlined.Home, "nav_lobby"),
        NavTabItem(if (isBn) "ভল্ট" else "Vault", Icons.Filled.Checkroom, Icons.Outlined.Checkroom, "nav_vault"),
        NavTabItem(if (isBn) "স্টোর" else "Store", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_store"),
        NavTabItem(if (isBn) "মিশন" else "Tasks", Icons.Filled.Assignment, Icons.Outlined.Assignment, "nav_missions"),
        NavTabItem(if (isBn) "র‍্যাংক" else "Ranks", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_ranks"),
        NavTabItem(if (isBn) "প্রোফাইল" else "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(TacticalBg)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = TacticalBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                LobbyTopBar(
                    profile = profile,
                    language = currentLang,
                    isVerifiedAdmin = isVerifiedAdmin,
                    onToggleLanguage = {
                        soundEngine.playUiClick()
                        viewModel.setLanguage(if (currentLang == AppLanguage.EN) "bn" else "en")
                    },
                    onOpenSettings = {
                        soundEngine.playUiClick()
                        showSettings = true
                    },
                    onOpenProfile = {
                        soundEngine.playUiClick()
                        activeTab = 5
                    },
                    onOpenAdmin = {
                        soundEngine.playUiClick()
                        inAdmin = true
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = TacticalBgDeep,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEachIndexed { idx, item ->
                            NavigationBarItem(
                                selected = activeTab == idx,
                                onClick = { soundEngine.playUiClick(); activeTab = idx },
                                icon = { Icon(if (activeTab == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RewardGold,
                                    selectedTextColor = RewardGold,
                                    indicatorColor = RewardGold.copy(alpha = 0.16f),
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (useRail) {
                    NavigationRail(
                        containerColor = TacticalBgDeep,
                        modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEachIndexed { idx, item ->
                            NavigationRailItem(
                                selected = activeTab == idx,
                                onClick = { soundEngine.playUiClick(); activeTab = idx },
                                icon = { Icon(if (activeTab == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RewardGold,
                                    selectedTextColor = RewardGold,
                                    indicatorColor = RewardGold.copy(alpha = 0.18f),
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val pState = profileState) {
                        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TacticalOrange)
                        }
                        is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(pState.message, color = MaterialTheme.colorScheme.error)
                        }
                        is UiState.Success -> {
                            val p = pState.data
                            when (activeTab) {
                                0 -> LobbyHomeTab(
                                    profile = p,
                                    language = currentLang,
                                    isVerifiedAdmin = isVerifiedAdmin,
                                    onPlayClicked = {
                                        soundEngine.playUiClick()
                                        viewModel.resetSyncStatus()
                                        matchNonce++
                                        inMatch = true
                                    },
                                    onOpenVault = { soundEngine.playUiClick(); activeTab = 1 },
                                    onOpenStore = { soundEngine.playUiClick(); activeTab = 2 },
                                    onOpenMissions = { soundEngine.playUiClick(); activeTab = 3 },
                                    onOpenMultiplayer = { soundEngine.playUiClick(); inMultiplayer = true },
                                    onOpenAdmin = { soundEngine.playUiClick(); inAdmin = true }
                                )
                                1 -> VaultTab(
                                    profile = p,
                                    language = currentLang,
                                    onEquipSkin = { soundEngine.playUiClick(); viewModel.equipSkin(it) },
                                    onEquipOutfit = { soundEngine.playUiClick(); viewModel.equipOutfit(it) },
                                    onEquipEmote = { soundEngine.playUiClick(); viewModel.equipEmote(it) },
                                    onEquipWeaponSkin = { soundEngine.playUiClick(); viewModel.equipWeaponSkin(it) }
                                )
                                2 -> StoreTab(
                                    profile = p,
                                    language = currentLang,
                                    onBuyCharacter = { soundEngine.playLoot(); viewModel.buyAgentSkin(it) },
                                    onBuyOutfit = { soundEngine.playLoot(); viewModel.buyOutfit(it) },
                                    onBuyEmote = { soundEngine.playLoot(); viewModel.buyEmote(it) },
                                    onBuyWeaponSkin = { soundEngine.playLoot(); viewModel.buyWeaponSkin(it) },
                                    onEquipCharacter = { soundEngine.playUiClick(); viewModel.equipSkin(it) },
                                    onEquipOutfit = { soundEngine.playUiClick(); viewModel.equipOutfit(it) },
                                    onEquipEmote = { soundEngine.playUiClick(); viewModel.equipEmote(it) },
                                    onEquipWeaponSkin = { soundEngine.playUiClick(); viewModel.equipWeaponSkin(it) }
                                )
                                3 -> MissionsTab(
                                    profile = p,
                                    todayKey = viewModel.todayKey,
                                    language = currentLang,
                                    onClaimMission = { soundEngine.playLoot(); viewModel.claimMission(it) }
                                )
                                4 -> RanksTab(
                                    state = leaderboardState,
                                    currentUserId = viewModel.currentUserId,
                                    language = currentLang
                                )
                                5 -> ProfileTab(
                                    profile = p,
                                    historyState = historyState,
                                    isVerifiedAdmin = isVerifiedAdmin,
                                    language = currentLang,
                                    onSaveName = { viewModel.updateDisplayName(it) },
                                    onUpdateAvatar = { viewModel.updateAvatar(it) },
                                    onOpenAdmin = { inAdmin = true },
                                    onToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    onSignOut = {
                                        soundEngine.playUiClick()
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onSfxChange = viewModel::setSfxVolume,
            onMusicChange = viewModel::setMusicVolume,
            onGraphicsChange = viewModel::setGraphicsQuality,
            onSensitivityChange = viewModel::setJoystickSensitivity,
            onLanguageChange = { viewModel.setLanguage(it.code) },
            onShowFpsChange = viewModel::setShowFps,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
internal fun LobbyTopBar(
    profile: UserProfile?,
    language: AppLanguage,
    isVerifiedAdmin: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAdmin: () -> Unit = {}
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TacticalBgDeep)
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Avatar + Name + UID + Level chip
        Surface(
            onClick = onOpenProfile,
            shape = RoundedCornerShape(24.dp),
            color = TacticalSurface,
            modifier = Modifier.border(1.dp, TacticalBorder, RoundedCornerShape(24.dp)).testTag("topbar_profile_chip")
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerAvatarView(
                    avatarData = profile?.avatarData ?: "",
                    fallbackName = profile?.displayName ?: "A",
                    sizeDp = 34.dp,
                    borderColor = profile?.rankTier?.color ?: RewardGold
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = profile?.displayName ?: "PLAYER 71",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(color = TacticalOrange, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "L${profile?.level ?: 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "UID: ${profile?.displayUid ?: "71000001"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        }

        // Right currencies + controls
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            // Coins pill (for Characters & Guns)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF3A2900),
                modifier = Modifier.border(1.dp, RewardGold.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = RewardGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${profile?.coins ?: 0}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = RewardGold
                    )
                }
            }

            // Gems pill (for Outfits & Emotes)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF082F49),
                modifier = Modifier.border(1.dp, GemsCyan.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GemDiamondIcon(size = 15.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${profile?.gems ?: 0}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = GemsCyan
                    )
                }
            }

            if (isVerifiedAdmin) {
                IconButton(onClick = onOpenAdmin, modifier = Modifier.testTag("topbar_admin_button")) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin Panel", tint = RewardGold)
                }
            }

            IconButton(onClick = onToggleLanguage, modifier = Modifier.testTag("topbar_language_toggle")) {
                Icon(Icons.Filled.Language, contentDescription = if (language == AppLanguage.EN) "বাংলা" else "EN", tint = DeltaEmerald)
            }

            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("topbar_settings_button")) {
                Icon(Icons.Filled.Settings, contentDescription = strings.settings, tint = Color.White)
            }
        }
    }
}
