package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopPlaybackUiTest {
    @Test fun clockSamplesDoNotInvalidateWindowButTransportEventsDo() = runBlocking {
        val playing = DesktopPlaybackState(song = Song(videoId = "one", title = "One", artist = "Artist", thumbnailUrl = null, fromAutoplay = false), isPlaying = true, durationMs = 180_000)
        val ticks = (0..240).map { playing.copy(positionMs = it * 250L, positionSampledAtNanos = it * 250_000_000L) }
        val paused = ticks.last().copy(isPlaying = false)
        val seeked = paused.copy(positionMs = 90_000, seeks = 1, awaitingAudio = true)
        val resumed = seeked.copy(isPlaying = true, awaitingAudio = false)
        val next = resumed.copy(song = playing.song!!.copy(videoId = "two"), positionMs = 0, seeks = 2)
        val output = (ticks + listOf(paused, seeked, resumed, next)).asFlow().windowPlaybackState().toList()
        assertEquals(listOf(ticks.first(), paused, seeked, resumed, next), output)
        // The source retains all original clock samples for progress and synchronized lyrics.
        assertEquals(60_000L, ticks.last().positionMs)
    }

    @Test fun metadataLoadingAndPlaybackFailuresAreNotFiltered() = runBlocking {
        val states = listOf(
            DesktopPlaybackState(),
            DesktopPlaybackState(isLoading = true),
            DesktopPlaybackState(durationMs = 210_000),
            DesktopPlaybackState(volume = .5f),
            DesktopPlaybackState(error = "Source unavailable"),
            DesktopPlaybackState(mixing = true),
            DesktopPlaybackState(streamSourceId = "local"),
        )
        assertEquals(states, states.asFlow().windowPlaybackState().toList())
    }
}
