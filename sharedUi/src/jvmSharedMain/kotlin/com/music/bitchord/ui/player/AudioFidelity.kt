package com.music.bitchord.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.NerdStats

/**
 * Truthful Audio Fidelity score computed directly from the live decoder/output signal path.
 * Never claims Bit-Perfect or 100 when EQ/DSP, Bluetooth lossy re-encoding, resampling, or
 * bit-depth truncation is active.
 */
data class AudioFidelityScore(
    val score: Int,
    val tierTitle: String,
    val summary: String,
    val ringColor: Color,
    val deductions: List<String>,
)

object AudioFidelityCalculator {
    val BitPerfectGreen = Color(0xFF6EE7B7)
    val DirectBlue = Color(0xFF7DD3FC)
    val OriginalWhite = Color(0xFFF3F4F6)
    val BluetoothPurple = Color(0xFFA5B4FC)
    val ModifiedAmber = Color(0xFFFBBF24)

    fun evaluate(
        stats: NerdStats.Snapshot?,
        isBluetoothOutput: Boolean = false,
        bluetoothCodec: String? = null,
        isUsbDirect: Boolean = false,
        eqOrDspActive: Boolean = false,
        bitDepthReduced: Boolean = false,
        resampled: Boolean = false,
        softwareVolumeActive: Boolean = false,
    ): AudioFidelityScore {
        if (stats == null) {
            return AudioFidelityScore(
                score = 100,
                tierTitle = "Standby",
                summary = "Play a track to inspect its live signal path.",
                ringColor = OriginalWhite,
                deductions = emptyList(),
            )
        }

        val deductions = mutableListOf<String>()
        var score = 100

        if (isBluetoothOutput) {
            score -= 12
            val codecLabel = bluetoothCodec?.takeIf { it.isNotBlank() } ?: "Bluetooth"
            deductions += "$codecLabel re-encodes PCM (-12)"
        }
        if (bitDepthReduced) {
            score -= 12
            deductions += "Bit-depth reduced (-12)"
        }
        if (resampled) {
            score -= 8
            deductions += "Resampled (-8)"
        }
        if (eqOrDspActive) {
            score -= 8
            deductions += "EQ / DSP active (-8)"
        }
        if (softwareVolumeActive && isUsbDirect) {
            score -= 4
            deductions += "USB SW Volume (-4)"
        }
        score = score.coerceIn(0, 100)

        return when {
            score == 100 && isUsbDirect && stats.isLossless -> AudioFidelityScore(
                score = 100,
                tierTitle = "Bit-Perfect",
                summary = "Mixer-free direct path at exact rate & bit depth with DSP bypassed.",
                ringColor = BitPerfectGreen,
                deductions = emptyList(),
            )
            score == 100 && stats.isLossless -> AudioFidelityScore(
                score = 100,
                tierTitle = "Direct Output / Original Quality",
                summary = "Untouched lossless audio at original sample rate & depth with effects off.",
                ringColor = DirectBlue,
                deductions = emptyList(),
            )
            score == 100 -> AudioFidelityScore(
                score = 100,
                tierTitle = "Original Quality",
                summary = "Handled directly by the OS output at matched format with effects off.",
                ringColor = OriginalWhite,
                deductions = emptyList(),
            )
            isBluetoothOutput && !eqOrDspActive && !bitDepthReduced && !resampled -> AudioFidelityScore(
                score = score,
                tierTitle = "High fidelity",
                summary = "Wireless Bluetooth audio re-encodes audio before reaching your headphones.",
                ringColor = BluetoothPurple,
                deductions = deductions,
            )
            else -> AudioFidelityScore(
                score = score,
                tierTitle = "Modified / Converted",
                summary = "Shaped by active EQ/DSP, resampling, bit-depth reduction, or software volume.",
                ringColor = ModifiedAmber,
                deductions = deductions,
            )
        }
    }
}

