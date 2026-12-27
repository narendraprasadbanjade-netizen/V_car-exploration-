package com.example.engine.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Real-time adaptive PCM procedural audio & soundtrack engine (22.05 kHz mono).
 * Zero external MP3 dependencies — synthesizes 3 dynamic music tracks plus live SFX:
 *  - Sunset Boulevard (112 BPM synthwave bass + pad + arpeggio) on land
 *  - Vault Pursuit (130 BPM kick + gritty bass + distant siren sweep) when wantedStars > 0
 *  - Deep Emerald (drifting ambient pentatonic chimes + ocean swell) underwater
 * Plus RPM-scaled engine harmonic hum, rain noise, horn, collision thud, pickups, and heist fanfare.
 */
class ProceduralAudioEngine {
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null

    @Volatile var masterVolume: Float = 0.7f
    @Volatile var musicVolume: Float = 0.6f
    @Volatile var engineVolume: Float = 0.65f
    @Volatile var ambientVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.8f

    @Volatile var speedNorm: Float = 0f
    @Volatile var isAquatic: Boolean = false
    @Volatile var isOnFoot: Boolean = false
    @Volatile var wantedStars: Int = 0
    @Volatile var rainIntensity: Float = 0f
    @Volatile var isPlayingGame: Boolean = false

    @Volatile private var hornTimer: Float = 0f
    @Volatile private var thudTimer: Float = 0f
    @Volatile private var chimeTimer: Float = 0f
    @Volatile private var heistFanfareTimer: Float = 0f

