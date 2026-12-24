package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural PCM audio engine combining engine synthesis, tire screech,
 * road/wind ambience, synthwave background music, and triggered SFX without external assets.
 */
class SoundEngine {

    private val sampleRate = 22050
    private var running = false
    private var thread: Thread? = null

    @Volatile var sfxVolume: Float = 0.8f
    @Volatile var musicVolume: Float = 0.45f
    @Volatile var engineActive: Boolean = false
    @Volatile var paused: Boolean = false
    @Volatile var speedNorm: Float = 0f
    @Volatile var rpmNorm: Float = 0f
    @Volatile var throttle: Float = 0f
    @Volatile var driftIntensity: Float = 0f
    @Volatile var brakingIntensity: Float = 0f

    private class ActiveTone(
        val type: ToneType,
        var ageSamples: Int = 0,
        val durationSamples: Int,
        val freqStart: Float,
        val freqEnd: Float,
        val amplitude: Float,
        var phase: Float = 0f
    )

    private enum class ToneType {
        SINE, SQUARE, NOISE_CRUNCH, CHIME, FANFARE
    }

    private val pendingEvents = ConcurrentLinkedQueue<ActiveTone>()

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runAudioLoop() }, "StreetRacingX-Audio").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY - 1
            start()
        }
    }

    fun release() {
        running = false
        thread?.interrupt()
        thread = null
        pendingEvents.clear()
    }

    fun playClick() = enqueue(ToneType.SINE, 0.055f, 880f, 520f, 0.22f)

    fun playPurchase() {
        enqueue(ToneType.CHIME, 0.09f, 784f, 784f, 0.28f)
        enqueue(ToneType.CHIME, 0.18f, 1046f, 1175f, 0.28f)
    }

    fun playCoin() = enqueue(ToneType.CHIME, 0.14f, 988f, 1397f, 0.30f)

    fun playOvertake() = enqueue(ToneType.SINE, 0.16f, 520f, 880f, 0.24f)

    fun playCheckpoint() {
        enqueue(ToneType.CHIME, 0.12f, 659f, 880f, 0.32f)
        enqueue(ToneType.CHIME, 0.22f, 988f, 1319f, 0.30f)
    }

    fun playCountdownBeep(isGo: Boolean) {
        if (isGo) {
            enqueue(ToneType.SQUARE, 0.34f, 880f, 980f, 0.28f)
        } else {
            enqueue(ToneType.SINE, 0.18f, 440f, 440f, 0.28f)
        }
    }

    fun playCollision(severity: Float) {
        val amp = (0.35f + severity.coerceIn(0f, 1f) * 0.45f)
        enqueue(ToneType.NOISE_CRUNCH, 0.28f, 140f, 42f, amp)
    }

    fun playVictory() {
        enqueue(ToneType.FANFARE, 0.55f, 523.25f, 1046.5f, 0.34f)
    }

    fun playGameOver() {
        enqueue(ToneType.SQUARE, 0.48f, 260f, 95f, 0.24f)
    }

    private fun enqueue(type: ToneType, durationSec: Float, f0: Float, f1: Float, amp: Float) {
        if (!running || sfxVolume <= 0.01f) return
        if (pendingEvents.size > 12) pendingEvents.poll()
        pendingEvents.offer(
            ActiveTone(
                type = type,
                durationSamples = (durationSec * sampleRate).toInt().coerceAtLeast(1),
                freqStart = f0,
                freqEnd = f1,
                amplitude = amp
            )
        )
    }

    private fun runAudioLoop() {
        val bufferSamples = 512
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferSamples * 4)

        val track = try {
            AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (t: Throwable) {
            Log.w(TAG, "AudioTrack initialization failed; running silently", t)
            running = false
            return
        }

        val pcm = ShortArray(bufferSamples)
        val activeTones = ArrayList<ActiveTone>(16)

        var enginePhase = 0.0
        var engineSubPhase = 0.0
        var screechLp = 0f
        var windLp = 0f
        var musicSampleIdx = 0L
        var musicBassPhase = 0.0
        var musicArpPhase = 0.0

        val bassNotes = doubleArrayOf(55.0, 55.0, 43.65, 43.65, 49.0, 49.0, 61.74, 58.27) // A1-F1-G1-B1
        val arpOffsets = doubleArrayOf(220.0, 261.63, 329.63, 392.0, 329.63, 261.63, 220.0, 440.0)
        val samplesPerStep = (sampleRate * 0.125f).toInt() // ~120 BPM 16th-ish pulse

        try {
            track.play()
            while (running) {
                while (true) {
                    val next = pendingEvents.poll() ?: break
                    activeTones.add(next)
                }

                val sfxVol = sfxVolume.coerceIn(0f, 1f)
                val musVol = if (paused) musicVolume.coerceIn(0f, 1f) * 0.35f else musicVolume.coerceIn(0f, 1f)
                val playEngine = engineActive && !paused && sfxVol > 0.01f
                val rpm = rpmNorm.coerceIn(0f, 1f)
                val spd = speedNorm.coerceIn(0f, 1f)
                val thr = throttle.coerceIn(0f, 1f)
                val drift = driftIntensity.coerceIn(0f, 1f)
                val brk = brakingIntensity.coerceIn(0f, 1f)

                val engineFreq = 46.0 + rpm * 128.0 + spd * 38.0
                val engineGain = (0.06f + thr * 0.11f + rpm * 0.09f) * sfxVol

                for (i in 0 until bufferSamples) {
                    var sample = 0f

                    // 1. Engine harmonic synth
                    if (playEngine) {
                        enginePhase += engineFreq / sampleRate
                        if (enginePhase >= 1.0) enginePhase -= 1.0
                        engineSubPhase += (engineFreq * 0.5) / sampleRate
                        if (engineSubPhase >= 1.0) engineSubPhase -= 1.0

                        val saw = (enginePhase * 2.0 - 1.0).toFloat()
                        val sub = sin(engineSubPhase * 2.0 * PI).toFloat()
                        val grit = sin(enginePhase * 6.0 * PI).toFloat() * 0.30f
                        sample += (saw * 0.35f + sub * 0.50f + grit) * engineGain

                        // Tire screech during drift or heavy braking at speed
                        val screechAmt = maxOf(drift, brk * spd * 0.65f)
                        if (screechAmt > 0.08f) {
                            val white = Random.nextFloat() * 2f - 1f
                            screechLp = screechLp * 0.72f + white * 0.28f
                            val hp = white - screechLp
                            val whistle = sin(musicSampleIdx * 0.011 * 2.0 * PI * (1120.0 + screechAmt * 180.0) / 100.0).toFloat()
                            sample += (hp * 0.22f + whistle * 0.06f) * screechAmt * sfxVol * 0.45f
                        }

                        // Wind / road rush
                        if (spd > 0.15f) {
                            val n = Random.nextFloat() * 2f - 1f
                            windLp = windLp * 0.90f + n * 0.10f
                            sample += windLp * spd * spd * 0.14f * sfxVol
                        }
                    }

                    // 2. Background synthwave pulse
                    if (musVol > 0.01f) {
                        val step = ((musicSampleIdx / samplesPerStep) % 32).toInt()
                        val stepPos = (musicSampleIdx % samplesPerStep).toFloat() / samplesPerStep
                        val barIdx = (step / 4) % bassNotes.size
                        val bassFreq = bassNotes[barIdx]
                        val arpFreq = arpOffsets[(step + barIdx) % arpOffsets.size] * (if (step >= 16) 1.0 else 0.75)

                        musicBassPhase += bassFreq / sampleRate
                        if (musicBassPhase >= 1.0) musicBassPhase -= 1.0
                        val bassEnv = (1f - stepPos * 0.55f).coerceAtLeast(0.25f)
                        val bass = (sin(musicBassPhase * 2.0 * PI).toFloat() * 0.7f +
                            (musicBassPhase.toFloat() * 2f - 1f) * 0.3f) * bassEnv

                        // Kick on every 4th step
                        var kick = 0f
                        if (step % 4 == 0 && stepPos < 0.45f) {
                            val kFreq = 135f * (1f - stepPos * 1.9f).coerceAtLeast(0.32f)
                            val kEnv = (1f - stepPos / 0.45f)
                            kick = sin(stepPos * samplesPerStep / sampleRate.toDouble() * kFreq * 2.0 * PI).toFloat() * kEnv * kEnv
                        }

                        musicArpPhase += arpFreq / sampleRate
                        if (musicArpPhase >= 1.0) musicArpPhase -= 1.0
                        val arpEnv = (1f - stepPos).coerceAtLeast(0f) * (1f - stepPos).coerceAtLeast(0f)
                        val arp = sin(musicArpPhase * 2.0 * PI).toFloat() * arpEnv * 0.45f

                        val intensity = if (engineActive) 1.0f else 0.72f
                        sample += (bass * 0.14f + kick * 0.22f + arp * 0.10f) * musVol * intensity
                        musicSampleIdx++
                    }

                    // 3. One-shot SFX
                    if (activeTones.isNotEmpty()) {
                        var idx = activeTones.size - 1
                        while (idx >= 0) {
                            val t = activeTones[idx]
                            val prog = t.ageSamples.toFloat() / t.durationSamples.toFloat()
                            if (prog >= 1f) {
                                activeTones.removeAt(idx)
                                idx--
                                continue
                            }
                            val env = (1f - prog)
                            val freq = t.freqStart + (t.freqEnd - t.freqStart) * prog
                            t.phase += freq / sampleRate
                            if (t.phase >= 1f) t.phase -= 1f
                            val wave = when (t.type) {
                                ToneType.SINE -> sin(t.phase * 2.0 * PI).toFloat() * env
                                ToneType.SQUARE -> (if (t.phase < 0.5f) 0.7f else -0.7f) * env * env
                                ToneType.NOISE_CRUNCH -> {
                                    val noise = (Random.nextFloat() * 2f - 1f)
                                    val thud = sin(t.phase * 2.0 * PI).toFloat()
                                    (noise * 0.55f + thud * 0.45f) * env * env
                                }
                                ToneType.CHIME -> {
                                    (sin(t.phase * 2.0 * PI).toFloat() + 0.35f * sin(t.phase * 4.0 * PI).toFloat()) * env
                                }
                                ToneType.FANFARE -> {
                                    val noteMult = when {
                                        prog < 0.25f -> 1.0f
                                        prog < 0.5f -> 1.25f
                                        prog < 0.75f -> 1.5f
                                        else -> 2.0f
                                    }
                                    sin(t.phase * noteMult * 2.0 * PI).toFloat() * env
                                }
                            }
                            sample += wave * t.amplitude * sfxVol
                            t.ageSamples++
                            idx--
                        }
                    }

                    // Soft clip limiter
                    val clamped = sample.coerceIn(-0.98f, 0.98f)
                    pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                track.write(pcm, 0, bufferSamples)
            }
        } catch (_: InterruptedException) {
            // Expected on release
        } catch (t: Throwable) {
            Log.w(TAG, "Audio loop error", t)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    companion object {
        private const val TAG = "SoundEngine"
    }
}