@Composable
fun AudioFidelityRing(
    score: Int,
    ringColor: Color,
    size: Dp = 56.dp,
    strokeWidth: Dp = 5.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Text(
            text = score.toString(),
            color = Color.White,
            fontSize = (size.value * 0.31f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioFidelityGuideSheet(
    current: AudioFidelityScore? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF101218),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Klyra Audio Fidelity Guide", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("What each ring color, badge, and status means", fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.62f))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White.copy(alpha = 0.78f))
                }
            }

            if (current != null) {
                GuideCard(
                    score = current.score,
                    ringColor = current.ringColor,
                    title = "Right Now · ${current.tierTitle}",
                    badges = current.deductions.ifEmpty { listOf("Untouched path") },
                    bullets = listOf(current.summary),
                )
            }

            GuideCard(
                score = 100,
                ringColor = AudioFidelityCalculator.BitPerfectGreen,
                title = "Bit-Perfect",
                badges = listOf("Direct USB", "Native DSD", "Direct PCM", "WASAPI / AAudio"),
                bullets = listOf(
                    "Mixer-free path at exact sample rate and bit depth with DSP bypassed.",
                    "Requires lossless files or addon source and a direct DAC / USB output.",
                ),
            )
            GuideCard(
                score = 100,
                ringColor = AudioFidelityCalculator.DirectBlue,
                title = "Direct Output / Original Quality",
                badges = listOf("Wired Hi-Res", "Host-paced USB", "USB Audio"),
                bullets = listOf(
                    "Untouched audio at original sample rate & bit depth with effects off.",
                    "Ideal for host-paced UAC 1.0 DACs or Android's hi-res path.",
                ),
            )
            GuideCard(
                score = 100,
                ringColor = AudioFidelityCalculator.OriginalWhite,
                title = "Original Quality",
                badges = listOf("Standard Output"),
                bullets = listOf(
                    "Phone speaker or standard output at matched format (e.g., 16-bit / 48 kHz).",
                    "24-bit tracks on a 16-bit speaker drop to Amber / Modified (-12).",
                ),
            )
            GuideCard(
                score = 88,
                ringColor = AudioFidelityCalculator.BluetoothPurple,
                title = "High fidelity (Bluetooth)",
                badges = listOf("LDAC", "aptX", "AAC", "SBC"),
                bullets = listOf(
                    "Wireless Bluetooth audio uses a lossy codec (-12).",
                    "Audio is re-encoded before reaching your headphones.",
                ),
            )
            GuideCard(
                score = 92,
                ringColor = AudioFidelityCalculator.ModifiedAmber,
                title = "Modified / Converted",
                badges = listOf("Bit-depth -12", "Resampled -8", "EQ / DSP -8", "SW Vol -4"),
                bullets = listOf(
                    "Bit depth narrowed (such as 24-bit → 16-bit) or sample rate resampled.",
                    "Shaped by active EQ, loudness normalization, or software volume.",
                ),
            )

            Spacer(Modifier.height(4.dp))
            ExplainerCard(
                title = "Use Bit-Perfect (ON) When…",
                bullets = listOf(
                    "Focused listening with a USB DAC or Hi-Res DAP.",
                    "Playing lossless Hi-Res / DSD tracks for native sample-rate switching.",
                    "You don't need EQ, Spatial Audio, ReplayGain, or AutoMix.",
                ),
            )
            ExplainerCard(
                title = "Turn Bit-Perfect OFF (Daily Listening) When…",
                bullets = listOf(
                    "You multitask (social media, gaming, or switching apps).",
                    "You hear stutters or brief pauses when locking the screen.",
                    "You want EQ, Spatial Audio, ReplayGain, or AutoMix active.",
                ),
            )
            ExplainerCard(
                title = "Why Bit-Perfect Can Stutter or Pause",
                bullets = listOf(
                    "Bit-Perfect takes exclusive real-time control of your DAC. Screen-lock power saving or another app playing sound can force a brief handoff or dropout.",
                ),
            )
        }
    }
}

@Composable
private fun GuideCard(
    score: Int,
    ringColor: Color,
    title: String,
    badges: List<String>,
    bullets: List<String>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF171A22))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AudioFidelityRing(score = score, ringColor = ringColor, size = 54.dp, strokeWidth = 4.5.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                badges.take(3).forEach { badge ->
                    Text(
                        text = badge,
                        color = ringColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ringColor.copy(alpha = 0.14f))
                            .border(0.5.dp, ringColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            bullets.forEach { bullet ->
                Text("• $bullet", color = Color.White.copy(alpha = 0.68f), fontSize = 11.5.sp, lineHeight = 15.5.sp)
            }
        }
    }
}

@Composable
private fun ExplainerCard(title: String, bullets: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF121918))
            .border(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        bullets.forEach { bullet ->
            Text("• $bullet", color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp, lineHeight = 16.sp)
        }
    }
}