    // Musical chord & arp frequency tables (Hz)
    private val cruiseRoots = doubleArrayOf(73.42, 58.27, 65.41, 55.00) // Dm - Bb - C - A
    private val cruiseArp = doubleArrayOf(
        293.66, 349.23, 440.00, 523.25,
        233.08, 293.66, 349.23, 440.00,
        261.63, 329.63, 392.00, 493.88,
        220.00, 261.63, 329.63, 440.00
    )
    private val pursuitRoots = doubleArrayOf(65.41, 65.41, 51.91, 58.27) // Cm - Cm - Ab - Bb
    private val pursuitStab = doubleArrayOf(261.63, 311.13, 392.00, 311.13)
    private val aquaticScale = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 659.25)

    fun start(scope: CoroutineScope) {
        if (synthJob?.isActive == true) return
        val bufSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        runCatching {
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply { play() }
        }

        synthJob = scope.launch(Dispatchers.Default) {
            val samples = ShortArray(512)
            var enginePhase = 0.0
            var bassPhase = 0.0
            var padPhaseA = 0.0
            var padPhaseB = 0.0
            var arpPhase = 0.0
            var sirenPhase = 0.0
            var sirenLfo = 0.0
            var hornPhase = 0.0
            var chimePhase = 0.0
            var fanfarePhase = 0.0
            var lpNoise = 0.0
            var musicClock = 0.0
            val rng = Random(42)
            val dt = 1.0 / sampleRate

            while (isActive) {
                val track = audioTrack ?: break
                val master = if (isPlayingGame) masterVolume else 0f

                for (i in samples.indices) {
                    var mix = 0.0

                    if (master > 0.01f) {
                        musicClock += dt
                        val stars = wantedStars

                        // --- 1. ADAPTIVE SOUNDTRACK (AUDIO TRACK) ---
                        if (musicVolume > 0.01f) {
                            val musicSample = when {
                                isAquatic -> {
                                    // Deep Emerald: ambient swelling pads + gentle pentatonic chimes
                                    val barTime = musicClock % 8.0
                                    val padRoot = if (barTime < 4.0) 130.81 else 110.0
                                    padPhaseA += 2.0 * PI * padRoot * dt
                                    padPhaseB += 2.0 * PI * (padRoot * 1.498) * dt
                                    val swell = 0.55 + 0.45 * sin(musicClock * 0.45)

                                    val noteDur = 1.25
                                    val noteIdx = ((musicClock / noteDur).toInt()) % aquaticScale.size
                                    val notePos = musicClock % noteDur
                                    val noteFreq = aquaticScale[(noteIdx * 3) % aquaticScale.size]
                                    arpPhase += 2.0 * PI * noteFreq * dt
                                    val noteEnv = exp(-notePos * 2.8)

                                    (sin(padPhaseA) * 0.14 + sin(padPhaseB) * 0.08) * swell +
                                        sin(arpPhase) * noteEnv * 0.10
                                }

                                stars > 0 -> {
                                    // Vault Pursuit: 130 BPM punchy kick, gritty sub-bass, tense stabs
                                    val beatSec = 60.0 / 130.0
                                    val beatPos = musicClock % beatSec
                                    val stepIdx = ((musicClock / (beatSec * 0.5)).toInt()) % 16
                                    val barIdx = (stepIdx / 4) % pursuitRoots.size

                                    // Kick drum synth (rapid pitch drop sine)
                                    val kickEnv = exp(-beatPos * 18.0)
                                    val kickFreq = 46.0 + 130.0 * exp(-beatPos * 38.0)
                                    val kick = sin(2.0 * PI * kickFreq * beatPos) * kickEnv * 0.28

                                    // Pumping eighth-note bassline
                                    val eighthPos = musicClock % (beatSec * 0.5)
                                    val bassFreq = pursuitRoots[barIdx] * if (stepIdx % 2 == 1) 2.0 else 1.0
                                    bassPhase += 2.0 * PI * bassFreq * dt
                                    val bassEnv = exp(-eighthPos * 6.0)
                                    val bass = tanh(sin(bassPhase) * 2.2) * bassEnv * 0.18

                                    // Tense staccato minor chord stab
                                    val stabFreq = pursuitStab[stepIdx % pursuitStab.size]
                                    arpPhase += 2.0 * PI * stabFreq * dt
                                    val stabEnv = if (stepIdx % 4 == 2 || stepIdx % 4 == 0) exp(-eighthPos * 12.0) else 0.0
                                    val stab = (sin(arpPhase) + 0.4 * sin(arpPhase * 1.5)) * stabEnv * 0.07

                                    kick + bass + stab
                                }

                                else -> {
                                    // Sunset Boulevard: 112 BPM coastal synthwave cruise
                                    val beatSec = 60.0 / 112.0
                                    val sixteenth = beatSec * 0.25
                                    val stepIdx = ((musicClock / sixteenth).toInt()) % 16
                                    val barIdx = ((musicClock / (beatSec * 4.0)).toInt()) % cruiseRoots.size
                                    val beatPos = musicClock % beatSec
                                    val stepPos = musicClock % sixteenth

                                    // Soft four-on-the-floor pulse kick
                                    val kickEnv = exp(-beatPos * 15.0)
                                    val kick = sin(2.0 * PI * (50.0 + 95.0 * exp(-beatPos * 32.0)) * beatPos) * kickEnv * 0.16

                                    // Warm pulsing bass
                                    val root = cruiseRoots[barIdx]
                                    bassPhase += 2.0 * PI * root * dt
                                    val bassEnv = 0.45 + 0.55 * exp(-beatPos * 5.0)
                                    val bass = (sin(bassPhase) * 0.7 + sin(bassPhase * 2.0) * 0.25) * bassEnv * 0.16

                                    // Lush analog pad fifth
                                    padPhaseA += 2.0 * PI * (root * 2.0) * dt
                                    padPhaseB += 2.0 * PI * (root * 3.0) * dt
                                    val pad = (sin(padPhaseA) * 0.065 + sin(padPhaseB) * 0.04) *
                                        (0.75 + 0.25 * sin(musicClock * 0.8))

                                    // Sparkling synth arpeggio
                                    val arpFreq = cruiseArp[(barIdx * 4 + (stepIdx % 4)) % cruiseArp.size]
                                    arpPhase += 2.0 * PI * arpFreq * dt
                                    val arpEnv = exp(-stepPos * 12.0)
                                    val arp = sin(arpPhase) * arpEnv * 0.075

                                    kick + bass + pad + arp
                                }
                            }
                            mix += musicSample * musicVolume
                        }

                        // --- 2. ENVIRONMENT, ENGINE & ON-FOOT FOLEY ---
                        if (isAquatic) {
                            val freq = 52.0 + speedNorm * 35.0
                            enginePhase += 2.0 * PI * freq * dt
                            val raw = rng.nextDouble() * 2.0 - 1.0
                            lpNoise = lpNoise * 0.94 + raw * 0.06
                            mix += (sin(enginePhase) * 0.04 + lpNoise * 0.18) * ambientVolume
                        } else if (!isOnFoot) {
                            val rpmFreq = 58.0 + speedNorm * 145.0
                            enginePhase += 2.0 * PI * rpmFreq * dt
                            val engineWave = sin(enginePhase) * 0.5 + sin(enginePhase * 2.0) * 0.25 + sin(enginePhase * 0.5) * 0.2
                            mix += engineWave * (0.03 + speedNorm * 0.09) * engineVolume
                        }

                        if (!isAquatic && rainIntensity > 0.05f) {
                            val raw = rng.nextDouble() * 2.0 - 1.0
                            lpNoise = lpNoise * 0.72 + raw * 0.28
                            mix += lpNoise * rainIntensity * 0.12 * ambientVolume
                        }

                        // Distant police siren pulse when wanted stars are active
                        if (stars > 0 && !isAquatic) {
                            sirenLfo += 2.0 * PI * (0.65 + stars * 0.12) * dt
                            val sirenFreq = 690.0 + sin(sirenLfo) * 195.0
                            sirenPhase += 2.0 * PI * sirenFreq * dt
                            mix += sin(sirenPhase) * (0.025 + stars * 0.006) * sfxVolume
                        }

                        // --- 3. ONE-SHOT SFX ---
                        if (hornTimer > 0f) {
                            hornPhase += 2.0 * PI * 392.0 * dt
                            mix += (sin(hornPhase) + sin(hornPhase * 1.25)) * 0.14 * sfxVolume
                            hornTimer -= dt.toFloat()
                        }
                        if (thudTimer > 0f) {
                            val n = (rng.nextDouble() * 2.0 - 1.0) * (thudTimer / 0.25f)
                            mix += n * 0.35 * sfxVolume
                            thudTimer -= dt.toFloat()
                        }
                        if (chimeTimer > 0f) {
                            val f = if (chimeTimer > 0.15f) 587.33 else 880.0
                            chimePhase += 2.0 * PI * f * dt
                            mix += sin(chimePhase) * 0.18 * (chimeTimer / 0.3f) * sfxVolume
                            chimeTimer -= dt.toFloat()
                        }
                        if (heistFanfareTimer > 0f) {
                            val f = when {
                                heistFanfareTimer > 0.42f -> 523.25 // C5
                                heistFanfareTimer > 0.28f -> 659.25 // E5
                                heistFanfareTimer > 0.14f -> 783.99 // G5
                                else -> 1046.50 // C6
                            }
                            fanfarePhase += 2.0 * PI * f * dt
                            mix += (sin(fanfarePhase) * 0.16 + sin(fanfarePhase * 2.0) * 0.05) *
                                (heistFanfareTimer / 0.56f).coerceIn(0f, 1f) * sfxVolume
                            heistFanfareTimer -= dt.toFloat()
                        }
                    }

                    val clamped = tanh(mix * master * 1.15).coerceIn(-0.95, 0.95)
                    samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }
                runCatching { track.write(samples, 0, samples.size) }
            }
        }
    }

    fun playHorn() {
        hornTimer = 0.28f
    }

    fun playCollision() {
        thudTimer = 0.25f
    }

    fun playPickup() {
        chimeTimer = 0.3f
    }

    fun playHeistCashout() {
        heistFanfareTimer = 0.56f
    }

    fun release() {
        synthJob?.cancel()
        synthJob = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
