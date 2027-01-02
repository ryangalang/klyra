package com.music.bitchord.playback.audio

import app.klyra.shared.KaraokeControl

/**
 * Tier 1 Instant Karaoke DSP processor (0 MB download, zero allocations per block).
 *
 * Operates directly on in-place Float32 stereo [AudioBlock] samples inside [DspChain].
 * Self-bypasses byte-identically when [KaraokeControl.vocalLevelFast] is at 1.0 (full song),
 * preserving bit-exact playback whenever Karaoke Mode is inactive.
 */
class KaraokeVocalProcessor : FloatAudioProcessor {

    private var sampleRate: Int = 0
    private var channelCount: Int = 0

    override fun configure(sampleRate: Int, channelCount: Int) {
        this.sampleRate = sampleRate
        this.channelCount = channelCount
    }

    override fun process(block: AudioBlock) {
        val level = KaraokeControl.vocalLevelFast
        if (level >= 0.995f || channelCount != 2 || block.frameCount == 0) return

        // Keep a soft 15% center floor so kick drums and bass stay punchy.
        val midGain = 0.15f + 0.85f * level
        val sideBoost = 1.0f + (1.0f - level) * 0.25f

        val data = block.samples
        val total = block.frameCount * 2
        var i = 0
        while (i + 1 < total) {
            val l = data[i]
            val r = data[i + 1]
            val mid = (l + r) * 0.5f * midGain
            val side = (l - r) * 0.5f * sideBoost
            data[i] = (mid + side).coerceIn(-1f, 1f)
            data[i + 1] = (mid - side).coerceIn(-1f, 1f)
            i += 2
        }
    }

    override fun flush() = Unit
    override fun reset() = Unit
}
