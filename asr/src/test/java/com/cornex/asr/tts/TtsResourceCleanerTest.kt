package com.cornex.asr.tts

import org.junit.Assert.assertEquals
import org.junit.Test

class TtsResourceCleanerTest {

    @Test
    fun finishPlaybackStopsEngineAndReleasesAudioOutput() {
        val events = mutableListOf<String>()
        val engine = TtsResourceCleaner.Engine {
            events.add("engine.stop")
        }
        val audioOutput = object : TtsResourceCleaner.AudioOutput {
            override fun stop() {
                events.add("audio.stop")
            }

            override fun flush() {
                events.add("audio.flush")
            }

            override fun release() {
                events.add("audio.release")
            }
        }

        TtsResourceCleaner.finishPlayback(engine, audioOutput)

        assertEquals(
            listOf("engine.stop", "audio.stop", "audio.flush", "audio.release"),
            events
        )
    }

    @Test
    fun finishPlaybackReleasesAudioOutputEvenWhenStopThrows() {
        val events = mutableListOf<String>()
        val audioOutput = object : TtsResourceCleaner.AudioOutput {
            override fun stop() {
                events.add("audio.stop")
                throw IllegalStateException("already stopped")
            }

            override fun flush() {
                events.add("audio.flush")
            }

            override fun release() {
                events.add("audio.release")
            }
        }

        TtsResourceCleaner.finishPlayback(null, audioOutput)

        assertEquals(
            listOf("audio.stop", "audio.flush", "audio.release"),
            events
        )
    }
}
