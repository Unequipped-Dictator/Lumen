package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import com.example.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class LumenAudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var meterJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null

    @Volatile
    private var isPlaying = false

    @Volatile
    private var eqBands: List<Float> = listOf(0.15f, 0.05f, 0.1f, 0.25f, 0.2f)

    private val _spectrum = MutableStateFlow(List(26) { 0.14f })
    val spectrum: StateFlow<List<Float>> = _spectrum.asStateFlow()

    fun updateEq(bands: List<Float>) {
        eqBands = bands
        applyHardwareEq()
    }

    fun getPositionSec(): Float? {
        return try {
            mediaPlayer?.let { it.currentPosition / 1000f }
        } catch (_: IllegalStateException) {
            null
        }
    }

    fun play(
        track: Track,
        startSec: Float,
        onCompletion: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        stopInternal()
        isPlaying = true

        try {
            val uri = Uri.parse(track.contentUri)
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    this@LumenAudioEngine.isPlaying = false
                    onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    this@LumenAudioEngine.isPlaying = false
                    onError("Couldn't play ${track.title}")
                    true
                }
                prepare()
                val seekMs = (startSec * 1000f).toInt().coerceIn(0, (duration - 250).coerceAtLeast(0))
                if (seekMs > 0) seekTo(seekMs)
                start()
            }
            mediaPlayer = mp
            attachHardwareEq(mp.audioSessionId)
            startMeterLoop()
        } catch (_: Exception) {
            isPlaying = false
            onError("Unable to open ${track.title}")
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        try {
            if (!mp.isPlaying) {
                mp.start()
                isPlaying = true
                startMeterLoop()
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun pause() {
        isPlaying = false
        try {
            mediaPlayer?.takeIf { it.isPlaying }?.pause()
        } catch (_: IllegalStateException) {
        }
        meterJob?.cancel()
        meterJob = null
        _spectrum.value = _spectrum.value.map { (it * 0.35f).coerceAtLeast(0.08f) }
    }

    fun seekTo(seconds: Float) {
        try {
            mediaPlayer?.seekTo((seconds * 1000f).toInt().coerceAtLeast(0))
        } catch (_: IllegalStateException) {
        }
    }

    private fun attachHardwareEq(sessionId: Int) {
        releaseEqualizer()
        try {
            equalizer = Equalizer(0, sessionId).apply {
                enabled = true
            }
            applyHardwareEq()
        } catch (_: Exception) {
            equalizer = null
        }
    }

    private fun applyHardwareEq() {
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()
            val numBands = eq.numberOfBands.toInt()
            val source = eqBands
            for (b in 0 until numBands) {
                val srcIdx = if (numBands <= 1) 0 else {
                    ((b.toFloat() / (numBands - 1)) * (source.size - 1)).toInt()
                        .coerceIn(0, source.lastIndex)
                }
                val norm = source[srcIdx].coerceIn(-1f, 1f)
                val targetLevel = if (norm >= 0f) {
                    (norm * maxLevel).toInt()
                } else {
                    (abs(norm) * minLevel).toInt()
                }.coerceIn(minLevel, maxLevel)
                eq.setBandLevel(b.toShort(), targetLevel.toShort())
            }
        } catch (_: Exception) {
        }
    }

    private fun startMeterLoop() {
        meterJob?.cancel()
        meterJob = scope.launch {
            var phase = 0.0
            val bars = 26
            while (isActive && isPlaying) {
                phase += 0.11
                val eq = eqBands
                val pulse = (0.76 + 0.24 * abs(sin(phase * 1.4))).toFloat()
                _spectrum.value = List(bars) { idx ->
                    val norm = idx.toFloat() / (bars - 1)
                    val eqIdx = ((norm * (eq.size - 1)).toInt()).coerceIn(0, eq.lastIndex)
                    val eqBoost = 1f + eq[eqIdx] * 0.55f
                    val waveA = abs(sin(phase * 2.2 + idx * 0.42)).toFloat()
                    val waveB = abs(sin(phase * 3.8 - idx * 0.28)).toFloat()
                    val waveC = abs(sin(phase * 1.3 + idx * 0.72)).toFloat()
                    val arch = (0.48f + 0.52f * sin(norm * PI).toFloat())
                    ((0.26f + 0.36f * waveA + 0.24f * waveB + 0.16f * waveC) * arch * pulse * eqBoost)
                        .coerceIn(0.12f, 1.0f)
                }
                delay(48L)
            }
        }
    }

    private fun stopInternal() {
        meterJob?.cancel()
        meterJob = null
        releaseEqualizer()
        try {
            mediaPlayer?.stop()
        } catch (_: IllegalStateException) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun releaseEqualizer() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
    }

    fun release() {
        isPlaying = false
        stopInternal()
        scope.cancel()
    }
}
