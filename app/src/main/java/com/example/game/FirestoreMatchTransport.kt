package com.example.game

import com.example.data.MatchResultPayload
import com.example.data.MultiplayerRepository
import com.example.data.RoomPlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Phase 2 live Firestore transport wired directly into GameEngine.
 * Throttles local player position/aim/shot updates to ~10 Hz so the 60 FPS loop never stalls.
 */
class FirestoreMatchTransport(
    private val roomId: String,
    private val myUid: String,
    private val repo: MultiplayerRepository,
    private val scope: CoroutineScope,
    private val stateProvider: () -> Combatant?
) : MatchTransport {

    private var lastPushMs: Long = 0L
    private var fireSeqCounter: Long = 0L
    private var wasFiring: Boolean = false
    private var lastAlive: Boolean = true

    override fun sendInput(moveX: Float, moveY: Float, aimAngle: Float, firing: Boolean) {
        val c = stateProvider() ?: return
        val now = System.currentTimeMillis()
        val shotEdge = firing && !wasFiring
        val deathEdge = !c.alive && lastAlive
        wasFiring = firing
        lastAlive = c.alive

        if (shotEdge || c.muzzleFlashTimer > 0.03f) {
            fireSeqCounter++
        }

        val intervalMs = if (shotEdge || deathEdge) 0L else 100L
        if (now - lastPushMs < intervalMs) return
        lastPushMs = now

        val snapX = c.x
        val snapY = c.y
        val snapAim = aimAngle
        val snapHp = c.health
        val snapArmor = c.armor
        val snapAlive = c.alive
        val snapWeapon = c.activeSlot.weapon.category
        val snapKills = c.kills
        val snapSeq = fireSeqCounter

        scope.launch(Dispatchers.IO) {
            repo.syncPlayerLiveState(
                roomId = roomId,
                x = snapX,
                y = snapY,
                aimAngle = snapAim,
                health = snapHp,
                armor = snapArmor,
                alive = snapAlive,
                weaponCode = snapWeapon,
                kills = snapKills,
                firing = firing,
                fireSeq = snapSeq
            )
        }
    }

    override fun onMatchEnded(result: MatchResultPayload) {
        val winner = if (result.rank == 1) myUid else ""
        scope.launch(Dispatchers.IO) {
            repo.syncPlayerLiveState(
                roomId = roomId,
                x = stateProvider()?.x ?: 0f,
                y = stateProvider()?.y ?: 0f,
                aimAngle = stateProvider()?.aimAngle ?: 0f,
                health = stateProvider()?.health ?: 0f,
                armor = stateProvider()?.armor ?: 0f,
                alive = result.rank == 1,
                weaponCode = stateProvider()?.activeSlot?.weapon?.category ?: "AR",
                kills = result.kills,
                firing = false,
                fireSeq = fireSeqCounter
            )
            if (result.rank == 1) {
                repo.markRoomFinished(roomId, winner)
            }
        }
    }

    fun applyRemoteSnapshots(engine: GameEngine, players: List<RoomPlayerState>) {
        engine.applyRemotePlayers(players, myUid)
    }
}
