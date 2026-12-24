package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.AmbientSoundType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin real-time audio synthesizer for ambient focus soundscapes and gentle chimes.
 * Works completely offline with zero external audio assets or network dependencies.
 */
class AmbientAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambientJob: Job? = null
    private var activeSound: AmbientSoundType = AmbientSoundType.OFF
    @Volatile
    private var targetVolume: Float = 0.45f

    private val sampleRate = 22050

    fun setVolume(volume: Float) {
        targetVolume = volume.coerceIn(0f, 1f)
    }

    fun playAmbient(type: AmbientSoundType, volume: Float = targetVolume) {
        targetVolume = volume.coerceIn(0f, 1f)
        if (type == activeSound && ambientJob?.isActive == true) return
        stopAmbient()
        activeSound = type
        if (type == AmbientSoundType.OFF) return

        ambientJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val buffer = ShortArray(1024)
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var brown = 0.0
            var lp = 0.0
            var sampleIndex = 0L
            val rng = Random(System.currentTimeMillis())

            try {
                track.play()
                while (isActive) {
                    val vol = targetVolume
                    for (i in buffer.indices) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val raw = when (type) {
                            AmbientSoundType.WHITE_NOISE -> {
                                (rng.nextDouble() * 2.0 - 1.0) * 0.28
                            }
                            AmbientSoundType.BROWN_NOISE -> {
                                val white = rng.nextDouble() * 2.0 - 1.0
                                brown = (brown + 0.028 * white) / 1.028
                                (brown * 2.4).coerceIn(-0.9, 0.9) * 0.65
                            }
                            AmbientSoundType.RAIN -> {
                                // Filtered pink noise + soft high-band droplet shimmer
                                val white = rng.nextDouble() * 2.0 - 1.0
                                b0 = 0.997 * b0 + white * 0.029
                                b1 = 0.985 * b1 + white * 0.032
                                b2 = 0.950 * b2 + white * 0.048
                                val pink = (b0 + b1 + b2 + white * 0.08) * 1.35
                                lp += 0.18 * (pink - lp)
                                val mod = 0.85 + 0.15 * sin(2.0 * PI * 0.12 * t)
                                (lp * mod).coerceIn(-0.85, 0.85) * 0.55
                            }
                            AmbientSoundType.OCEAN -> {
                                val white = rng.nextDouble() * 2.0 - 1.0
                                brown = (brown + 0.02 * white) / 1.02
                                val wave = (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t - PI / 2.0))
                                val envelope = 0.25 + 0.75 * wave * wave
                                (brown * 2.6 * envelope).coerceIn(-0.85, 0.85) * 0.6
                            }
                            AmbientSoundType.FOCUS_HUM -> {
                                // Gentle warm chord drone (174 Hz + subtle 214 Hz harmonic pulse)
                                val base = sin(2.0 * PI * 174.0 * t) * 0.45
                                val fifth = sin(2.0 * PI * 261.0 * t) * 0.25
                                val pulse = 0.82 + 0.18 * sin(2.0 * PI * 10.0 * t) * 0.35
                                val shimmer = sin(2.0 * PI * 348.0 * t) * 0.08
                                (base + fifth + shimmer) * pulse * 0.4
                            }
                            AmbientSoundType.OFF -> 0.0
                        }
                        buffer[i] = (raw * vol * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stopAmbient() {
        activeSound = AmbientSoundType.OFF
        ambientJob?.cancel()
        ambientJob = null
    }

    /**
     * Plays a warm double harmonic bell chime when a focus/break/countdown phase completes.
     */
    fun playCompletionChime(isBreakStarting: Boolean = false) {
        scope.launch {
            val durationSec = 1.35
            val totalSamples = (sampleRate * durationSec).toInt()
            val samples = ShortArray(totalSamples)
            val f1 = if (isBreakStarting) 523.25 else 587.33 // C5 or D5
            val f2 = if (isBreakStarting) 659.25 else 880.00 // E5 or A5

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val tone1 = if (t < 1.1) {
                    sin(2.0 * PI * f1 * t) * exp(-3.4 * t) * 0.55
                } else 0.0
                val t2 = t - 0.16
                val tone2 = if (t2 > 0.0) {
                    (sin(2.0 * PI * f2 * t2) + 0.25 * sin(2.0 * PI * f2 * 2.0 * t2)) * exp(-3.2 * t2) * 0.42
                } else 0.0
                val value = (tone1 + tone2) * 0.65
                samples[i] = (value * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((durationSec * 1000).toLong() + 120L)
                track.release()
            }
        }
    }

    /**
     * Short subtle tick tone for interval round transitions.
     */
    fun playIntervalTick(isGo: Boolean = true) {
        scope.launch {
            val totalSamples = (sampleRate * 0.18).toInt()
            val samples = ShortArray(totalSamples)
            val freq = if (isGo) 784.0 else 440.0
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val v = sin(2.0 * PI * freq * t) * exp(-14.0 * t) * 0.5
                samples[i] = (v * Short.MAX_VALUE).toInt().toShort()
            }
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(240L)
                track.release()
            }
        }
    }

    fun release() {
        stopAmbient()
    }
}
