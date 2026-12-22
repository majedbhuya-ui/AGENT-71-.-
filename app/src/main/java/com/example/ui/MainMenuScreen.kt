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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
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

private data class NavTabItem(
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val liveRoomPlayers by mpViewModel.activeRoomPlayers.collectAsStateWithLifecycle()

    val currentLang = if (settings.languageCode == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN

    var activeTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var inMatch by remember { mutableStateOf(false) }
    var inMultiplayer by remember { mutableStateOf(false) }
    var activeOnlineRoom by remember { mutableStateOf<com.example.data.MatchRoom?>(null) }
    var initialOnlineRoster by remember { mutableStateOf<List<com.example.data.RoomPlayerState>>(emptyList()) }
    var matchNonce by remember { mutableIntStateOf(0) }
    var activeMode by remember { mutableStateOf(GameMode.SOLO) }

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
    LaunchedEffect(profile?.preferredMode) {
        profile?.preferredMode?.let { modeName ->
            activeMode = enumValues<GameMode>().firstOrNull { it.name == modeName } ?: GameMode.SOLO
        }
    }

    val currentUser = Firebase.auth.currentUser
    val isVerifiedAdmin = currentUser?.isEmailVerified == true &&
        currentUser.email.equals(GameCatalog.ADMIN_EMAIL, ignoreCase = true)

    if (inMatch && profile != null) {
        val onlineRoom = activeOnlineRoom
        androidx.compose.runtime.key(matchNonce) {
            GameScreen(
                mode = onlineRoom?.parsedMode ?: activeMode,
                playerName = profile.displayName,
                playerSkinId = profile.selectedSkin,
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
        NavTabItem(strings.navLobby, Icons.Filled.Home, Icons.Outlined.Home, "nav_lobby"),
        NavTabItem(strings.navArmory, Icons.Filled.Checkroom, Icons.Outlined.Checkroom, "nav_armory"),
        NavTabItem(strings.navMissions, Icons.Filled.Assignment, Icons.Outlined.Assignment, "nav_missions"),
        NavTabItem(strings.navRanks, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_ranks"),
        NavTabItem(strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(TacticalBg)) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = TacticalBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                MenuTopBar(
                    profile = profile,
                    language = currentLang,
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
                        activeTab = 4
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
                                onClick = {
                                    soundEngine.playUiClick()
                                    activeTab = idx
                                },
                                icon = {
                                    Icon(
                                        if (activeTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TacticalOrange,
                                    selectedTextColor = TacticalOrange,
                                    indicatorColor = TacticalOrange.copy(alpha = 0.16f),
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
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = TacticalBgDeep,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEachIndexed { idx, item ->
                            NavigationRailItem(
                                selected = activeTab == idx,
                                onClick = {
                                    soundEngine.playUiClick()
                                    activeTab = idx
                                },
                                icon = {
                                    Icon(
                                        if (activeTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TacticalOrange,
                                    selectedTextColor = TacticalOrange,
                                    indicatorColor = TacticalOrange.copy(alpha = 0.16f)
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
                                    selectedMode = activeMode,
                                    language = currentLang,
                                    onSelectMode = { mode ->
                                        soundEngine.playUiClick()
                                        activeMode = mode
                                        viewModel.selectMode(mode)
                                    },
                                    onPlayClicked = {
                                        soundEngine.playUiClick()
                                        viewModel.resetSyncStatus()
                                        matchNonce++
                                        inMatch = true
                                    },
                                    onOpenArmory = { activeTab = 1 },
                                    onOpenMultiplayer = {
                                        soundEngine.playUiClick()
                                        inMultiplayer = true
                                    }
                                )
                                1 -> ArmoryTab(
                                    profile = p,
                                    language = currentLang,
                                    onEquipSkin = { soundEngine.playUiClick(); viewModel.equipSkin(it) },
                                    onEquipWeaponSkin = { soundEngine.playUiClick(); viewModel.equipWeaponSkin(it) },
                                    onBuyAgentSkin = { soundEngine.playLoot(); viewModel.buyAgentSkin(it) },
                                    onBuyWeaponSkin = { soundEngine.playLoot(); viewModel.buyWeaponSkin(it) }
                                )
                                2 -> MissionsTab(
                                    profile = p,
                                    todayKey = viewModel.todayKey,
                                    language = currentLang,
                                    onClaimMission = { soundEngine.playLoot(); viewModel.claimMission(it) }
                                )
                                3 -> RanksTab(
                                    state = leaderboardState,
                                    currentUserId = viewModel.currentUserId
                                )
                                4 -> ProfileTab(
                                    profile = p,
                                    historyState = historyState,
                                    isVerifiedAdmin = isVerifiedAdmin,
                                    onSaveName = { viewModel.updateDisplayName(it) },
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
private fun MenuTopBar(
    profile: UserProfile?,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TacticalBgDeep)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Player callsign & level chip
        Surface(
            onClick = onOpenProfile,
            shape = RoundedCornerShape(22.dp),
            color = TacticalSurface,
            modifier = Modifier.border(1.dp, TacticalBorder, RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = TacticalOrange, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "${strings.levelShort} ${profile?.level ?: 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = profile?.displayName ?: "AGENT 71",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Coins pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF3A2900),
                modifier = Modifier.border(1.dp, RewardGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = RewardGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${profile?.coins ?: 0}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = RewardGold
                    )
                }
            }

            // Bilingual toggle
            IconButton(onClick = onToggleLanguage, modifier = Modifier.testTag("topbar_language_toggle")) {
                Icon(Icons.Filled.Language, contentDescription = if (language == AppLanguage.EN) "বাংলা" else "EN", tint = DeltaEmerald)
            }

            // Settings button
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("topbar_settings_button")) {
                Icon(Icons.Filled.Settings, contentDescription = strings.settings, tint = Color.White)
            }
        }
    }
}
