package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song

enum class LyricCardTheme(val label: String) {
    MIDNIGHT("Midnight"),
    ROSE("Rose Glow"),
    MINIMAL("Minimal"),
}

enum class LyricCardRatio(val label: String, val ratio: Float) {
    STORY("9:16 Story", 0.56f),
    SQUARE("1:1 Post", 1.0f),
}

/**
 * Aesthetic Shareable Song / Lyric Card composer ready for IG Story, TikTok, or Messenger.
 * Calls [onShareText] with the formatted quote + style selection (or native share/save sheet).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricCardDialog(
    song: Song,
    lyricQuote: String,
    artworkModel: Any?,
    onShare: (formattedQuote: String, theme: LyricCardTheme, ratio: LyricCardRatio) -> Unit,
    onDismiss: () -> Unit,
) {
    var theme by remember { mutableStateOf(LyricCardTheme.ROSE) }
    var ratio by remember { mutableStateOf(LyricCardRatio.SQUARE) }

    val cardBrush = when (theme) {
        LyricCardTheme.MIDNIGHT -> Brush.linearGradient(listOf(Color(0xFF1F2235), Color(0xFF0D0F18)))
        LyricCardTheme.ROSE -> Brush.linearGradient(listOf(Color(0xFF622034), Color(0xFF23183A), Color(0xFF0E0D14)))
        LyricCardTheme.MINIMAL -> Brush.linearGradient(listOf(Color(0xFF18181B), Color(0xFF101012)))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF121319),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Share Lyric Card", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Customize your card for Stories or posts.", fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.62f))
            }

            // Live poster card preview
            Box(
                modifier = Modifier
                    .widthIn(max = if (ratio == LyricCardRatio.STORY) 210.dp else 290.dp)
                    .fillMaxWidth()
                    .aspectRatio(ratio.ratio)
                    .shadow(22.dp, RoundedCornerShape(24.dp), clip = false)
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (artworkModel != null) {
                            AsyncImage(
                                model = artworkModel,
                                contentDescription = song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(song.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artist, color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Text(
                        text = lyricQuote.ifBlank { "${song.title} — ${song.artist}" },
                        color = Color.White,
                        fontSize = if (ratio == LyricCardRatio.STORY) 19.sp else 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 25.sp,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFFB4A62)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("K", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                            Text("Klyra", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(ratio.label, color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp)
                    }
                }
            }

            // Style picker
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricCardTheme.entries.forEach { option ->
                    val selected = option == theme
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
                            .clickable { theme = option }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(option.label, color = if (selected) Color(0xFF101014) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Aspect picker
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricCardRatio.entries.forEach { option ->
                    val selected = option == ratio
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0xFFFB4A62).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, if (selected) Color(0xFFFB4A62) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .clickable { ratio = option }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(option.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Button(
                onClick = {
                    val formatted = buildString {
                        if (lyricQuote.isNotBlank()) appendLine("“$lyricQuote”")
                        append("${song.title} — ${song.artist} · Klyra")
                    }
                    onShare(formatted, theme, ratio)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF101014)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Share Card", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
