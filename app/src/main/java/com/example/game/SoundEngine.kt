package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.WeaponId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained synthesized PCM audio engine for zero-latency crisp SFX & subtle tactical ambient pulse.
 * No external audio downloads required; fully obeys Settings volume controls.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.45f

    private val rifleBuf = synthShot(durationMs = 95, baseFreq = 190f, noiseMix = 0.65f, decay = 28f)
    private val smgBuf = synthShot(durationMs = 60, baseFreq = 310f, noiseMix = 0.55f, decay = 40f)
    private val shotgunBuf = synthShot(durationMs = 175, baseFreq = 110f, noiseMix = 0.82f, decay = 18f)
    private val sniperBuf = synthShot(durationMs = 240, baseFreq = 135f, noiseMix = 0.72f, decay = 14f)
    private val pistolBuf = synthShot(durationMs = 75, baseFreq = 380f, noiseMix = 0.45f, decay = 36f)
    private val reloadBuf = synthToneBurst(listOf(620f to 35, 980f to 45), gapMs = 40)
    private val stepBuf = synthShot(durationMs = 35, baseFreq = 120f, noiseMix = 0.45f, decay = 55f)
    private val hitBuf = synthToneBurst(listOf(1480f to 28), gapMs = 0)
    private val killBuf = synthToneBurst(listOf(587f to 65, 880f to 95, 1175f to 130), gapMs = 15)
    private val lootBuf = synthToneBurst(listOf(523f to 45, 784f to 75), gapMs = 10)
    private val dashBuf = synthShot(durationMs = 130, baseFreq = 260f, noiseMix = 0.7f, decay = 16f)
    private val uiBuf = synthToneBurst(listOf(720f to 22), gapMs = 0)
    private val victoryBuf = synthToneBurst(listOf(523f to 110, 659f to 110, 784f to 140, 1046f to 260), gapMs = 30)

    fun playShot(weapon: WeaponId, volumeScale: Float = 1f) {
        val buf = when (weapon) {
            WeaponId.A71_RIFLE -> rifleBuf
            WeaponId.BENGAL_SMG -> smgBuf
            WeaponId.SUNDARBAN_SHOTGUN -> shotgunBuf
            WeaponId.PADMA_SNIPER -> sniperBuf
            WeaponId.DELTA_PISTOL -> pistolBuf
        }
        playBuffer(buf, sfxVolume * volumeScale)
    }

    fun playReload() = playBuffer(reloadBuf, sfxVolume * 0.7f)
    fun playStep() = playBuffer(stepBuf, sfxVolume * 0.16f)
    fun playHitMarker() = playBuffer(hitBuf, sfxVolume * 0.5f)
    fun playElimination() = playBuffer(killBuf, sfxVolume * 0.75f)
    fun playLoot() = playBuffer(lootBuf, sfxVolume * 0.6f)
    fun playDash() = playBuffer(dashBuf, sfxVolume * 0.45f)
    fun playUiClick() = playBuffer(uiBuf, sfxVolume * 0.35f)
    fun playVictory() = playBuffer(victoryBuf, sfxVolume * 0.85f)

    fun startAmbient() {
        if (musicJob?.isActive == true) return
        val pulse = synthAmbientPulse()
        musicJob = scope.launch {
            while (isActive) {
                val vol = musicVolume
                if (vol > 0.02f) {
                    playBuffer(pulse, vol * 0.22f)
                }
                delay(2400L)
            }
        }
    }

    fun stopAmbient() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        stopAmbient()
        scope.cancel()
    }

    private fun playBuffer(pcm: ShortArray, vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        if (clamped < 0.01f) return
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes((pcm.size * 2).coerceAtLeast(2048))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(clamped)
                track.play()
                val ms = (pcm.size * 1000L / sampleRate) + 45L
                delay(ms)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore transient audio focus errors on headless devices
            }
        }
    }

    private fun synthShot(durationMs: Int, baseFreq: Float, noiseMix: Float, decay: Float): ShortArray {
        val n = (sampleRate * durationMs) / 1000
        val out = ShortArray(n)
        val rng = Random(42)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val tone = sin(2.0 * PI * baseFreq * (1.0 - t * 2.5).coerceAtLeast(0.3) * t).toFloat()
            val noise = rng.nextFloat() * 2f - 1f
            val s = (tone * (1f - noiseMix) + noise * noiseMix) * env
            out[i] = (s.coerceIn(-1f, 1f) * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthToneBurst(notes: List<Pair<Float, Int>>, gapMs: Int): ShortArray {
        val gapSamples = (sampleRate * gapMs) / 1000
        val total = notes.sumOf { (sampleRate * it.second) / 1000 + gapSamples }
        val out = ShortArray(total.coerceAtLeast(1))
        var cursor = 0
        for ((freq, ms) in notes) {
            val n = (sampleRate * ms) / 1000
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val fadeIn = (i / 60f).coerceAtMost(1f)
                val fadeOut = ((n - i) / 140f).coerceAtMost(1f)
                val s = sin(2.0 * PI * freq * t).toFloat() * fadeIn * fadeOut * 0.7f
                if (cursor + i < out.size) {
                    out[cursor + i] = (s * 24000f).toInt().toShort()
                }
            }
            cursor += n + gapSamples
        }
        return out
    }

    private fun synthAmbientPulse(): ShortArray {
        val durationMs = 2000
        val n = (sampleRate * durationMs) / 1000
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (i.toFloat() / n)).toFloat()
            val bass = sin(2.0 * PI * 55.0 * t).toFloat() * 0.65f
            val fifth = sin(2.0 * PI * 82.4 * t).toFloat() * 0.35f
            out[i] = ((bass + fifth) * env * 14000f).toInt().toShort()
        }
        return out
    }
}
