package com.music.bitchord.desktop

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Keep clock samples in PlaybackPosition instead of invalidating the entire window. */
internal fun Flow<DesktopPlaybackState>.windowPlaybackState(): Flow<DesktopPlaybackState> =
    distinctUntilChanged { previous, next ->
        previous.copy(positionMs = next.positionMs, positionSampledAtNanos = next.positionSampledAtNanos) == next
    }
