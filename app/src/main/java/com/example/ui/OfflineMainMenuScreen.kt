package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.LocalProfileStore
import com.example.data.SettingsRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.game.SoundEngine
import com.example.i18n.AppLanguage
import com.example.ui.theme.RewardGold
import com.example.ui.theme.TacticalBg
import com.example.ui.theme.TacticalBgDeep
import kotlinx.coroutines.launch

/**
 * Full Free Fire-style offline lobby used when an APK is compiled without google-services.json,
 * backed by local DataStore so Characters, Outfits, Emotes, Store (Coins/Gems), Vault,
 * Daily Missions, Gallery Avatar, 7-day Name Cooldown, and BR RANK plane drop all work cleanly.
 */
@Composable
fun OfflineMainMenuScreen(
    localStore: LocalProfileStore,
    settingsRepo: SettingsRepository,
    settings: GameSettings,
    soundEngine: SoundEngine,
    onBackToSignIn: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val profile by localStore.profileFlow.collectAsStateWithLifecycle(initialValue = UserProfile())
    val currentLang = if (settings.languageCode == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN
    val isBn = currentLang == AppLanguage.BN

    var activeTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var inMatch by remember { mutableStateOf(false) }
    var matchNonce by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(settings.sfxVolume, settings.musicVolume) {
        soundEngine.sfxVolume = settings.sfxVolume
        soundEngine.musicVolume = settings.musicVolume
    }

    BackHandler(enabled = !inMatch) {
        if (activeTab != 0) activeTab = 0 else onBackToSignIn()
    }

    if (inMatch) {
        key(matchNonce) {
            GameScreen(
                mode = GameMode.SOLO,
                playerName = profile.displayName,
                playerSkinId = profile.selectedSkin,
                playerOutfitId = profile.selectedOutfit,
                playerEmoteId = profile.selectedEmote,
                playerWeaponSkinId = profile.selectedWeaponSkin,
                settings = settings,
                soundEngine = soundEngine,
                syncStatus = CloudSyncStatus.IDLE,
                onMatchFinished = { result ->
                    scope.launch { localStore.recordMatch(result) }
                },
                onExitToLobby = { inMatch = false },
                onPlayAgain = { matchNonce++ }
            )
        }
        return
    }

    val navItems = listOf(
        NavTabItem(if (isBn) "লবি" else "Lobby", Icons.Filled.Home, Icons.Outlined.Home, "nav_lobby"),
        NavTabItem(if (isBn) "ভল্ট" else "Vault", Icons.Filled.Checkroom, Icons.Outlined.Checkroom, "nav_vault"),
        NavTabItem(if (isBn) "স্টোর" else "Store", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_store"),
        NavTabItem(if (isBn) "মিশন" else "Tasks", Icons.Filled.Assignment, Icons.Outlined.Assignment, "nav_missions"),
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
                    isVerifiedAdmin = false,
                    onToggleLanguage = {
                        soundEngine.playUiClick()
                        scope.launch { settingsRepo.setLanguage(if (currentLang == AppLanguage.EN) "bn" else "en") }
                    },
                    onOpenSettings = { soundEngine.playUiClick(); showSettings = true },
                    onOpenProfile = { soundEngine.playUiClick(); activeTab = 4 }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = TacticalBgDeep, windowInsets = WindowInsets.navigationBars) {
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
                    when (activeTab) {
                        0 -> LobbyHomeTab(
                            profile = profile,
                            language = currentLang,
                            isVerifiedAdmin = false,
                            isOfflineMode = true,
                            onPlayClicked = { soundEngine.playUiClick(); matchNonce++; inMatch = true },
                            onOpenVault = { soundEngine.playUiClick(); activeTab = 1 },
                            onOpenStore = { soundEngine.playUiClick(); activeTab = 2 },
                            onOpenMissions = { soundEngine.playUiClick(); activeTab = 3 },
                            onOpenMultiplayer = {},
                            onOpenAdmin = {}
                        )
                        1 -> VaultTab(
                            profile = profile,
                            language = currentLang,
                            onEquipSkin = { scope.launch { localStore.equipSkin(it) } },
                            onEquipOutfit = { scope.launch { localStore.equipOutfit(it) } },
                            onEquipEmote = { scope.launch { localStore.equipEmote(it) } },
                            onEquipWeaponSkin = { scope.launch { localStore.equipWeaponSkin(it) } }
                        )
                        2 -> StoreTab(
                            profile = profile,
                            language = currentLang,
                            onBuyCharacter = { s ->
                                scope.launch {
                                    localStore.buyCharacter(s)
                                        .onSuccess { snackbarHostState.showSnackbar("${s.nameEn} unlocked!") }
                                        .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Not enough Coins") }
                                }
                            },
                            onBuyOutfit = { o ->
                                scope.launch {
                                    localStore.buyOutfit(o)
                                        .onSuccess { snackbarHostState.showSnackbar("${o.nameEn} unlocked!") }
                                        .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Not enough Gems") }
                                }
                            },
                            onBuyEmote = { e ->
                                scope.launch {
                                    localStore.buyEmote(e)
                                        .onSuccess { snackbarHostState.showSnackbar("${e.nameEn} unlocked!") }
                                        .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Not enough Gems") }
                                }
                            },
                            onBuyWeaponSkin = { w ->
                                scope.launch {
                                    localStore.buyWeaponSkin(w)
                                        .onSuccess { snackbarHostState.showSnackbar("${w.nameEn} unlocked!") }
                                        .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Not enough Coins") }
                                }
                            },
                            onEquipCharacter = { scope.launch { localStore.equipSkin(it) } },
                            onEquipOutfit = { scope.launch { localStore.equipOutfit(it) } },
                            onEquipEmote = { scope.launch { localStore.equipEmote(it) } },
                            onEquipWeaponSkin = { scope.launch { localStore.equipWeaponSkin(it) } }
                        )
                        3 -> MissionsTab(
                            profile = profile,
                            todayKey = localStore.todayKey(),
                            language = currentLang,
                            onClaimMission = { m ->
                                scope.launch {
                                    localStore.claimMission(m)
                                        .onSuccess {
                                            soundEngine.playLoot()
                                            snackbarHostState.showSnackbar("+${m.rewardCoins}c • +${m.rewardGems}g • +${m.rewardXp} XP")
                                        }
                                        .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Cannot claim yet") }
                                }
                            }
                        )
                        4 -> ProfileTab(
                            profile = profile,
                            historyState = UiState.Success(emptyList()),
                            isVerifiedAdmin = false,
                            language = currentLang,
                            isOfflineMode = true,
                            onSaveName = { newName ->
                                scope.launch {
                                    localStore.updateName(newName)
                                        .onSuccess { snackbarHostState.showSnackbar("Name saved! (7-day lock started)") }
                                        .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Update failed") }
                                }
                            },
                            onUpdateAvatar = { b64 ->
                                scope.launch {
                                    localStore.updateAvatar(b64)
                                    snackbarHostState.showSnackbar("Profile photo updated!")
                                }
                            },
                            onToast = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onSignOut = onBackToSignIn
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onSfxChange = { v -> scope.launch { settingsRepo.setSfxVolume(v) } },
            onMusicChange = { v -> scope.launch { settingsRepo.setMusicVolume(v) } },
            onGraphicsChange = { q -> scope.launch { settingsRepo.setGraphicsQuality(q) } },
            onSensitivityChange = { v -> scope.launch { settingsRepo.setJoystickSensitivity(v) } },
            onLanguageChange = { l -> scope.launch { settingsRepo.setLanguage(l.code) } },
            onShowFpsChange = { show -> scope.launch { settingsRepo.setShowFps(show) } },
            onDismiss = { showSettings = false }
        )
    }
}
