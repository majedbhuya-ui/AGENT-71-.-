package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.MatchResultPayload
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameRenderer
import com.example.game.MatchHudSnapshot
import com.example.game.MinimapRenderer
import com.example.game.SoundEngine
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
fun GameScreen(
    mode: GameMode,
    playerName: String,
    playerSkinId: String,
    playerOutfitId: String = com.example.data.GameCatalog.DEFAULT_OUTFIT_ID,
    playerEmoteId: String = com.example.data.GameCatalog.DEFAULT_EMOTE_ID,
    playerWeaponSkinId: String,
    settings: GameSettings,
    soundEngine: SoundEngine,
    syncStatus: CloudSyncStatus,
    onlineRoom: com.example.data.MatchRoom? = null,
    onlinePlayers: List<com.example.data.RoomPlayerState> = emptyList(),
    myUid: String = "",
    multiplayerRepo: com.example.data.MultiplayerRepository? = null,
    onMatchFinished: (MatchResultPayload) -> Unit,
    onExitToLobby: () -> Unit,
    onPlayAgain: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = settings.languageCode == AppLanguage.BN.code
    val netScope = androidx.compose.runtime.rememberCoroutineScope()

    val engine = remember(mode, playerName, playerSkinId, playerOutfitId, playerWeaponSkinId, onlineRoom?.id) {
        GameEngine(
            mode = mode,
            playerName = playerName,
            playerSkinId = playerSkinId,
            playerOutfitId = playerOutfitId,
            playerWeaponSkinId = playerWeaponSkinId,
            soundEngine = soundEngine,
            mapSeed = onlineRoom?.mapSeed ?: System.currentTimeMillis(),
            remoteRoster = onlinePlayers,
            myUid = myUid,
            fillWithBots = onlineRoom?.fillBots ?: true
        )
    }

    val liveTransport = remember(engine, onlineRoom?.id, multiplayerRepo, myUid) {
        if (onlineRoom != null && multiplayerRepo != null && myUid.isNotEmpty()) {
            com.example.game.FirestoreMatchTransport(
                roomId = onlineRoom.id,
                myUid = myUid,
                repo = multiplayerRepo,
                scope = netScope,
                stateProvider = { engine.player }
            ).also { engine.attachTransport(it) }
        } else null
    }

    LaunchedEffect(onlinePlayers, liveTransport) {
        if (liveTransport != null && onlinePlayers.isNotEmpty()) {
            liveTransport.applyRemoteSnapshots(engine, onlinePlayers)
        }
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf(engine.buildHudSnapshot(60)) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var reportedResult by remember { mutableStateOf(false) }

    LaunchedEffect(settings.joystickSensitivity, settings.sfxVolume, settings.musicVolume) {
        engine.joystickSensitivity = settings.joystickSensitivity
        soundEngine.sfxVolume = settings.sfxVolume
        soundEngine.musicVolume = settings.musicVolume
    }

    DisposableEffect(Unit) {
        soundEngine.startAmbient()
        onDispose { soundEngine.stopAmbient() }
    }

    BackHandler {
        if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.AIRPLANE || hud.phase == GamePhase.COUNTDOWN) {
            showPauseDialog = true
            engine.setPaused(true)
        } else {
            onExitToLobby()
        }
    }

    // 60 FPS Fixed-Timestep Game Loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        var fpsFrames = 0
        var fpsAccum = 0f
        var currentFps = 60
        var hudAccum = 0f

        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                fpsFrames++
                fpsAccum += dt
                if (fpsAccum >= 0.5f) {
                    currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
                    fpsFrames = 0
                    fpsAccum = 0f
                }

                engine.step(dt)
                frameTick++

                hudAccum += dt
                if (hudAccum >= 0.06f || engine.phase != hud.phase) {
                    hudAccum = 0f
                    val snap = engine.buildHudSnapshot(currentFps)
                    hud = snap
                    if (!reportedResult && snap.matchResult != null &&
                        (snap.phase == GamePhase.VICTORY || snap.phase == GamePhase.ELIMINATED)
                    ) {
                        reportedResult = true
                        onMatchFinished(snap.matchResult)
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBgDeep)
    ) {
        // Hardware-Accelerated 60 FPS Game World Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick to drive smooth 60fps redraw
            val _tick = frameTick
            GameRenderer.drawWorld(this, engine, settings.graphicsQuality, isBn)
        }

        // --- TOP HUD ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // TOP-LEFT: HP/Armor + Status pills
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudCounterBadge(label = strings.alive, value = hud.aliveCount.toString(), color = DeltaEmerald)
                    HudCounterBadge(label = strings.kills, value = hud.kills.toString(), color = TacticalOrange)
                    if (onlineRoom != null) {
                        HudCounterBadge(label = strings.mpOnlineTag, value = onlineRoom.roomCode, color = ArmorCyan)
                    }
                    if (settings.showFps) {
                        Surface(
                            color = TacticalBgDeep.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${hud.fps} FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.fps >= 45) DeltaEmerald else RewardGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                // HP & Armor Bars
                Surface(
                    color = TacticalBgDeep.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .width(156.dp)
                        .border(1.dp, TacticalBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, null, tint = ArmorCyan, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            LinearProgressIndicator(
                                progress = { (hud.armor / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ArmorCyan,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${hud.armor}", style = MaterialTheme.typography.labelSmall, color = ArmorCyan)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("HP", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Spacer(Modifier.width(6.dp))
                            LinearProgressIndicator(
                                progress = { (hud.health / hud.maxHealth.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (hud.health > 40) DeltaEmerald else DangerCrimson,
                                trackColor = Color.White.copy(alpha = 0.16f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${hud.health}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                // Compact elimination feed
                hud.killFeed.take(3).forEach { entry ->
                    Surface(
                        color = TacticalBgDeep.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "${entry.killerName} [${entry.weaponCode}] ${entry.victimName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.killerIsPlayer) RewardGold else Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // TOP-CENTER: Safe zone timer & warning
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = if (hud.zoneShrinking) DangerCrimson.copy(alpha = 0.85f) else TacticalBgDeep.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (hud.zoneShrinking) DangerCrimson else DeltaEmerald.copy(alpha = 0.8f),
                        RoundedCornerShape(20.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Timer, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${if (hud.zoneShrinking) strings.zoneShrinking else strings.safeZone} ${formatClock(hud.zoneTimer)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                if (hud.outsideSafeZone) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = DangerCrimson.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.outsideZone, style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }

            // TOP-RIGHT: Live Mini-Map + Pause Button
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End
            ) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = {
                            showPauseDialog = true
                            engine.setPaused(true)
                        },
                        modifier = Modifier
                            .background(TacticalBgDeep.copy(alpha = 0.78f), CircleShape)
                            .border(1.dp, TacticalBorder, CircleShape)
                            .testTag("pause_match_button")
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = strings.pause, tint = Color.White)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, DeltaEmerald.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val _tick = frameTick
                                MinimapRenderer.drawMinimap(this, engine)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isBn) hud.currentZone.labelBn else hud.currentZone.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = DeltaEmerald,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // --- ACTION PROGRESS BARS (Reload / Heal) ---
        if (hud.isReloading || hud.isHealing) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 86.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = TacticalBgDeep.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(150.dp)
                        .border(1.dp, if (hud.isHealing) DeltaEmerald else TacticalOrange, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (hud.isHealing) strings.healing else strings.reloading,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.isHealing) DeltaEmerald else TacticalOrange
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { if (hud.isHealing) hud.healProgress else hud.reloadProgress },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (hud.isHealing) DeltaEmerald else TacticalOrange,
                            trackColor = Color.White.copy(alpha = 0.16f)
                        )
                    }
                }
            }
        }

        // --- AIRPLANE DROP HUD (Free Fire-style C-130 flight!) ---
        if (hud.phase == GamePhase.AIRPLANE && hud.dropState == com.example.game.DropState.ON_PLANE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                // Top-center onboard counter & flight bar
                Surface(
                    color = TacticalBgDeep.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 44.dp)
                        .border(1.5.dp, RewardGold, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isBn) "প্লেনে আছে: ${hud.onPlaneCount} / 20" else "ON PLANE: ${hud.onPlaneCount} / 20",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RewardGold
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { hud.planeProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.width(190.dp).height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = TacticalOrange,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isBn) "পছন্দের জায়গায় JUMP করুন (শেষ হলে অটো জাম্প)" else "Tap JUMP anytime (auto-jumps at end)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Bottom-right big golden JUMP button
                Button(
                    onClick = { engine.triggerJump() },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RewardGold, contentColor = TacticalBgDeep),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .border(2.dp, Color.White, RoundedCornerShape(18.dp))
                        .testTag("plane_jump_button")
                ) {
                    Text(
                        text = if (isBn) "🪂 জাম্প (JUMP)" else "🪂 JUMP",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }

        // --- SKYDIVING / PARACHUTE STEERING HUD ---
        if (hud.phase == GamePhase.PLAYING && hud.dropState != com.example.game.DropState.LANDED) {
            val isChute = hud.dropState == com.example.game.DropState.PARACHUTE
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Surface(
                    color = TacticalBgDeep.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 46.dp)
                        .border(1.5.dp, if (isChute) DeltaEmerald else ArmorCyan, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isChute) {
                                if (isBn) "🪂 প্যারাস্যুট খোলা • ${hud.altitudePercent}m" else "🪂 PARACHUTE • ${hud.altitudePercent}m"
                            } else {
                                if (isBn) "স্কাইডাইভ • ${hud.altitudePercent}m" else "SKYDIVING • ${hud.altitudePercent}m"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isChute) DeltaEmerald else ArmorCyan
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (hud.altitudePercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.width(160.dp).height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (isChute) DeltaEmerald else ArmorCyan,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                    }
                }

                // Steering joystick while descending
                VirtualJoystick(
                    modifier = Modifier.align(Alignment.BottomStart).testTag("skydive_joystick"),
                    sizeDp = 128.dp,
                    accentColor = if (isChute) DeltaEmerald else ArmorCyan,
                    isFiringRing = false,
                    onVectorChanged = { dx, dy, _, _, _ ->
                        engine.inputMoveX = dx
                        engine.inputMoveY = dy
                    }
                )
            }
        }

        // --- BOTTOM MULTI-TOUCH CONTROLS (GROUNDED COMBAT) ---
        if (hud.phase == GamePhase.PLAYING && hud.dropState == com.example.game.DropState.LANDED) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // LEFT: Movement Virtual Joystick
                VirtualJoystick(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .testTag("move_joystick"),
                    sizeDp = 128.dp,
                    accentColor = DeltaEmerald,
                    isFiringRing = false,
                    onVectorChanged = { dx, dy, _, _, _ ->
                        engine.inputMoveX = dx
                        engine.inputMoveY = dy
                    }
                )

                // CENTER: 3-Slot Weapon Switcher + Emote button
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    hud.slots.forEachIndexed { idx, slot ->
                        val active = hud.activeSlot == idx
                        val enabled = slot.weapon != null
                        Surface(
                            onClick = { if (enabled) engine.switchWeaponSlot(idx) },
                            enabled = enabled,
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) TacticalOrange.copy(alpha = 0.9f) else TacticalBgDeep.copy(alpha = 0.78f),
                            modifier = Modifier
                                .height(50.dp)
                                .widthIn(min = 66.dp)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) Color.White else TacticalBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .testTag("weapon_slot_$idx")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = slot.weapon?.category ?: "-",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.75f)
                                )
                                if (enabled) {
                                    Text(
                                        text = "${slot.magAmmo}/${slot.reserveAmmo}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (active) Color.White else RewardGold
                                    )
                                }
                            }
                        }
                    }
                    // Equipped Emote trigger chip
                    val emoteObj = com.example.data.GameCatalog.emoteById(playerEmoteId)
                    Surface(
                        onClick = { engine.triggerEmote(playerEmoteId) },
                        shape = RoundedCornerShape(10.dp),
                        color = TacticalBgDeep.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(50.dp)
                            .border(1.5.dp, RewardGold.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .testTag("ingame_emote_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoteObj.emoji, fontSize = 20.sp)
                        }
                    }
                }

                // RIGHT: Action Buttons + Aim-and-Fire Virtual Joystick
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val hasLoot = hud.nearLootLabel != null
                        TacticalActionChip(
                            icon = Icons.Filled.Inventory2,
                            label = hud.nearLootLabel ?: strings.lootPickup,
                            accent = if (hasLoot) RewardGold else Color(0xFF64748B),
                            highlighted = hasLoot,
                            testTag = "loot_button",
                            onClick = { engine.tryManualPickup() }
                        )

                        TacticalActionChip(
                            icon = Icons.Filled.LocalHospital,
                            label = "x${hud.medkits}",
                            accent = DeltaEmerald,
                            highlighted = hud.medkits > 0 && hud.health < 75,
                            testTag = "heal_button",
                            onClick = { engine.triggerHeal() }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TacticalCircleButton(
                                icon = Icons.Filled.Bolt,
                                color = if (hud.dashCooldownFraction <= 0.01f) ArmorCyan else Color(0xFF475569),
                                contentDesc = "Dodge",
                                testTag = "dodge_button",
                                onClick = { engine.triggerDash() }
                            )
                            TacticalCircleButton(
                                icon = Icons.Filled.Refresh,
                                color = TacticalOrange,
                                contentDesc = "Reload",
                                testTag = "reload_button",
                                onClick = { engine.triggerReload() }
                            )
                        }
                        VirtualJoystick(
                            modifier = Modifier.testTag("aim_fire_joystick"),
                            sizeDp = 128.dp,
                            accentColor = TacticalOrange,
                            isFiringRing = true,
                            onVectorChanged = { _, _, active, angle, magnitude ->
                                engine.inputHasAim = active && magnitude > 0.12f
                                if (active && magnitude > 0.12f) {
                                    engine.inputAimAngle = angle
                                }
                                engine.inputFiring = active && magnitude > 0.34f
                            }
                        )
                    }
                }
            }
        }

        // --- COUNTDOWN OVERLAY ---
        if (hud.phase == GamePhase.COUNTDOWN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TacticalBgDeep.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isBn) "BR RANK • প্লেন ছাড়ছে..." else "BR RANK • BOARDING PLANE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RewardGold
                    )
                    Text(
                        text = "${hud.countdownSeconds}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 86.sp),
                        color = TacticalOrange
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isBn) "২০ জন প্লেয়ার • প্লেন থেকে জাম্প ও প্যারাস্যুট ল্যান্ডিং" else "20 Players • Airplane Drop & Parachute Landing",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }

        // --- VICTORY / ELIMINATED RESULTS OVERLAY ---
        if (hud.phase == GamePhase.VICTORY || hud.phase == GamePhase.ELIMINATED) {
            val isVictory = hud.phase == GamePhase.VICTORY
            val res = hud.matchResult
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TacticalBgDeep.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TacticalSurface,
                    modifier = Modifier
                        .padding(20.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .border(2.dp, if (isVictory) RewardGold else TacticalOrange, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (isVictory) Icons.Filled.EmojiEvents else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isVictory) RewardGold else DangerCrimson,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isVictory) (if (isBn) "বুইয়া! — #১" else "BOOYAH! — #1") else "${strings.eliminatedTitle} — #${hud.rank}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (isVictory) RewardGold else Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultStatTile(strings.rankLabel, "#${hud.rank}/20", if (isVictory) RewardGold else Color.White)
                            ResultStatTile(strings.kills, "${hud.kills}", TacticalOrange)
                            ResultStatTile(strings.survivalLabel, formatClock(hud.survivalSeconds), DeltaEmerald)
                            ResultStatTile("RP", "${if ((res?.rpDelta ?: 0) >= 0) "+" else ""}${res?.rpDelta ?: 0}", if ((res?.rpDelta ?: 0) >= 0) DeltaEmerald else DangerCrimson)
                        }
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFF3A2900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(strings.coinsEarned, style = MaterialTheme.typography.labelSmall, color = RewardGold)
                                    Text("+${res?.coinsEarned ?: 0}", style = MaterialTheme.typography.titleLarge, color = RewardGold)
                                }
                            }
                            Surface(
                                color = Color(0xFF082F49),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("GEMS", style = MaterialTheme.typography.labelSmall, color = ArmorCyan)
                                    Text("+${res?.gemsEarned ?: 0}", style = MaterialTheme.typography.titleLarge, color = ArmorCyan)
                                }
                            }
                            Surface(
                                color = Color(0xFF063427),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(strings.xpEarned, style = MaterialTheme.typography.labelSmall, color = DeltaEmerald)
                                    Text("+${res?.xpEarned ?: 0}", style = MaterialTheme.typography.titleLarge, color = DeltaEmerald)
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (syncStatus == CloudSyncStatus.SYNCED) Icons.Filled.CloudDone else Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = when (syncStatus) {
                                    CloudSyncStatus.SYNCED -> DeltaEmerald
                                    CloudSyncStatus.FAILED -> DangerCrimson
                                    else -> Color.White.copy(alpha = 0.7f)
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (syncStatus) {
                                    CloudSyncStatus.SYNCED -> strings.syncedCloud
                                    CloudSyncStatus.FAILED -> strings.syncFailed
                                    else -> strings.syncingCloud
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onExitToLobby,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("result_lobby_button")
                            ) {
                                Text(strings.backToLobby, style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onPlayAgain,
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalOrange, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("result_play_again_button")
                            ) {
                                Text(strings.playAgain, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // --- PAUSE DIALOG ---
        if (showPauseDialog) {
            AlertDialog(
                onDismissRequest = {
                    showPauseDialog = false
                    engine.setPaused(false)
                },
                containerColor = TacticalSurface,
                title = { Text(strings.quitConfirmTitle, color = Color.White) },
                text = { Text(strings.quitConfirmMsg, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    Button(
                        onClick = {
                            showPauseDialog = false
                            onExitToLobby()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White)
                    ) { Text(strings.quitMatch) }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showPauseDialog = false
                            engine.setPaused(false)
                        }
                    ) { Text(strings.resume, color = DeltaEmerald) }
                }
            )
        }
    }
}

@Composable
private fun HudCounterBadge(label: String, value: String, color: Color) {
    Surface(
        color = TacticalBgDeep.copy(alpha = 0.78f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            Spacer(Modifier.width(5.dp))
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
        }
    }
}

@Composable
private fun TacticalActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) accent.copy(alpha = 0.92f) else TacticalBgDeep.copy(alpha = 0.78f),
        modifier = Modifier
            .height(48.dp)
            .border(1.5.dp, accent, RoundedCornerShape(14.dp))
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (highlighted) Color(0xFF080E18) else accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlighted) Color(0xFF080E18) else Color.White
            )
        }
    }
}

@Composable
private fun TacticalCircleButton(
    icon: ImageVector,
    color: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = TacticalBgDeep.copy(alpha = 0.80f),
        modifier = Modifier
            .size(50.dp)
            .border(1.5.dp, color, CircleShape)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDesc, tint = color, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ResultStatTile(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = color)
    }
}

private fun formatClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}
