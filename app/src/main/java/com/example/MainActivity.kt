package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.PlayerRepository
import com.example.data.SettingsRepository
import com.example.data.attemptAutoSignIn
import com.example.data.isFirebaseInitialized
import com.example.game.SoundEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.ui.AgentViewModel
import com.example.ui.AuthScreen
import com.example.ui.CloudSyncStatus
import com.example.ui.GameScreen
import com.example.ui.MainMenuScreen
import com.example.ui.theme.Agent71Theme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        runCatching { enableEdgeToEdge() }
        setContent {
            Agent71Theme {
                Agent71AppRoot()
            }
        }
        window?.decorView?.post { enterImmersiveMode() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveMode()
        }
    }

    private fun enterImmersiveMode() {
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun Agent71AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepo = remember(context) { SettingsRepository(context.applicationContext) }
    val preAuthSettings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.GameSettings()
    )
    val preAuthLanguage = if (preAuthSettings.languageCode == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN

    val soundEngine = remember { SoundEngine() }
    DisposableEffect(Unit) {
        onDispose { soundEngine.release() }
    }

    val isFirebaseReady = remember(context) { isFirebaseInitialized(context) }
    var currentUser by remember {
        mutableStateOf(
            if (isFirebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var inOfflineBattle by remember { mutableStateOf(false) }
    var offlineMatchNonce by remember { mutableStateOf(0) }
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) return@DisposableEffect onDispose {}
        val auth = runCatching { Firebase.auth }.getOrNull() ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { a ->
            currentUser = a.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(isFirebaseReady) {
        if (isFirebaseReady && currentUser == null && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                },
                onUnauthenticated = { /* Interactive button stays visible on AuthScreen */ }
            )
        }
    }

    CompositionLocalProvider(LocalStrings provides stringsFor(preAuthLanguage)) {
        val user = currentUser
        if (inOfflineBattle) {
            key(offlineMatchNonce) {
                GameScreen(
                    mode = GameMode.SOLO,
                    playerName = "AGENT 71",
                    playerSkinId = GameCatalog.DEFAULT_SKIN_ID,
                    playerWeaponSkinId = GameCatalog.DEFAULT_WEAPON_SKIN_ID,
                    settings = preAuthSettings,
                    soundEngine = soundEngine,
                    syncStatus = CloudSyncStatus.IDLE,
                    onMatchFinished = { /* Offline practice match */ },
                    onExitToLobby = { inOfflineBattle = false },
                    onPlayAgain = { offlineMatchNonce++ }
                )
            }
        } else if (user == null || !isFirebaseReady) {
            AuthScreen(
                currentLanguage = preAuthLanguage,
                isFirebaseReady = isFirebaseReady,
                onToggleLanguage = {
                    scope.launch {
                        settingsRepo.setLanguage(if (preAuthLanguage == AppLanguage.EN) "bn" else "en")
                    }
                },
                onAuthSuccess = {
                    currentUser = if (isFirebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
                },
                onPlayOffline = {
                    offlineMatchNonce++
                    inOfflineBattle = true
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: AgentViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            AgentViewModel(
                                repository = PlayerRepository(db),
                                settingsRepository = SettingsRepository(app),
                                currentUserId = uid,
                                initialDisplayName = user.displayName,
                                initialEmail = user.email
                            )
                        }
                    }
                )
                val mpVm: com.example.ui.MultiplayerViewModel = viewModel(
                    key = "mp_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            com.example.ui.MultiplayerViewModel(
                                repository = com.example.data.MultiplayerRepository(db),
                                currentUserId = uid
                            )
                        }
                    }
                )
                MainMenuScreen(
                    viewModel = vm,
                    mpViewModel = mpVm,
                    soundEngine = soundEngine
                )
            }
        }
    }
}
