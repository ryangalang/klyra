package app.klyra.shared

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared real-time state for Klyra 2.0 Simple Karaoke Mode (Android & Windows).
 *
 * Audio processors read the `@Volatile` fast-path properties on the audio thread
 * with zero locks and zero allocations.
 */
object KaraokeControl {
    @Volatile
    var vocalLevelFast: Float = 1f
        private set

    private val _vocalLevel = MutableStateFlow(1f)
    val vocalLevel: StateFlow<Float> = _vocalLevel.asStateFlow()

    private val _keyShiftSemitones = MutableStateFlow(0)
    val keyShiftSemitones: StateFlow<Int> = _keyShiftSemitones.asStateFlow()

    private val _stageOpen = MutableStateFlow(false)
    val stageOpen: StateFlow<Boolean> = _stageOpen.asStateFlow()

    fun setVocalLevel(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        vocalLevelFast = clamped
        _vocalLevel.value = clamped
    }

    fun setKeyShift(semitones: Int) {
        _keyShiftSemitones.value = semitones.coerceIn(-6, 6)
    }

    fun setStageOpen(open: Boolean) {
        _stageOpen.value = open
        if (!open) {
            // Restore full vocals gracefully when exiting Karaoke Mode.
            setVocalLevel(1f)
            setKeyShift(0)
        }
    }

    fun reset() {
        setStageOpen(false)
        setVocalLevel(1f)
        setKeyShift(0)
    }
}
