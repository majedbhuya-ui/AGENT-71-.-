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

    lateinit var player: Combatant
        private set

    var phase: GamePhase = GamePhase.COUNTDOWN
        private set
    var countdownTimer: Float = 3.0f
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
        val (loot, crates) = MapGenerator.generateLoot(worldMap, mapSeed + 99L)
        lootItems += loot
        supplyCrates += crates
        spawnParticipants()
        initSafeZone()
        cameraX = player.x
        cameraY = player.y
    }

    fun attachTransport(newTransport: MatchTransport) {
        transport = newTransport
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    private fun initSafeZone() {
        val offsetAngle = rng.nextFloat() * 6.283f
        val offsetDist = 280f + rng.nextFloat() * 400f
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
        safeZone.timer = 24f
        safeZone.shrinking = false
        safeZone.damagePerSec = 2.0f
    }

    private fun spawnParticipants() {
        val botNames = listOf(
            "Tiger", "Padma", "Hawk", "Meghna", "Scorpion", "Viper", "Delta", "Ranger",
            "Ghost", "Shadow", "Cobra", "Falcon", "Hunter", "Storm", "Wolf", "Blade",
            "Kite", "Sundar", "Dhaka", "Breeze", "Monsoon", "Titan", "Nova", "Rook",
            "Mantis", "Jackal", "Pulse", "Spectre", "Orion", "Lynx", "Apex", "Raptor"
        )
        val skinPool = GameCatalog.agentSkins.map { it.id }

        // Spawn player near a rich central landmark (never inside water/buildings)
        val myRosterEntry = remoteRoster.firstOrNull { myUid.isNotEmpty() && it.playerId == myUid }
        val localTeamId = myRosterEntry?.teamId?.toInt()?.coerceIn(1, 16) ?: 1
        val rosterIndex = if (myRosterEntry != null) remoteRoster.indexOf(myRosterEntry).coerceAtLeast(0) else 0

        val spawnAnchors = listOf(
            Pair(WORLD_SIZE * 0.50f, WORLD_SIZE * 0.30f),
            Pair(WORLD_SIZE * 0.36f, WORLD_SIZE * 0.28f),
            Pair(WORLD_SIZE * 0.64f, WORLD_SIZE * 0.28f),
            Pair(WORLD_SIZE * 0.34f, WORLD_SIZE * 0.62f),
            Pair(WORLD_SIZE * 0.66f, WORLD_SIZE * 0.62f),
            Pair(WORLD_SIZE * 0.50f, WORLD_SIZE * 0.68f),
            Pair(WORLD_SIZE * 0.26f, WORLD_SIZE * 0.42f),
            Pair(WORLD_SIZE * 0.74f, WORLD_SIZE * 0.42f)
        )
        val localAnchor = spawnAnchors[rosterIndex % spawnAnchors.size]
        val (px, py) = findSafeSpawn(
            prefX = localAnchor.first + (rng.nextFloat() * 120f - 60f),
            prefY = localAnchor.second + (rng.nextFloat() * 120f - 60f)
        )
        player = Combatant(
            id = 1,
            name = playerName,
            isPlayer = true,
            isBot = false,
            teamId = localTeamId,
            x = px,
            y = py,
            aimAngle = 0f,
            medkits = 2,
            armor = 25f,
            armorTier = 1,
            skinId = playerSkinId,
            weaponSkinId = playerWeaponSkinId
        )
        player.slots[0] = WeaponSlot(WeaponId.A71_RIFLE, WeaponId.A71_RIFLE.magSize, 60)
        player.slots[1] = WeaponSlot(WeaponId.BENGAL_SMG, WeaponId.BENGAL_SMG.magSize, 72)
        player.slots[2] = WeaponSlot(WeaponId.DELTA_PISTOL, WeaponId.DELTA_PISTOL.magSize, 45)
        combatants += player

        var nextId = 2

        // Spawn live online human players from room roster (excluding local player)
        val isOnlineMatch = remoteRoster.isNotEmpty()
        remoteRoster.forEachIndexed { idx, rp ->
            if (myUid.isNotEmpty() && rp.playerId == myUid) return@forEachIndexed
            val anchor = spawnAnchors[idx % spawnAnchors.size]
            val (rx, ry) = findSafeSpawn(
                prefX = anchor.first + (idx % 3 - 1) * 40f,
                prefY = anchor.second + (idx % 2) * 35f
            )
            val remote = Combatant(
                id = nextId++,
                name = rp.displayName.ifBlank { "Agent" },
                isPlayer = false,
                isBot = false,
                isRemoteHuman = true,
                remoteUid = rp.playerId,
                teamId = rp.teamId.toInt().coerceIn(1, 16),
                x = rx,
                y = ry,
                aimAngle = rp.aimAngle.toFloat(),
                armor = rp.armor.toFloat().coerceIn(0f, 100f),
                armorTier = if (rp.armor >= 70.0) 3 else if (rp.armor >= 45.0) 2 else 1,
                skinId = rp.skinId,
                weaponSkinId = rp.weaponSkinId,
                netTargetX = rx,
                netTargetY = ry,
                netTargetAim = rp.aimAngle.toFloat(),
                netLastFireSeq = rp.fireSeq
            )
            remote.slots[0] = WeaponSlot(WeaponId.A71_RIFLE, WeaponId.A71_RIFLE.magSize, 90)
            remote.slots[1] = WeaponSlot(WeaponId.BENGAL_SMG, WeaponId.BENGAL_SMG.magSize, 72)
            remote.slots[2] = WeaponSlot(WeaponId.DELTA_PISTOL, WeaponId.DELTA_PISTOL.magSize, 45)
            combatants += remote
        }

        if (!fillWithBots && isOnlineMatch) {
            return
        }

        // Add AI teammates for offline DUO / SQUAD clearly marked [BOT]
        val existingAllyCount = combatants.count { it.teamId == localTeamId }
        val teammateCount = (mode.teamSize - existingAllyCount).coerceAtLeast(0)
        repeat(teammateCount) { idx ->
            val (tx, ty) = findSafeSpawn(px + (idx + 1) * 58f, py + 28f * (if (idx % 2 == 0) 1 else -1))
            val ally = Combatant(
                id = nextId++,
                name = "[BOT] Ally_${idx + 1}",
                isPlayer = false,
                isBot = true,
                teamId = localTeamId,
                x = tx,
                y = ty,
                armor = 25f,
                armorTier = 1,
                skinId = skinPool.random(rng)
            )
            ally.slots[0] = WeaponSlot(WeaponId.A71_RIFLE, WeaponId.A71_RIFLE.magSize, 90)
            combatants += ally
        }

        // Fill remaining slots up to 50 total combatants (or fewer in compact online rooms)
        val targetTotal = if (isOnlineMatch) PARTICIPANT_COUNT.coerceAtLeast(combatants.size) else PARTICIPANT_COUNT
        var teamCounter = (combatants.maxOfOrNull { it.teamId } ?: 1) + 1
        var squadFill = 0
        while (combatants.size < targetTotal) {
            val sx = rng.nextFloat() * (WORLD_SIZE - 420f) + 210f
            val sy = rng.nextFloat() * (WORLD_SIZE - 560f) + 180f
            val (bx, by) = findSafeSpawn(sx, sy)
            val distToPlayer = dist(bx, by, px, py)
            if (distToPlayer < 260f) continue

            val label = "[BOT] ${botNames[(nextId + rng.nextInt(botNames.size)) % botNames.size]}_${rng.nextInt(10, 99)}"
            val bot = Combatant(
                id = nextId++,
                name = label,
                isPlayer = false,
                isBot = true,
                teamId = teamCounter,
                x = bx,
                y = by,
                armor = if (rng.nextFloat() < 0.35f) 30f else 0f,
                armorTier = if (rng.nextFloat() < 0.35f) 1 else 0,
                skinId = skinPool.random(rng)
            )
            val starterWeapon = listOf(WeaponId.A71_RIFLE, WeaponId.BENGAL_SMG, WeaponId.SUNDARBAN_SHOTGUN, WeaponId.DELTA_PISTOL).random(rng)
            bot.slots[0] = WeaponSlot(starterWeapon, starterWeapon.magSize, starterWeapon.magSize * 3)
            combatants += bot

            squadFill++
            if (squadFill >= mode.teamSize) {
                squadFill = 0
                teamCounter++
            }
        }
    }

    private fun findSafeSpawn(prefX: Float, prefY: Float): Pair<Float, Float> {
        var x = prefX.coerceIn(160f, WORLD_SIZE - 160f)
        var y = prefY.coerceIn(160f, WORLD_SIZE - 340f)
        repeat(16) {
            if (!worldMap.isInWater(x, y) && !worldMap.isInOcean(y) && !isInsideBuildingWall(x, y)) {
                return x to y
            }
            x = (x + rng.nextFloat() * 160f - 80f).coerceIn(160f, WORLD_SIZE - 160f)
            y = (y + rng.nextFloat() * 160f - 80f).coerceIn(160f, WORLD_SIZE - 340f)
        }
        return x to (WORLD_SIZE * 0.25f)
    }

    private fun isInsideBuildingWall(x: Float, y: Float): Boolean {
        return worldMap.buildings.any { it.rect.contains(x, y) } ||
            worldMap.obstacles.any { dist(it.x, it.y, x, y) < it.radius + PLAYER_RADIUS + 6f }
    }

    fun step(rawDt: Float) {
        if (paused) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt

        if (screenShake > 0f) screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        if (hitMarkerTimer > 0f) hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)

        when (phase) {
            GamePhase.COUNTDOWN -> {
                countdownTimer -= dt
                if (countdownTimer <= 0f) {
                    phase = GamePhase.PLAYING
                    soundEngine.playUiClick()
                }
                return
            }
            GamePhase.VICTORY, GamePhase.ELIMINATED -> {
                updateParticles(dt)
                updateDamageNumbers(dt)
                return
            }
            GamePhase.PLAYING -> Unit
        }

        matchElapsed += dt
        updateSafeZone(dt)

        // Update all combatants
        for (c in combatants) {
            if (!c.alive) continue
            updateCombatantTimers(c, dt)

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
                // Smoothly interpolate live remote human player pose from Firestore snapshots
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

            // Safe zone damage check (remote players report authoritative own health)
            if (!c.isRemoteHuman && dist(c.x, c.y, safeZone.centerX, safeZone.centerY) > safeZone.radius) {
                applyDamage(c, safeZone.damagePerSec * dt, attacker = null, ignoreArmor = true, showNumber = false)
            }
        }

        updateProjectiles(dt)
        updateParticles(dt)
        updateDamageNumbers(dt)
        updatePings(dt)

        // Smooth camera tracking slightly ahead of aim direction
        val lookAheadX = if (inputHasAim) cos(player.aimAngle) * 44f else 0f
        val lookAheadY = if (inputHasAim) sin(player.aimAngle) * 44f else 0f
        val targetCamX = player.x + lookAheadX
        val targetCamY = player.y + lookAheadY
        cameraX += (targetCamX - cameraX) * (dt * 8.5f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 8.5f).coerceAtMost(1f)

        checkMatchEnd()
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

            // Sync active weapon visual slot
            val slotIdx = when (rp.weaponCode.uppercase()) {
                "SMG" -> 1
                "PISTOL", "SIDEARM" -> 2
                else -> 0
            }
            if (remote.slots[slotIdx] != null) remote.activeSlotIndex = slotIdx

            // Trigger visual muzzle flash, tracer & distant shot SFX on new remote shot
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

            // Flip remote player to eliminated if they died on their device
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
        val baseSpeed = if (c.isHealing) 82f else 212f
        val waterFactor = if (c.inWater) 0.56f else 1.0f
        val speed = if (c.dashTimer > 0f) 520f else baseSpeed * waterFactor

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

        // Slide collision resolution
        var nx = (c.x + dx).coerceIn(48f, WORLD_SIZE - 48f)
        var ny = (c.y + dy).coerceIn(48f, WORLD_SIZE - 130f)

        val resolved = resolveWorldCollisions(nx, ny, PLAYER_RADIUS)
        c.x = resolved.first
        c.y = resolved.second
    }

    private fun resolveWorldCollisions(x: Float, y: Float, r: Float): Pair<Float, Float> {
        var cx = x
        var cy = y

        // Building wall segments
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

        // Obstacles (trees, rocks, tanks, containers)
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
        if (shooter.fireCooldown > 0f || shooter.isReloading || !shooter.alive) return
        val slot = shooter.activeSlot
        if (slot.magAmmo <= 0) {
            if (slot.reserveAmmo > 0) triggerReload(shooter)
            return
        }

        // Firing cancels healing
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

            // Building wall hit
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

            // Combatant hit
            var hitTarget = false
            for (c in combatants) {
                if (!c.alive || c.id == p.ownerId || c.teamId == p.ownerTeamId) continue
                if (c.dashTimer > 0.08f) continue // Brief dash dodge window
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
            val numColor = if (victim.armor > 0f && !ignoreArmor) Color(0xFF38BDF8) else Color(0xFFFFB800)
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
            // Drop loot crate / gear on elimination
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
            1 -> 280
            in 2..5 -> 160
            in 6..10 -> 100
            in 11..25 -> 55
            else -> 25
        }
        val coins = (placementBonusCoins + player.kills * 35).coerceIn(10, 1800)
        val xp = (placementBonusCoins + player.kills * 50 + (survivalSec / 5)).coerceIn(25, 2400)
        val result = MatchResultPayload(
            mode = mode,
            rank = finalRank,
            kills = player.kills,
            damage = player.damageDealt.toInt().coerceIn(0, 50000),
            survivalSeconds = survivalSec.coerceIn(0, 3600),
            coinsEarned = coins,
            xpEarned = xp
        )
        computedResult = result
        transport?.onMatchEnded(result)
    }

    // --- PLAYER ACTIONS ---
    fun switchWeaponSlot(slotIndex: Int) {
        if (slotIndex !in 0..2 || !player.alive) return
        if (player.slots[slotIndex] == null) return
        if (player.activeSlotIndex != slotIndex) {
            player.activeSlotIndex = slotIndex
            player.isReloading = false
            soundEngine.playUiClick()
        }
    }

    fun triggerReload(c: Combatant = player) {
        if (!c.alive || c.isReloading) return
        val slot = c.activeSlot
        if (slot.magAmmo >= slot.weapon.magSize || slot.reserveAmmo <= 0) return
        c.isReloading = true
        c.reloadTimer = slot.weapon.reloadSeconds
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
        if (!c.alive || c.isHealing || c.medkits <= 0 || c.health >= c.maxHealth) return
        c.isHealing = true
        c.healTimer = 2.6f
        c.isReloading = false
        if (c.isPlayer) soundEngine.playUiClick()
    }

    fun triggerDash() {
        if (!player.alive || player.dashCooldown > 0f || player.dashTimer > 0f) return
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
        if (!player.alive) return
        // Check supply crates first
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
        val distZone = dist(player.x, player.y, safeZone.centerX, safeZone.centerY)
        val activeSlotObj = player.activeSlot
        val reloadFrac = if (player.isReloading) {
            (1f - (player.reloadTimer / activeSlotObj.weapon.reloadSeconds)).coerceIn(0f, 1f)
        } else 0f
        val healFrac = if (player.isHealing) {
            (1f - (player.healTimer / 2.6f)).coerceIn(0f, 1f)
        } else 0f

        return MatchHudSnapshot(
            phase = phase,
            countdownSeconds = kotlin.math.ceil(countdownTimer.toDouble()).toInt().coerceAtLeast(1),
            mode = mode,
            aliveCount = aliveCount,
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
            outsideSafeZone = distZone > safeZone.radius,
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
