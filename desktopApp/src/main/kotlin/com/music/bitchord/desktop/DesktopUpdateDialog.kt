package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.klyra.shared.KlyraReleases
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@Composable
internal fun DesktopUpdateDialog(
    update: DesktopUpdateChecker.UpdateInfo,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var progress by remember(update.version) { mutableStateOf<Float?>(null) }
    var ready by remember(update.version) { mutableStateOf<File?>(null) }
    var failure by remember(update.version) { mutableStateOf<String?>(null) }
    val cancelled = remember { AtomicBoolean(false) }
    DisposableEffect(Unit) { onDispose { cancelled.set(true) } }

    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        containerColor = Color(0xFF1A1719),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Klyra ${update.version} is available", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text(
                    "Installed: ${DesktopUpdateChecker.currentVersion}  ·  SHA-256 verified",
                    color = DesktopSecondary,
                    fontSize = 12.sp,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Your library, playlists, and settings stay intact on this computer.",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
                update.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF121012))
                            .border(1.dp, Color(0xFF2B2629), RoundedCornerShape(10.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        Text(
                            text = notes.trim(),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = Color.White.copy(alpha = 0.84f),
                        )
                    }
                }
                progress?.let { value ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { value },
                            color = DesktopRoseAccent,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Downloading Klyra-Windows-x64-setup.exe…", fontSize = 12.sp, color = DesktopSecondary)
                            Text("${(value * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
                if (ready != null) {
                    Text(
                        "Download verified. Click Install update to close Klyra and launch Windows Setup.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF81E6A6),
                    )
                }
                failure?.let {
                    Text(it, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = progress == null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DesktopRoseAccent,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(10.dp),
                onClick = {
                    if (ready != null) {
                        runCatching { ProcessBuilder(ready!!.absolutePath).start() }
                            .onSuccess { kotlin.system.exitProcess(0) }
                            .onFailure { failure = "Could not open Setup: ${it.message}" }
                    } else {
                        scope.launch {
                            progress = 0f
                            failure = null
                            cancelled.set(false)
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    val folder = File(
                                        System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home"),
                                        "KLYRA Preview/updates",
                                    )
                                    val target = File(folder, "Klyra-${update.version}-setup.exe")
                                    KlyraReleases.download(
                                        DesktopUpdateChecker.client,
                                        update.asset,
                                        target,
                                        cancelled::get,
                                    ) { progress = it }
                                    target
                                }
                            }
                            progress = null
                            result.onSuccess { ready = it }
                                .onFailure { failure = it.message ?: "Download failed. Try again." }
                        }
                    }
                },
            ) {
                Text(
                    when {
                        ready != null -> "Install update"
                        failure != null -> "Retry download"
                        else -> "Download update"
                    },
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { cancelled.set(true); onDismiss() }) {
                Text(
                    if (progress == null) "Later" else "Cancel download",
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        },
    )
}
