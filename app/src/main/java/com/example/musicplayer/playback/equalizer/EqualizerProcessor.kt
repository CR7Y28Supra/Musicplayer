package com.example.musicplayer.playback.equalizer

import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

@UnstableApi
class EqualizerProcessor : AudioProcessor {
    private var inputAudioFormat: AudioFormat = AudioFormat.NOT_SET
    private var outputAudioFormat: AudioFormat = AudioFormat.NOT_SET
    private var enabled = false

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        this.inputAudioFormat = inputAudioFormat
        this.outputAudioFormat = inputAudioFormat
        return outputAudioFormat
    }

    override fun isActive(): Boolean = enabled

    override fun getOutput(): ByteBuffer = AudioProcessor.EMPTY_BUFFER

    override fun queueInput(inputBuffer: ByteBuffer) {}

    override fun queueEndOfStream() {}

    override fun getOutputStreamEnded(): Boolean = false

    override fun flush() {}

    override fun reset() {}

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun setGains(gains: FloatArray) {}

    fun setSessionId(sessionId: Int) {}

    fun release() {}
}
