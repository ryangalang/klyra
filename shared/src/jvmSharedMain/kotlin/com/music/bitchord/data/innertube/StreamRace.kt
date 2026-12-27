package com.music.bitchord.data.innertube

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import java.util.concurrent.atomic.AtomicInteger

/**
 * Dual-source race fetcher & bounded exponential backoff helpers for stream resolution.
 *
 * When the primary source takes longer than [secondaryDelayMs], the secondary fallback
 * starts concurrently. Whichever produces the first non-null result wins, and the
 * losing coroutine is immediately cancelled so bandwidth and sockets are not wasted.
 */
object StreamRace {

    suspend fun <T : Any> race(
        secondaryDelayMs: Long = 1_500L,
        primary: suspend () -> T?,
        secondary: suspend () -> T?,
    ): T? = supervisorScope {
        val winner = CompletableDeferred<T?>()
        val finished = AtomicInteger(0)
        var primaryJob: Job? = null
        var secondaryJob: Job? = null

        fun onAttemptDone(value: T?) {
            if (value != null && winner.complete(value)) {
                primaryJob?.cancel()
                secondaryJob?.cancel()
            } else if (finished.incrementAndGet() == 2) {
                winner.complete(null)
            }
        }

        primaryJob = launch(Dispatchers.IO) {
            val result = try {
                primary()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            onAttemptDone(result)
        }

        secondaryJob = launch(Dispatchers.IO) {
            if (secondaryDelayMs > 0L) delay(secondaryDelayMs)
            if (winner.isCompleted) return@launch
            val result = try {
                secondary()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            onAttemptDone(result)
        }

        try {
            winner.await()
        } finally {
            primaryJob.cancel()
            secondaryJob.cancel()
        }
    }

    /**
     * Retries transient stream failures using bounded exponential backoff.
     * Permanent failures (e.g. geo/age/takedown) should NOT be retried by [shouldRetry].
     */
    suspend fun <T> withBackoff(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 400L,
        maxDelayMs: Long = 4_000L,
        shouldRetry: (Throwable) -> Boolean = { true },
        block: suspend (attempt: Int) -> T,
    ): T {
        var currentDelay = initialDelayMs
        var lastError: Throwable? = null
        for (attempt in 1..maxAttempts) {
            try {
                return block(attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                if (attempt == maxAttempts || !shouldRetry(e)) throw e
                delay(currentDelay)
                currentDelay = (currentDelay * 2).coerceAtMost(maxDelayMs)
            }
        }
        throw lastError ?: IllegalStateException("Retry loop exited without result")
    }
}
