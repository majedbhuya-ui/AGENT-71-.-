package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.MatchResultPayload
import com.example.data.WeaponId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(
    val mode: GameMode,
    val playerName: String,
    val playerSkinId: String,
    val playerOutfitId: String = GameCatalog.DEFAULT_OUTFIT_ID,
    val playerWeaponSkinId: String,
    private val soundEngine: SoundEngine,
    private var transport: MatchTransport? = null,
    private val mapSeed: Long = System.currentTimeMillis(),
    private val remoteRoster: List<com.example.data.RoomPlayerState> = emptyList(),
    private val myUid: String = "",
    private val fillWithBots: Boolean = true
) {
    private val rng = Random(mapSeed)
    val worldMap: WorldMap = MapGenerator.generate(mapSeed)
    private val ai = AiController(rng)

    val combatants = mutableListOf<Combatant>()
    val lootItems = mutableListOf<LootItem>()
    val supplyCrates = mutableListOf<SupplyCrate>()
    val projectiles = mutableListOf<Projectile>()
    val particles = mutableListOf<Particle>()
    val damageNumbers = mutableListOf<DamageNumber>()
    val killFeed = ArrayDeque<KillFeedEntry>()
    val gunfirePings = mutableListOf<GunfirePing>()
    val safeZone = SafeZoneState()
    val clouds = mutableListOf<CloudPuff>()

    val flightPath: FlightPath

    lateinit var player: Combatant
        private set

    var phase: GamePhase = GamePhase.COUNTDOWN
        private set
    var countdownTimer: Float = 1.6f
        private set
    var matchElapsed: Float = 0f
        private set
    var worldTime: Float = 0f
        private set

    var cameraX: Float = WORLD_SIZE * 0.5f
        private set
    var cameraY: Float = WORLD_SIZE * 0.5f
        private set
    var screenShake: Float = 0f
        private set
    var hitMarkerTimer: Float = 0f
        private set

    // Input state updated from multi-touch Compose overlay
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f
    @Volatile var inputAimAngle: Float = 0f
    @Volatile var inputHasAim: Boolean = false
    @Volatile var inputFiring: Boolean = false
    @Volatile var joystickSensitivity: Float = 1.0f

    private var paused: Boolean = false
    private var finalRank: Int = PARTICIPANT_COUNT
    private var computedResult: MatchResultPayload? = null
    private var nextLootId: Int = 5000

    init {
        // Generate randomized cross-island airplane flight path (edge to opposite edge)
        flightPath = createFlightPath()
        // Fluffy drifting clouds visible while flying and parachuting
        repeat(18) {
            clouds += CloudPuff(
                x = rng.nextFloat() * WORLD_SIZE,
                y = rng.nextFloat() * WORLD_SIZE,
                radius = 90f + rng.nextFloat() * 110f,
                speed = 18f + rng.nextFloat() * 22f,
                alpha = 0.25f + rng.nextFloat() * 0.22f
            )
        }
        val (loot, crates) = MapGenerator.generateLoot(worldMap, mapSeed + 99L)
        lootItems += loot
        supplyCrates += crates
        spawnParticipants()
        initSafeZone()
        cameraX = flightPath.planeX
        cameraY = flightPath.planeY
    }

    private fun createFlightPath(): FlightPath {
        val side = rng.nextInt(4)
        val margin = 120f
        val (sx, sy, ex, ey) = when (side) {
            0 -> listOf(margin, 420f + rng.nextFloat() * (WORLD_SIZE - 1200f), WORLD_SIZE - margin, 420f + rng.nextFloat() * (WORLD_SIZE - 1200f))
            1 -> listOf(WORLD_SIZE - margin, 420f + rng.nextFloat() * (WORLD_SIZE - 1200f), margin, 420f + rng.nextFloat() * (WORLD_SIZE - 1200f))
            2 -> listOf(380f + rng.nextFloat() * (WORLD_SIZE - 760f), margin, 380f + rng.nextFloat() * (WORLD_SIZE - 760f), WORLD_SIZE - 420f)
            else -> listOf(380f + rng.nextFloat() * (WORLD_SIZE - 760f), WORLD_SIZE - 420f, 380f + rng.nextFloat() * (WORLD_SIZE - 760f), margin)
        }
        val angle = atan2(ey - sy, ex - sx)
        return FlightPath(sx, sy, ex, ey, angle, progress = 0f)
    }

    fun attachTransport(newTransport: MatchTransport) {
        transport = newTransport
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    private fun initSafeZone() {
        val offsetAngle = rng.nextFloat() * 6.283f
        val offsetDist = 260f + rng.nextFloat() * 380f
        val targetX = (WORLD_SIZE * 0.5f + cos(offsetAngle) * offsetDist).coerceIn(720f, WORLD_SIZE - 720f)
        val targetY = (WORLD_SIZE * 0.5f + sin(offsetAngle) * offsetDist).coerceIn(720f, WORLD_SIZE - 900f)
        safeZone.phase = 1
        safeZone.centerX = WORLD_SIZE * 0.5f
        safeZone.centerY = WORLD_SIZE * 0.5f
        safeZone.radius = WORLD_SIZE * 0.72f
        safeZone.startCenterX = safeZone.centerX
        safeZone.startCenterY = safeZone.centerY
        safeZone.startRadius = safeZone.radius
        safeZone.nextCenterX = targetX
        safeZone.nextCenterY = targetY
        safeZone.nextRadius = WORLD_SIZE * 0.42f
        safeZone.timer = 26f
        safeZone.shrinking = false
        safeZone.damagePerSec = 2.0f
    }

    private fun spawnParticipants() {
        val humanGamerNames = listOf(
            "Rafiq_BD", "TanvirYT", "Nusrat71", "SajidOP", "FarhanFF", "MehediPro",
            "Arif_King", "TasnimX", "RakibGaming", "Riya_Queen", "Shuvo99", "ImranBoss",
            "LamiaBD", "Nayem_OP", "Zarif71", "SadikFF", "Tania_YT", "FahimX",
            "HasibPro", "Kawsar_BD", "Ashik71", "Mim_Star", "JubayerFF", "RashedOP",
            "Siam_BD", "TamimFF", "Mahi_YT", "Shanto71"
        ).shuffled(rng)

        val skinPool = GameCatalog.agentSkins.map { it.id }
        val outfitPool = GameCatalog.outfits.map { it.id }
        val chuteColors = listOf(0xFFFF6B00, 0xFF2563EB, 0xFF10B981, 0xFFDC2626, 0xFFF59E0B, 0xFF7C3AED, 0xFF06B6D4)

        val myRosterEntry = remoteRoster.firstOrNull { myUid.isNotEmpty() && it.playerId == myUid }
        val localTeamId = myRosterEntry?.teamId?.toInt()?.coerceIn(1, 20) ?: 1
        val mySkinDef = GameCatalog.skinById(playerSkinId)

        player = Combatant(
            id = 1,
            name = playerName,
            isPlayer = true,
            isBot = false,
            teamId = localTeamId,
            x = flightPath.planeX,
            y = flightPath.planeY,
            aimAngle = flightPath.angleRad,
            health = 100f + mySkinDef.bonusHp,
            maxHealth = 100f + mySkinDef.bonusHp,
            medkits = 2,
            armor = 20f + mySkinDef.starterArmor,
            armorTier = if (mySkinDef.starterArmor >= 20f) 2 else 1,
            skinId = playerSkinId,
            outfitId = playerOutfitId,
            weaponSkinId = playerWeaponSkinId,
            speedBonus = mySkinDef.speedBonus,
            reloadFactor = mySkinDef.reloadFactor,
            dropState = DropState.ON_PLANE,
            altitude = 1.0f,
            parachuteColorHex = 0xFFFFB800
        )
        player.slots[0] = WeaponSlot(WeaponId.A71_RIFLE, WeaponId.A71_RIFLE.magSize, 60)
        player.slots[1] = WeaponSlot(WeaponId.BENGAL_SMG, WeaponId.BENGAL_SMG.magSize, 72)
        player.slots[2] = WeaponSlot(WeaponId.DELTA_PISTOL, WeaponId.DELTA_PISTOL.magSize, 45)
        combatants += player

        var nextId = 2

        // Live online human players in the same 20-player BR Rank match
        val isOnlineMatch = remoteRoster.isNotEmpty()
        remoteRoster.forEachIndexed { idx, rp ->
            if (myUid.isNotEmpty() && rp.playerId == myUid) return@forEachIndexed
            val remote = Combatant(
                id = nextId++,
                name = rp.displayName.ifBlank { "Player" },
                isPlayer = false,
                isBot = false,
                isRemoteHuman = true,
                remoteUid = rp.playerId,
                teamId = rp.teamId.toInt().coerceIn(1, 20),
                x = rp.x.toFloat().coerceIn(80f, WORLD_SIZE - 80f),
                y = rp.y.toFloat().coerceIn(80f, WORLD_SIZE - 160f),
                aimAngle = rp.aimAngle.toFloat(),
                armor = rp.armor.toFloat().coerceIn(0f, 100f),
                armorTier = if (rp.armor >= 70.0) 3 else if (rp.armor >= 45.0) 2 else 1,
                skinId = rp.skinId,
                outfitId = outfitPool[idx % outfitPool.size],
                weaponSkinId = rp.weaponSkinId,
                netTargetX = rp.x.toFloat(),
                netTargetY = rp.y.toFloat(),
                netTargetAim = rp.aimAngle.toFloat(),
                netLastFireSeq = rp.fireSeq,
                dropState = DropState.LANDED,
                altitude = 0f,
                parachuteColorHex = chuteColors[idx % chuteColors.size]
            )
            remote.slots[0] = WeaponSlot(WeaponId.A71_RIFLE, WeaponId.A71_RIFLE.magSize, 90)
            remote.slots[1] = WeaponSlot(WeaponId.BENGAL_SMG, WeaponId.BENGAL_SMG.magSize, 72)
            remote.slots[2] = WeaponSlot(WeaponId.DELTA_PISTOL, WeaponId.DELTA_PISTOL.magSize, 45)
            combatants += remote
        }

        if (!fillWithBots && isOnlineMatch) return

        // Fill remaining slots up to EXACTLY 20 BR Rank players with human-like bots
        var teamCounter = (combatants.maxOfOrNull { it.teamId } ?: 1) + 1
        var nameIdx = 0
        while (combatants.size < PARTICIPANT_COUNT) {
            val botName = humanGamerNames[nameIdx % humanGamerNames.size]
            nameIdx++
            val botSkinId = skinPool.random(rng)
            val botSkinDef = GameCatalog.skinById(botSkinId)
            val poi = worldMap.buildings.randomOrNull(rng)
            val prefX = poi?.rect?.centerX ?: (rng.nextFloat() * (WORLD_SIZE - 420f) + 210f)
            val prefY = poi?.rect?.centerY ?: (rng.nextFloat() * (WORLD_SIZE - 560f) + 180f)
            val (tx, ty) = findSafeSpawn(
                prefX + rng.nextFloat() * 180f - 90f,
                prefY + rng.nextFloat() * 180f - 90f
            )
            // Spread jump timings nicely across the flight path so everyone lands in different places!
            val jumpProg = (0.08f + (nameIdx.toFloat() / PARTICIPANT_COUNT) * 0.80f + (rng.nextFloat() * 0.08f - 0.04f))
                .coerceIn(0.06f, 0.92f)

            val bot = Combatant(
                id = nextId++,
                name = botName,
                isPlayer = false,
                isBot = true,
                teamId = teamCounter++,
                x = flightPath.planeX,
                y = flightPath.planeY,
                aimAngle = flightPath.angleRad,
                health = 100f + botSkinDef.bonusHp * 0.5f,
                maxHealth = 100f + botSkinDef.bonusHp * 0.5f,
                armor = if (rng.nextFloat() < 0.45f) 30f else 0f,
                armorTier = if (rng.nextFloat() < 0.45f) 1 else 0,
                skinId = botSkinId,
                outfitId = outfitPool.random(rng),
                speedBonus = botSkinDef.speedBonus * 0.7f,
                reloadFactor = botSkinDef.reloadFactor,
                dropState = DropState.ON_PLANE,
                altitude = 1.0f,
                jumpAtProgress = jumpProg,
                dropTargetX = tx,
                dropTargetY = ty,
                parachuteColorHex = chuteColors[rng.nextInt(chuteColors.size)]
            )
            val starterWeapon = listOf(WeaponId.A71_RIFLE, WeaponId.BENGAL_SMG, WeaponId.SUNDARBAN_SHOTGUN, WeaponId.DELTA_PISTOL).random(rng)
            bot.slots[0] = WeaponSlot(starterWeapon, starterWeapon.magSize, starterWeapon.magSize * 3)
            combatants += bot
        }
    }

    private fun findSafeSpawn(prefX: Float, prefY: Float): Pair<Float, Float> {
        var x = prefX.coerceIn(160f, WORLD_SIZE - 160f)
        var y = prefY.coerceIn(160f, WORLD_SIZE - 340f)
        repeat(18) {
            if (!worldMap.isInWater(x, y) && !worldMap.isInOcean(y) && !isInsideBuildingWall(x, y)) {
                return x to y
            }
            x = (x + rng.nextFloat() * 180f - 90f).coerceIn(160f, WORLD_SIZE - 160f)
            y = (y + rng.nextFloat() * 180f - 90f).coerceIn(160f, WORLD_SIZE - 340f)
        }
        return x to (WORLD_SIZE * 0.25f)
    }

    private fun isInsideBuildingWall(x: Float, y: Float): Boolean {
        return worldMap.buildings.any { it.rect.contains(x, y) } ||
            worldMap.obstacles.any { dist(it.x, it.y, x, y) < it.radius + PLAYER_RADIUS + 6f }
    }

    fun triggerJump() {
        if (player.dropState != DropState.ON_PLANE) return
        player.dropState = DropState.SKYDIVING
        player.x = flightPath.planeX
        player.y = flightPath.planeY
        player.altitude = 1.0f
        phase = GamePhase.PLAYING
        soundEngine.playDash()
        spawnBurst(player.x, player.y, Color(0xFFFFFFFF), 10)
    }

    fun step(rawDt: Float) {
        if (paused) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt

        // Drift clouds smoothly across the island
        for (cl in clouds) {
            cl.x += cl.speed * dt
            if (cl.x - cl.radius > WORLD_SIZE + 200f) cl.x = -cl.radius - 100f
        }

        if (screenShake > 0f) screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        if (hitMarkerTimer > 0f) hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)

        when (phase) {
            GamePhase.COUNTDOWN -> {
                countdownTimer -= dt
                if (countdownTimer <= 0f) {
                    phase = GamePhase.AIRPLANE
                    soundEngine.playUiClick()
                }
                return
            }
            GamePhase.VICTORY, GamePhase.ELIMINATED -> {
                updateParticles(dt)
                updateDamageNumbers(dt)
                return
            }
            GamePhase.AIRPLANE, GamePhase.PLAYING -> Unit
        }

        // Advance C-130 airplane steadily across the island (~20 seconds full crossing)
        if (flightPath.progress < 1.05f) {
            flightPath.progress = (flightPath.progress + dt * 0.05f).coerceAtMost(1.06f)
        }

        // Auto-jump player when plane reaches the far edge of the map!
        if (player.dropState == DropState.ON_PLANE) {
            player.x = flightPath.planeX
            player.y = flightPath.planeY
            player.aimAngle = flightPath.angleRad
            if (flightPath.progress >= 0.96f) {
                triggerJump()
            }
        }

        matchElapsed += dt
        if (phase == GamePhase.PLAYING) {
            updateSafeZone(dt)
        }

        // Update all combatants
        for (c in combatants) {
            if (!c.alive) continue
            updateCombatantTimers(c, dt)

            // Handle Airplane -> Skydiving -> Parachute -> Landed states
            if (c.dropState == DropState.ON_PLANE) {
                c.x = flightPath.planeX
                c.y = flightPath.planeY
                c.aimAngle = flightPath.angleRad
                if (c.isBot && flightPath.progress >= c.jumpAtProgress) {
                    c.dropState = DropState.SKYDIVING
                    c.x = flightPath.planeX + (rng.nextFloat() * 40f - 20f)
                    c.y = flightPath.planeY + (rng.nextFloat() * 40f - 20f)
                    c.altitude = 1.0f
                }
                continue
            }

            if (c.dropState == DropState.SKYDIVING || c.dropState == DropState.PARACHUTE) {
                stepAirborne(c, dt)
                continue
            }

            if (c.isPlayer) {
                val sens = joystickSensitivity.coerceIn(0.6f, 1.5f)
                val mx = (inputMoveX * sens).coerceIn(-1f, 1f)
                val my = (inputMoveY * sens).coerceIn(-1f, 1f)
                val mLen = sqrt(mx * mx + my * my)
                val nmX = if (mLen > 1f) mx / mLen else mx
                val nmY = if (mLen > 1f) my / mLen else my
                if (inputHasAim) {
                    c.aimAngle = inputAimAngle
                } else if (mLen > 0.15f) {
                    c.aimAngle = atan2(nmY, nmX)
                }
                moveCombatant(c, nmX, nmY, dt)
                if (inputFiring) {
                    tryFire(c)
                }
                autoCollectPassiveAmmo(c)
                transport?.sendInput(nmX, nmY, c.aimAngle, inputFiring)
            } else if (c.isRemoteHuman) {
                val prevX = c.x
                val prevY = c.y
                val lerp = (dt * 14f).coerceIn(0f, 1f)
                c.x += (c.netTargetX - c.x) * lerp
                c.y += (c.netTargetY - c.y) * lerp
                val aimDelta = wrapAngleDelta(c.aimAngle, c.netTargetAim)
                c.aimAngle += aimDelta * (dt * 16f).coerceIn(0f, 1f)
                val moved = absFloat(c.x - prevX) + absFloat(c.y - prevY)
                if (moved > 0.15f) {
                    c.inWater = worldMap.isInWater(c.x, c.y)
                    c.walkCycle += dt * (if (c.inWater) 7f else 13f)
                }
            } else {
                val decision = ai.update(c, dt, combatants, lootItems, safeZone, worldMap)
                c.aimAngle = decision.aimAngle
                moveCombatant(c, decision.moveX, decision.moveY, dt)
                if (decision.wantsReload) triggerReload(c)
                if (decision.wantsHeal) triggerHeal(c)
                if (decision.wantsFire) tryFire(c)
                botTryPickupLoot(c)
            }

            if (!c.isRemoteHuman && dist(c.x, c.y, safeZone.centerX, safeZone.centerY) > safeZone.radius) {
                applyDamage(c, safeZone.damagePerSec * dt, attacker = null, ignoreArmor = true, showNumber = false)
            }
        }

        updateProjectiles(dt)
        updateParticles(dt)
        updateDamageNumbers(dt)
        updatePings(dt)

        // Smooth camera tracking (plane -> skydiver -> ground lookahead)
        val targetCamX: Float
        val targetCamY: Float
        if (player.dropState == DropState.ON_PLANE) {
            targetCamX = flightPath.planeX
            targetCamY = flightPath.planeY
        } else {
            val lookAheadX = if (inputHasAim && player.isGrounded) cos(player.aimAngle) * 44f else 0f
            val lookAheadY = if (inputHasAim && player.isGrounded) sin(player.aimAngle) * 44f else 0f
            targetCamX = player.x + lookAheadX
            targetCamY = player.y + lookAheadY
        }
        cameraX += (targetCamX - cameraX) * (dt * 8.5f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 8.5f).coerceAtMost(1f)

        checkMatchEnd()
    }

    private fun stepAirborne(c: Combatant, dt: Float) {
        val isChute = c.dropState == DropState.PARACHUTE
        val descentRate = if (isChute) 0.095f else 0.145f
        c.altitude = (c.altitude - descentRate * dt).coerceAtLeast(0f)

        val glideSpeed = if (isChute) 245f else 390f
        if (c.isPlayer) {
            val mx = inputMoveX.coerceIn(-1f, 1f)
            val my = inputMoveY.coerceIn(-1f, 1f)
            c.x = (c.x + mx * glideSpeed * dt).coerceIn(100f, WORLD_SIZE - 100f)
            c.y = (c.y + my * glideSpeed * dt).coerceIn(100f, WORLD_SIZE - 180f)
            if (absFloat(mx) + absFloat(my) > 0.12f) {
                c.aimAngle = atan2(my, mx)
            }
        } else {
            // Bots glide directly toward their chosen POI / house!
            val dx = c.dropTargetX - c.x
            val dy = c.dropTargetY - c.y
            val d = sqrt(dx * dx + dy * dy)
            if (d > 14f) {
                val step = minOf(glideSpeed * dt, d)
                c.x = (c.x + (dx / d) * step).coerceIn(100f, WORLD_SIZE - 100f)
                c.y = (c.y + (dy / d) * step).coerceIn(100f, WORLD_SIZE - 180f)
                c.aimAngle = atan2(dy, dx)
            }
        }

        // Open parachute automatically near the ground!
        if (c.dropState == DropState.SKYDIVING && c.altitude <= 0.42f) {
            c.dropState = DropState.PARACHUTE
            if (c.isPlayer) soundEngine.playDash()
        }

        // Touchdown!
        if (c.altitude <= 0f) {
            c.dropState = DropState.LANDED
            c.altitude = 0f
            val (lx, ly) = findSafeSpawn(c.x, c.y)
            c.x = lx
            c.y = ly
            spawnBurst(c.x, c.y, Color(0xFFE6C884), 10)
            if (c.isPlayer) soundEngine.playStep()
        }
    }

    fun applyRemotePlayers(states: List<com.example.data.RoomPlayerState>, localUid: String) {
        for (rp in states) {
            if (rp.playerId == localUid) continue
            val remote = combatants.firstOrNull { it.isRemoteHuman && it.remoteUid == rp.playerId } ?: continue
            val prevAlive = remote.alive
            remote.name = rp.displayName.ifBlank { remote.name }
            remote.skinId = rp.skinId
            remote.weaponSkinId = rp.weaponSkinId
            remote.netTargetX = rp.x.toFloat().coerceIn(48f, WORLD_SIZE - 48f)
            remote.netTargetY = rp.y.toFloat().coerceIn(48f, WORLD_SIZE - 130f)
            remote.netTargetAim = rp.aimAngle.toFloat()
            remote.health = rp.health.toFloat().coerceIn(0f, remote.maxHealth)
            remote.armor = rp.armor.toFloat().coerceIn(0f, 100f)
            remote.kills = rp.kills.toInt().coerceAtLeast(remote.kills)

            val slotIdx = when (rp.weaponCode.uppercase()) {
                "SMG" -> 1
                "PISTOL", "SIDEARM" -> 2
                else -> 0
            }
            if (remote.slots[slotIdx] != null) remote.activeSlotIndex = slotIdx

            if (rp.fireSeq > remote.netLastFireSeq && rp.alive) {
                remote.netLastFireSeq = rp.fireSeq
                val w = remote.activeSlot.weapon
                remote.muzzleFlashTimer = 0.065f
                remote.recoilOffset = w.recoilKick
                val wSkin = GameCatalog.weaponSkinById(remote.weaponSkinId)
                val tracerColor = Color(wSkin.tracerTintHex ?: w.tracerColorHex)
                val mx = remote.x + cos(remote.aimAngle) * (w.barrelLength + 8f)
                val my = remote.y + sin(remote.aimAngle) * (w.barrelLength + 8f)
                projectiles += Projectile(
                    x = mx,
                    y = my,
                    prevX = mx,
                    prevY = my,
                    vx = cos(remote.aimAngle) * w.bulletSpeed,
                    vy = sin(remote.aimAngle) * w.bulletSpeed,
                    damage = w.damage,
                    ownerId = remote.id,
                    ownerTeamId = remote.teamId,
                    color = tracerColor,
                    life = (w.range / w.bulletSpeed) + 0.06f,
                    maxRange = w.range,
                    isSniper = w == WeaponId.PADMA_SNIPER
                )
                gunfirePings += GunfirePing(remote.x, remote.y, life = 1.6f)
                val d = dist(remote.x, remote.y, player.x, player.y)
                if (d < 780f) {
                    soundEngine.playShot(w, ((1f - d / 780f) * 0.65f).coerceAtLeast(0.1f))
                }
            }

            if (prevAlive && !rp.alive) {
                remote.alive = false
                remote.health = 0f
                spawnBurst(remote.x, remote.y, Color(0xFF38BDF8), 16)
                killFeed.addFirst(
                    KillFeedEntry(
                        killerName = "ARENA",
                        victimName = remote.name,
                        weaponCode = "ELIM",
                        killerIsPlayer = false,
                        timestamp = worldTime
                    )
                )
                while (killFeed.size > 5) killFeed.removeLast()
            }
        }
    }

    private fun wrapAngleDelta(from: Float, to: Float): Float {
        var delta = (to - from) % (2f * PI.toFloat())
        if (delta > PI.toFloat()) delta -= 2f * PI.toFloat()
        if (delta < -PI.toFloat()) delta += 2f * PI.toFloat()
        return delta
    }

    private fun updateCombatantTimers(c: Combatant, dt: Float) {
        if (c.fireCooldown > 0f) c.fireCooldown = (c.fireCooldown - dt).coerceAtLeast(0f)
        if (c.dashCooldown > 0f) c.dashCooldown = (c.dashCooldown - dt).coerceAtLeast(0f)
        if (c.dashTimer > 0f) c.dashTimer = (c.dashTimer - dt).coerceAtLeast(0f)
        if (c.muzzleFlashTimer > 0f) c.muzzleFlashTimer = (c.muzzleFlashTimer - dt).coerceAtLeast(0f)
        if (c.hitFlashTimer > 0f) c.hitFlashTimer = (c.hitFlashTimer - dt).coerceAtLeast(0f)
        if (c.recoilOffset > 0f) c.recoilOffset = (c.recoilOffset - dt * 24f).coerceAtLeast(0f)
        if (c.emoteTimer > 0f) c.emoteTimer = (c.emoteTimer - dt).coerceAtLeast(0f)

        if (c.isReloading) {
            c.reloadTimer -= dt
            if (c.reloadTimer <= 0f) {
                completeReload(c)
            }
        }
        if (c.isHealing) {
            c.healTimer -= dt
            if (c.healTimer <= 0f) {
                c.isHealing = false
                if (c.medkits > 0) {
                    c.medkits--
                    c.health = (c.health + 55f).coerceAtMost(c.maxHealth)
                    spawnBurst(c.x, c.y, Color(0xFF10B981), 10)
                    if (c.isPlayer) soundEngine.playLoot()
                }
            }
        }
    }

    private fun moveCombatant(c: Combatant, moveX: Float, moveY: Float, dt: Float) {
        c.inWater = worldMap.isInWater(c.x, c.y)
        val baseSpeed = (if (c.isHealing) 84f else 218f) * (1f + c.speedBonus)
        val waterFactor = if (c.inWater) 0.56f else 1.0f
        val speed = if (c.dashTimer > 0f) 540f else baseSpeed * waterFactor

        val dx = if (c.dashTimer > 0f) c.dashDirX * speed * dt else moveX * speed * dt
        val dy = if (c.dashTimer > 0f) c.dashDirY * speed * dt else moveY * speed * dt

        val moving = absFloat(dx) + absFloat(dy) > 0.08f
        if (moving) {
            c.walkCycle += dt * (if (c.inWater) 7f else 13f)
            if (c.isPlayer) {
                c.stepSoundTimer -= dt
                if (c.stepSoundTimer <= 0f) {
                    c.stepSoundTimer = if (c.inWater) 0.42f else 0.30f
                    soundEngine.playStep()
                }
            }
            if (c.inWater && rng.nextFloat() < 0.25f) {
                particles += Particle(c.x, c.y, (rng.nextFloat() - 0.5f) * 40f, (rng.nextFloat() - 0.5f) * 40f, Color(0xFF67E8F9), 4f, 0.35f, 0.35f)
            }
        }

        val nx = (c.x + dx).coerceIn(48f, WORLD_SIZE - 48f)
        val ny = (c.y + dy).coerceIn(48f, WORLD_SIZE - 130f)

        val resolved = resolveWorldCollisions(nx, ny, PLAYER_RADIUS)
        c.x = resolved.first
        c.y = resolved.second
    }

    private fun resolveWorldCollisions(x: Float, y: Float, r: Float): Pair<Float, Float> {
        var cx = x
        var cy = y

        for (b in worldMap.buildings) {
            if (cx < b.rect.left - r - 8f || cx > b.rect.right + r + 8f ||
                cy < b.rect.top - r - 8f || cy > b.rect.bottom + r + 8f
            ) continue
            for (wall in b.walls) {
                val res = pushCircleOutOfRect(cx, cy, r, wall)
                cx = res.first
                cy = res.second
            }
        }

        for (obs in worldMap.obstacles) {
            if (obs.isRect) {
                val rect = RectF(obs.x - obs.halfW, obs.y - obs.halfH, obs.x + obs.halfW, obs.y + obs.halfH)
                val res = pushCircleOutOfRect(cx, cy, r, rect)
                cx = res.first
                cy = res.second
            } else {
                val dx = cx - obs.x
                val dy = cy - obs.y
                val minDist = r + obs.radius * 0.78f
                val dSq = dx * dx + dy * dy
                if (dSq < minDist * minDist && dSq > 0.0001f) {
                    val d = sqrt(dSq)
                    val push = minDist - d
                    cx += (dx / d) * push
                    cy += (dy / d) * push
                }
            }
        }
        return cx to cy
    }

    private fun pushCircleOutOfRect(cx: Float, cy: Float, r: Float, rect: RectF): Pair<Float, Float> {
        val closestX = cx.coerceIn(rect.left, rect.right)
        val closestY = cy.coerceIn(rect.top, rect.bottom)
        val dx = cx - closestX
        val dy = cy - closestY
        val dSq = dx * dx + dy * dy
        if (dSq >= r * r) return cx to cy
        val d = sqrt(dSq)
        return if (d > 0.0001f) {
            val push = r - d
            (cx + (dx / d) * push) to (cy + (dy / d) * push)
        } else {
            val left = cx - rect.left
            val right = rect.right - cx
            val top = cy - rect.top
            val bottom = rect.bottom - cy
            val minSide = minOf(left, right, top, bottom)
            when (minSide) {
                left -> (rect.left - r) to cy
                right -> (rect.right + r) to cy
                top -> cx to (rect.top - r)
                else -> cx to (rect.bottom + r)
            }
        }
    }

    private fun tryFire(shooter: Combatant) {
        if (shooter.fireCooldown > 0f || shooter.isReloading || !shooter.alive || !shooter.isGrounded) return
        val slot = shooter.activeSlot
        if (slot.magAmmo <= 0) {
            if (slot.reserveAmmo > 0) triggerReload(shooter)
            return
        }

        if (shooter.isHealing) shooter.isHealing = false

        val w = slot.weapon
        slot.magAmmo--
        shooter.fireCooldown = w.fireInterval
        shooter.muzzleFlashTimer = 0.055f
        shooter.recoilOffset = w.recoilKick

        val weaponSkin = GameCatalog.weaponSkinById(shooter.weaponSkinId)
        val tracerColor = Color(weaponSkin.tracerTintHex ?: w.tracerColorHex)

        val muzzleX = shooter.x + cos(shooter.aimAngle) * (w.barrelLength + 8f)
        val muzzleY = shooter.y + sin(shooter.aimAngle) * (w.barrelLength + 8f)

        repeat(w.pellets) {
            val spread = (rng.nextFloat() * 2f - 1f) * w.spreadRad
            val angle = shooter.aimAngle + spread
            val vx = cos(angle) * w.bulletSpeed
            val vy = sin(angle) * w.bulletSpeed
            projectiles += Projectile(
                x = muzzleX,
                y = muzzleY,
                prevX = muzzleX,
                prevY = muzzleY,
                vx = vx,
                vy = vy,
                damage = w.damage,
                ownerId = shooter.id,
                ownerTeamId = shooter.teamId,
                color = tracerColor,
                life = (w.range / w.bulletSpeed) + 0.08f,
                maxRange = w.range,
                isSniper = w == WeaponId.PADMA_SNIPER
            )
        }

        gunfirePings += GunfirePing(shooter.x, shooter.y, life = 1.4f)
        if (shooter.isPlayer) {
            screenShake = (screenShake + w.recoilKick * 0.9f).coerceAtMost(9f)
            soundEngine.playShot(w, 1f)
        } else {
            val d = dist(shooter.x, shooter.y, player.x, player.y)
            if (d < 680f) {
                soundEngine.playShot(w, ((1f - d / 680f) * 0.55f).coerceAtLeast(0.08f))
            }
        }
        if (slot.magAmmo == 0 && slot.reserveAmmo > 0) {
            triggerReload(shooter)
        }
    }

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.prevX = p.x
            p.prevY = p.y
            val stepX = p.vx * dt
            val stepY = p.vy * dt
            p.x += stepX
            p.y += stepY
            p.traveled += sqrt(stepX * stepX + stepY * stepY)
            p.life -= dt

            if (p.life <= 0f || p.traveled >= p.maxRange ||
                p.x < 0f || p.x > WORLD_SIZE || p.y < 0f || p.y > WORLD_SIZE
            ) {
                it.remove()
                continue
            }

            var hitSolid = false
            for (b in worldMap.buildings) {
                if (p.x in (b.rect.left - 4f)..(b.rect.right + 4f) &&
                    p.y in (b.rect.top - 4f)..(b.rect.bottom + 4f)
                ) {
                    if (b.walls.any { it.contains(p.x, p.y) }) {
                        hitSolid = true
                        break
                    }
                }
            }
            if (!hitSolid) {
                for (obs in worldMap.obstacles) {
                    if (obs.isRect) {
                        if (p.x in (obs.x - obs.halfW)..(obs.x + obs.halfW) &&
                            p.y in (obs.y - obs.halfH)..(obs.y + obs.halfH)
                        ) {
                            hitSolid = true
                            break
                        }
                    } else if (dist(p.x, p.y, obs.x, obs.y) < obs.radius * 0.72f) {
                        hitSolid = true
                        break
                    }
                }
            }
            if (hitSolid) {
                spawnBurst(p.x, p.y, Color(0xFFFDE68A), 4)
                it.remove()
                continue
            }

            var hitTarget = false
            for (c in combatants) {
                if (!c.alive || !c.isGrounded || c.id == p.ownerId || c.teamId == p.ownerTeamId) continue
                if (c.dashTimer > 0.08f) continue
                if (dist(p.x, p.y, c.x, c.y) <= PLAYER_RADIUS + 4f) {
                    val attacker = combatants.firstOrNull { it.id == p.ownerId }
                    applyDamage(c, p.damage, attacker, ignoreArmor = false, showNumber = attacker?.isPlayer == true || c.isPlayer)
                    hitTarget = true
                    break
                }
            }
            if (hitTarget) {
                it.remove()
            }
        }
    }

    private fun applyDamage(
        victim: Combatant,
        rawDamage: Float,
        attacker: Combatant?,
        ignoreArmor: Boolean,
        showNumber: Boolean
    ) {
        if (!victim.alive) return
        var dmg = rawDamage
        if (!ignoreArmor && victim.armor > 0f) {
            val absorbRatio = when (victim.armorTier) {
                3 -> 0.58f
                2 -> 0.45f
                else -> 0.30f
            }
            val absorbed = (dmg * absorbRatio).coerceAtMost(victim.armor)
            victim.armor = (victim.armor - absorbed).coerceAtLeast(0f)
            dmg -= absorbed
        }

        victim.health = (victim.health - dmg).coerceAtLeast(0f)
        victim.hitFlashTimer = 0.14f
        if (attacker != null) {
            victim.lastHitById = attacker.id
            attacker.damageDealt += rawDamage
            if (attacker.isPlayer) {
                hitMarkerTimer = 0.14f
                soundEngine.playHitMarker()
            }
        }
        if (victim.isPlayer) {
            screenShake = (screenShake + 4.5f).coerceAtMost(11f)
        }

        if (showNumber && rawDamage >= 1f) {
            val numColor = if (victim.armor > 0f && !ignoreArmor) Color(0xFF38BDF8) else Color(0xFFFFD54F)
            damageNumbers += DamageNumber(
                x = victim.x + (rng.nextFloat() * 18f - 9f),
                y = victim.y - 20f,
                value = rawDamage.toInt().coerceAtLeast(1),
                color = numColor,
                life = 0.68f
            )
            spawnBurst(victim.x, victim.y, if (victim.isPlayer) Color(0xFFEF4444) else Color(0xFFFF6B00), 5)
        }

        if (victim.health <= 0f) {
            victim.alive = false
            spawnBurst(victim.x, victim.y, Color(0xFFFF6B00), 16)
            lootItems += LootItem(nextLootId++, victim.x - 10f, victim.y, LootKind.MEDKIT)
            lootItems += LootItem(nextLootId++, victim.x + 14f, victim.y + 8f, LootKind.AMMO, amount = 30)

            val killerName = attacker?.name ?: "SAFE ZONE"
            val weaponCode = attacker?.activeSlot?.weapon?.category ?: "ZONE"
            if (attacker != null && attacker.id != victim.id) {
                attacker.kills++
                if (attacker.isPlayer) soundEngine.playElimination()
            }
            killFeed.addFirst(
                KillFeedEntry(
                    killerName = killerName,
                    victimName = victim.name,
                    weaponCode = weaponCode,
                    killerIsPlayer = attacker?.isPlayer == true,
                    timestamp = worldTime
                )
            )
            while (killFeed.size > 5) killFeed.removeLast()
        }
    }

    private fun updateSafeZone(dt: Float) {
        safeZone.timer -= dt
        if (!safeZone.shrinking) {
            if (safeZone.timer <= 0f) {
                safeZone.shrinking = true
                safeZone.startCenterX = safeZone.centerX
                safeZone.startCenterY = safeZone.centerY
                safeZone.startRadius = safeZone.radius
                safeZone.timer = when (safeZone.phase) {
                    1 -> 28f
                    2 -> 24f
                    3 -> 20f
                    else -> 16f
                }
            }
        } else {
            val totalShrink = when (safeZone.phase) {
                1 -> 28f
                2 -> 24f
                3 -> 20f
                else -> 16f
            }
            val progress = (1f - (safeZone.timer / totalShrink)).coerceIn(0f, 1f)
            safeZone.centerX = safeZone.startCenterX + (safeZone.nextCenterX - safeZone.startCenterX) * progress
            safeZone.centerY = safeZone.startCenterY + (safeZone.nextCenterY - safeZone.startCenterY) * progress
            safeZone.radius = safeZone.startRadius + (safeZone.nextRadius - safeZone.startRadius) * progress

            if (safeZone.timer <= 0f) {
                safeZone.phase++
                safeZone.shrinking = false
                safeZone.damagePerSec = when (safeZone.phase) {
                    2 -> 3.5f
                    3 -> 5.5f
                    4 -> 9.0f
                    else -> 14.0f
                }
                safeZone.timer = 18f
                val shrinkFactor = when (safeZone.phase) {
                    2 -> 0.56f
                    3 -> 0.48f
                    4 -> 0.38f
                    else -> 0.15f
                }
                val newR = (safeZone.radius * shrinkFactor).coerceAtLeast(36f)
                val shiftA = rng.nextFloat() * 6.283f
                val maxShift = (safeZone.radius - newR) * 0.45f
                safeZone.nextCenterX = (safeZone.centerX + cos(shiftA) * maxShift).coerceIn(240f, WORLD_SIZE - 240f)
                safeZone.nextCenterY = (safeZone.centerY + sin(shiftA) * maxShift).coerceIn(240f, WORLD_SIZE - 360f)
                safeZone.nextRadius = newR
            }
        }
    }

    private fun checkMatchEnd() {
        val aliveTeams = combatants.filter { it.alive }.map { it.teamId }.distinct()
        val aliveCount = combatants.count { it.alive }

        if (!player.alive) {
            phase = GamePhase.ELIMINATED
            finalRank = (aliveCount + 1).coerceIn(2, PARTICIPANT_COUNT)
            finalizeResult()
            soundEngine.playUiClick()
        } else if (aliveTeams.size <= 1 && aliveTeams.contains(player.teamId)) {
            phase = GamePhase.VICTORY
            finalRank = 1
            finalizeResult()
            soundEngine.playVictory()
        }
    }

    private fun finalizeResult() {
        if (computedResult != null) return
        val survivalSec = matchElapsed.toInt().coerceAtLeast(1)
        val placementBonusCoins = when (finalRank) {
            1 -> 260
            in 2..3 -> 160
            in 4..6 -> 100
            in 7..12 -> 60
            else -> 30
        }
        val gemsEarned = when (finalRank) {
            1 -> 25 + player.kills * 2
            in 2..3 -> 15 + player.kills
            in 4..6 -> 8
            else -> 3
        }.coerceIn(0, 80)
        val rpDelta = when (finalRank) {
            1 -> 45 + player.kills * 5
            in 2..3 -> 28 + player.kills * 4
            in 4..6 -> 15 + player.kills * 3
            in 7..10 -> 6 + player.kills * 2
            in 11..15 -> -6 + player.kills * 2
            else -> -18 + player.kills
        }.coerceIn(-40, 100)

        val coins = (placementBonusCoins + player.kills * 35).coerceIn(10, 1800)
        val xp = (placementBonusCoins + player.kills * 50 + (survivalSec / 5)).coerceIn(25, 2400)
        val result = MatchResultPayload(
            mode = mode,
            rank = finalRank,
            kills = player.kills,
            damage = player.damageDealt.toInt().coerceIn(0, 50000),
            survivalSeconds = survivalSec.coerceIn(0, 3600),
            coinsEarned = coins,
            gemsEarned = gemsEarned,
            rpDelta = rpDelta,
            xpEarned = xp
        )
        computedResult = result
        transport?.onMatchEnded(result)
    }

    // --- PLAYER ACTIONS ---
    fun switchWeaponSlot(slotIndex: Int) {
        if (slotIndex !in 0..2 || !player.alive || !player.isGrounded) return
        if (player.slots[slotIndex] == null) return
        if (player.activeSlotIndex != slotIndex) {
            player.activeSlotIndex = slotIndex
            player.isReloading = false
            soundEngine.playUiClick()
        }
    }

    fun triggerEmote(emoteId: String) {
        if (!player.alive || !player.isGrounded) return
        val em = GameCatalog.emoteById(emoteId)
        player.activeEmoteEmoji = em.emoji
        player.emoteTimer = 2.6f
        spawnBurst(player.x, player.y, em.accentColor, 8)
        soundEngine.playUiClick()
    }

    fun triggerReload(c: Combatant = player) {
        if (!c.alive || !c.isGrounded || c.isReloading) return
        val slot = c.activeSlot
        if (slot.magAmmo >= slot.weapon.magSize || slot.reserveAmmo <= 0) return
        c.isReloading = true
        c.reloadTimer = slot.weapon.reloadSeconds * c.reloadFactor
        c.isHealing = false
        if (c.isPlayer) soundEngine.playReload()
    }

    private fun completeReload(c: Combatant) {
        val slot = c.activeSlot
        val needed = slot.weapon.magSize - slot.magAmmo
        val take = needed.coerceAtMost(slot.reserveAmmo)
        slot.magAmmo += take
        slot.reserveAmmo -= take
        c.isReloading = false
    }

    fun triggerHeal(c: Combatant = player) {
        if (!c.alive || !c.isGrounded || c.isHealing || c.medkits <= 0 || c.health >= c.maxHealth) return
        c.isHealing = true
        c.healTimer = 2.6f
        c.isReloading = false
        if (c.isPlayer) soundEngine.playUiClick()
    }

    fun triggerDash() {
        if (!player.alive || !player.isGrounded || player.dashCooldown > 0f || player.dashTimer > 0f) return
        val mx = inputMoveX
        val my = inputMoveY
        val len = sqrt(mx * mx + my * my)
        if (len > 0.15f) {
            player.dashDirX = mx / len
            player.dashDirY = my / len
        } else {
            player.dashDirX = cos(player.aimAngle)
            player.dashDirY = sin(player.aimAngle)
        }
        player.dashTimer = 0.22f
        player.dashCooldown = 3.2f
        spawnBurst(player.x, player.y, Color(0xFF38BDF8), 8)
        soundEngine.playDash()
    }

    fun tryManualPickup() {
        if (!player.alive || !player.isGrounded) return
        val crate = supplyCrates.firstOrNull { !it.opened && dist(player.x, player.y, it.x, it.y) < 62f }
        if (crate != null) {
            crate.opened = true
            spawnBurst(crate.x, crate.y, Color(0xFFFFB800), 16)
            soundEngine.playLoot()
            val dropWeapon = if (crate.tier >= 3) WeaponId.PADMA_SNIPER else listOf(WeaponId.A71_RIFLE, WeaponId.SUNDARBAN_SHOTGUN).random(rng)
            lootItems += LootItem(nextLootId++, crate.x - 20f, crate.y + 8f, LootKind.WEAPON, weapon = dropWeapon)
            lootItems += LootItem(nextLootId++, crate.x + 20f, crate.y + 8f, if (crate.tier >= 3) LootKind.ARMOR_LV3 else LootKind.ARMOR_LV2)
            lootItems += LootItem(nextLootId++, crate.x, crate.y - 18f, LootKind.MEDKIT)
            lootItems += LootItem(nextLootId++, crate.x, crate.y + 24f, LootKind.AMMO, amount = 45)
            return
        }

        val item = lootItems.firstOrNull { !it.collected && dist(player.x, player.y, it.x, it.y) < 58f } ?: return
        applyLootPickup(player, item)
        soundEngine.playLoot()
    }

    private fun autoCollectPassiveAmmo(c: Combatant) {
        for (item in lootItems) {
            if (item.collected) continue
            if (item.kind == LootKind.AMMO || item.kind == LootKind.MEDKIT) {
                if (dist(c.x, c.y, item.x, item.y) < 34f) {
                    applyLootPickup(c, item)
                    if (c.isPlayer) soundEngine.playLoot()
                }
            }
        }
    }

    private fun botTryPickupLoot(bot: Combatant) {
        for (item in lootItems) {
            if (item.collected) continue
            if (dist(bot.x, bot.y, item.x, item.y) < 36f) {
                applyLootPickup(bot, item)
                break
            }
        }
    }

    private fun applyLootPickup(c: Combatant, item: LootItem) {
        item.collected = true
        when (item.kind) {
            LootKind.AMMO -> {
                val add = (item.amount * c.ammoMultiplier).toInt()
                c.slots[0]?.let { it.reserveAmmo += add }
                c.slots[1]?.let { it.reserveAmmo += add / 2 }
                c.slots[2]?.let { it.reserveAmmo += 15 }
            }
            LootKind.MEDKIT -> {
                val maxMeds = 2 + c.backpackLevel * 2
                c.medkits = (c.medkits + 1).coerceAtMost(maxMeds)
            }
            LootKind.ARMOR_LV1 -> if (c.armorTier <= 1) {
                c.armorTier = 1; c.armor = c.armor.coerceAtLeast(50f)
            }
            LootKind.ARMOR_LV2 -> if (c.armorTier <= 2) {
                c.armorTier = 2; c.armor = c.armor.coerceAtLeast(75f)
            }
            LootKind.ARMOR_LV3 -> {
                c.armorTier = 3; c.armor = 100f
            }
            LootKind.BACKPACK -> {
                c.backpackLevel = (c.backpackLevel + 1).coerceAtMost(3)
            }
            LootKind.WEAPON -> {
                val w = item.weapon ?: return
                val targetSlot = if (c.slots[0] == null) 0 else if (c.slots[1] == null) 1 else c.activeSlotIndex.coerceAtMost(1)
                c.slots[targetSlot] = WeaponSlot(w, w.magSize, w.ammoPickupAmount)
                if (c.isPlayer && c.activeSlotIndex == targetSlot) {
                    c.isReloading = false
                }
            }
        }
    }

    private fun nearbyLootPrompt(): String? {
        if (!player.isGrounded) return null
        val nearCrate = supplyCrates.firstOrNull { !it.opened && dist(player.x, player.y, it.x, it.y) < 62f }
        if (nearCrate != null) return "CRATE"
        val item = lootItems.firstOrNull { !it.collected && dist(player.x, player.y, it.x, it.y) < 58f } ?: return null
        return when (item.kind) {
            LootKind.WEAPON -> item.weapon?.category ?: "GUN"
            LootKind.AMMO -> "AMMO"
            LootKind.ARMOR_LV1 -> "VEST L1"
            LootKind.ARMOR_LV2 -> "VEST L2"
            LootKind.ARMOR_LV3 -> "VEST L3"
            LootKind.MEDKIT -> "MEDKIT"
            LootKind.BACKPACK -> "PACK +"
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        if (particles.size > 160) return
        repeat(count) {
            val a = rng.nextFloat() * 6.283f
            val sp = 45f + rng.nextFloat() * 140f
            particles += Particle(
                x = x, y = y,
                vx = cos(a) * sp,
                vy = sin(a) * sp,
                color = color,
                size = 3f + rng.nextFloat() * 4f,
                life = 0.25f + rng.nextFloat() * 0.25f,
                maxLife = 0.5f
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val pt = it.next()
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.vx *= 0.90f
            pt.vy *= 0.90f
            pt.life -= dt
            if (pt.life <= 0f) it.remove()
        }
    }

    private fun updateDamageNumbers(dt: Float) {
        val it = damageNumbers.iterator()
        while (it.hasNext()) {
            val dn = it.next()
            dn.y -= 36f * dt
            dn.life -= dt
            if (dn.life <= 0f) it.remove()
        }
    }

    private fun updatePings(dt: Float) {
        val it = gunfirePings.iterator()
        while (it.hasNext()) {
            val ping = it.next()
            ping.life -= dt
            if (ping.life <= 0f) it.remove()
        }
        while (gunfirePings.size > 16) gunfirePings.removeAt(0)
    }

    fun buildHudSnapshot(fps: Int): MatchHudSnapshot {
        val aliveCount = combatants.count { it.alive }
        val onPlaneCount = combatants.count { it.alive && it.dropState == DropState.ON_PLANE }
        val distZone = dist(player.x, player.y, safeZone.centerX, safeZone.centerY)
        val activeSlotObj = player.activeSlot
        val reloadFrac = if (player.isReloading) {
            (1f - (player.reloadTimer / (activeSlotObj.weapon.reloadSeconds * player.reloadFactor))).coerceIn(0f, 1f)
        } else 0f
        val healFrac = if (player.isHealing) {
            (1f - (player.healTimer / 2.6f)).coerceIn(0f, 1f)
        } else 0f

        return MatchHudSnapshot(
            phase = phase,
            countdownSeconds = kotlin.math.ceil(countdownTimer.toDouble()).toInt().coerceAtLeast(1),
            mode = mode,
            aliveCount = aliveCount,
            onPlaneCount = onPlaneCount,
            dropState = player.dropState,
            altitudePercent = (player.altitude * 100f).toInt().coerceIn(0, 100),
            planeProgress = flightPath.progress.coerceIn(0f, 1f),
            kills = player.kills,
            damageDealt = player.damageDealt.toInt(),
            survivalSeconds = matchElapsed.toInt(),
            health = player.health.toInt(),
            maxHealth = player.maxHealth.toInt(),
            armor = player.armor.toInt(),
            armorTier = player.armorTier,
            medkits = player.medkits,
            backpackLevel = player.backpackLevel,
            activeSlot = player.activeSlotIndex,
            slots = player.slots.map {
                HudWeaponSlotState(it?.weapon, it?.magAmmo ?: 0, it?.reserveAmmo ?: 0)
            },
            isReloading = player.isReloading,
            reloadProgress = reloadFrac,
            isHealing = player.isHealing,
            healProgress = healFrac,
            dashCooldownFraction = (player.dashCooldown / 3.2f).coerceIn(0f, 1f),
            zoneTimer = safeZone.timer.toInt().coerceAtLeast(0),
            zoneShrinking = safeZone.shrinking,
            outsideSafeZone = player.isGrounded && distZone > safeZone.radius,
            currentZone = worldMap.zoneAt(player.x, player.y),
            nearLootLabel = nearbyLootPrompt(),
            killFeed = killFeed.toList(),
            fps = fps,
            rank = finalRank,
            matchResult = computedResult,
            inWater = player.inWater
        )
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    private fun absFloat(v: Float): Float = if (v < 0f) -v else v
}
