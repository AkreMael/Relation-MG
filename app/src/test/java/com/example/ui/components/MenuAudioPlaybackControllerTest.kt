package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuAudioPlaybackControllerTest {

    private class FakeAudioBackend : MenuAudioBackend {
        override var isCurrentlyPlaying: Boolean = false
        var startCalls: Int = 0
        var pauseCalls: Int = 0
        var seekToStartCalls: Int = 0
        var stopAndReleaseCalls: Int = 0
        private var completionListener: (() -> Unit)? = null

        override fun start() {
            startCalls++
            isCurrentlyPlaying = true
        }

        override fun pause() {
            pauseCalls++
            isCurrentlyPlaying = false
        }

        override fun seekToStart() {
            seekToStartCalls++
        }

        override fun stopAndRelease() {
            stopAndReleaseCalls++
            isCurrentlyPlaying = false
        }

        override fun setOnCompletion(listener: () -> Unit) {
            completionListener = listener
        }

        override fun setOnError(listener: () -> Unit) = Unit

        fun simulateTrackCompleted() {
            isCurrentlyPlaying = false
            completionListener?.invoke()
        }
    }

    @Test
    fun playPauseResumeAndCompletion_preservePositionAndResetOnlyOnEnd() {
        var createCount = 0
        val backend = FakeAudioBackend()
        val controller = MenuAudioPlaybackController(
            createBackend = {
                createCount++
                backend
            }
        )

        assertFalse(controller.isPlaying)
        assertFalse(controller.hasActiveSession)

        // Tap Play -> starts immediately
        controller.togglePlayback()
        assertTrue(controller.isPlaying)
        assertTrue(controller.hasActiveSession)
        assertEquals(1, createCount)
        assertEquals(1, backend.startCalls)

        // Tap Pause -> pauses without releasing, session stays active so user can resume
        controller.togglePlayback()
        assertFalse(controller.isPlaying)
        assertTrue(controller.hasActiveSession)
        assertEquals(1, backend.pauseCalls)
        assertEquals(0, backend.stopAndReleaseCalls)

        // Tap Play again -> resumes existing player without recreating
        controller.togglePlayback()
        assertTrue(controller.isPlaying)
        assertTrue(controller.hasActiveSession)
        assertEquals(1, createCount)
        assertEquals(2, backend.startCalls)

        // Natural track completion -> resets active session and seeks to start
        backend.simulateTrackCompleted()
        assertFalse(controller.isPlaying)
        assertFalse(controller.hasActiveSession)
        assertEquals(1, backend.seekToStartCalls)
    }
}
