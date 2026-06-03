package com.cornex.asr.tts

internal object TtsResourceCleaner {
    fun interface Engine {
        fun stop()
    }

    interface AudioOutput {
        fun stop()
        fun flush()
        fun release()
    }

    fun finishPlayback(engine: Engine?, audioOutput: AudioOutput?) {
        runCatching { engine?.stop() }
        runCatching { audioOutput?.stop() }
        runCatching { audioOutput?.flush() }
        runCatching { audioOutput?.release() }
    }
}
