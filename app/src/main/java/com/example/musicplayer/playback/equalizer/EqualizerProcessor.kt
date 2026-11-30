package com.example.musicplayer.playback.equalizer

import android.media.audiofx.Equalizer
import android.util.Log
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

@UnstableApi
class EqualizerProcessor : AudioProcessor {

    private val TAG = "EqualizerProcessor"
    
    // 10-band equalizer frequencies (Hz)
    private val frequencies = intArrayOf(32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    
    private var enabled = false
    private var gains = FloatArray(10) { 0f }
    private var systemEqualizer: Equalizer? = null
    private var sessionId = 0
    
    private val inputBuffer = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())
    private val outputBuffer = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())

    override fun configure(inputFormat: AudioFormat): AudioFormat {
        // Try to initialize system Equalizer for hardware acceleration
        if (sessionId != 0) {
            try {
                systemEqualizer?.release()
                systemEqualizer = Equalizer(0, sessionId)
                systemEqualizer?.setEnabled(true)
                applyGainsToSystemEqualizer()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to initialize system Equalizer, using software fallback", e)
                systemEqualizer = null
            }
        }
        return inputFormat
    }

    override fun process(input: ByteBuffer, presentationTimeUs: Long): ByteBuffer {
        if (!enabled || gains.all { it == 0f }) {
            return input
        }

        // If system equalizer is active, it handles processing in hardware
        if (systemEqualizer != null) {
            return input
        }

        // Software equalizer fallback (simplified - in production use a proper DSP library)
        // This is a placeholder - real implementation would use FFT-based filtering
        val capacity = input.remaining()
        ensureCapacity(capacity)
        outputBuffer.put(input)
        return outputBuffer.rewind()
    }

    private fun ensureCapacity(capacity: Int) {
        if (outputBuffer.capacity() < capacity) {
            outputBuffer = ByteBuffer.allocateDirect(capacity).order(ByteOrder.nativeOrder())
            inputBuffer = ByteBuffer.allocateDirect(capacity).order(ByteOrder.nativeOrder())
        }
    }

    override fun isActive(): Boolean = enabled && gains.any { it != 0f }

    override fun reset() {
        inputBuffer.clear()
        outputBuffer.clear()
    }

    override fun flush() {}

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        systemEqualizer?.setEnabled(enabled)
    }

    fun setGains(gains: FloatArray) {
        this.gains = gains.copyOf()
        if (enabled && systemEqualizer != null) {
            applyGainsToSystemEqualizer()
        }
    }

    fun setSessionId(sessionId: Int) {
        this.sessionId = sessionId
    }

    private fun applyGainsToSystemEqualizer() {
        systemEqualizer?.let { eq ->
            try {
                val bandCount = eq.numberOfBands
                val minLevel = eq.bandLevelRange[0]
                val maxLevel = eq.bandLevelRange[1]
                
                for (i in frequencies.indices) {
                    val gainDb = gains[i] * 100 // Convert to millibels
                    val level = (gainDb.coerceIn(minLevel.toFloat(), maxLevel.toFloat())).toInt()
                    if (i < bandCount) {
                        eq.setBandLevel((i + 1).toShort(), level.toShort())
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to apply gains to system equalizer", e)
            }
        }
    }

    fun release() {
        systemEqualizer?.release()
        systemEqualizer = null
    }

    companion object {
        // Convert dB gain to linear amplitude multiplier
        fun dbToAmplitude(db: Float): Float = 10f.pow(db / 20f)
    }
}
