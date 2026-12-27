package com.music.bitchord

import android.animation.ValueAnimator
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.compose.AsyncImage
import com.google.common.util.concurrent.ListenableFuture
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.PlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * BitChord v1.12-inspired immersive lock-screen music player for Klyra.
 * User-opened surface that displays cover art, glass clock (large or compact),
 * scrubber, and transport controls without ever dismissing device security.
 */
class LockScreenPlayerActivity : ComponentActivity() {
    private var connection: ListenableFuture<MediaController>? = null
    private var controller by mutableStateOf<MediaController?>(null)
    private var connectionError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        // Deliberately no dismiss-keyguard, turn-screen-on, overlay or keep-screen-on flags.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color.White, onPrimary = Color.Black)) {
                Surface(color = Color(0xFF0E0E11)) {
                    LockScreenPlayer(controller, connectionError, onClose = ::finish)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connectionError = null
        val future = MediaController.Builder(this, SessionToken(this, ComponentName(this, PlaybackService::class.java))).buildAsync()
        connection = future
        future.addListener({
            if (connection === future) runCatching { future.get() }
                .onSuccess { controller = it }
                .onFailure { connectionError = "Could not connect to playback. Return to Klyra and try again." }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onStop() {
        controller = null
        connection?.let(MediaController::releaseFuture)
        connection = null
        super.onStop()
    }
}

@Composable
private fun LockScreenPlayer(player: MediaController?, error: String?, onClose: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val compactClock by AppSettings.lockScreenCompactClock.collectAsStateWithLifecycle()
    var revision by remember { mutableIntStateOf(0) }
    var position by remember { mutableLongStateOf(0L) }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var visible by remember { mutableStateOf(false) }
    var swipeOffset by remember { mutableFloatStateOf(0f) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                revision++
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    LaunchedEffect(player, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            visible = true
            try {
                while (isActive) {
                    position = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
                    clock = System.currentTimeMillis()
                    delay(500)
                }
            } finally {
                visible = false
            }
        }
    }

    val metadata = remember(player, revision) { player?.mediaMetadata }
    val playing = remember(player, revision) { player?.isPlaying == true }
    val shuffle = remember(player, revision) { player?.shuffleModeEnabled == true }
    val repeatMode = remember(player, revision) { player?.repeatMode ?: Player.REPEAT_MODE_OFF }
    val duration = remember(player, revision) { player?.duration?.coerceAtLeast(0L) ?: 0L }
    val artwork: Any? = metadata?.artworkData ?: metadata?.artworkUri
    val hasTrack = player?.currentMediaItem != null
    val motion = visible && playing && !reduceMotion && ValueAnimator.areAnimatorsEnabled()
    val scale = if (motion) {
        val transition = rememberInfiniteTransition(label = "lock-art-breathing")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Reverse),
            label = "lock-art-scale",
        )
    } else null

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E11))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (swipeOffset < -160f) onClose()
                        swipeOffset = 0f
                    },
                    onDragCancel = { swipeOffset = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        swipeOffset = (swipeOffset + dragAmount).coerceAtMost(0f)
                    },
                )
            },
    ) {
        if (artwork != null && !reduceBlur) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(64.dp),
                contentScale = ContentScale.Crop,
            )
        }
        // Layered glass gradient scrim for legibility across bright or dark sleeves
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.56f),
                        Color.Black.copy(alpha = 0.34f),
                        Color.Black.copy(alpha = 0.72f),
                    ),
                ),
            ),
        )

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .graphicsLayer { translationY = swipeOffset * 0.25f },
        ) {
            val wide = maxWidth > maxHeight
            val artSize = if (wide) minOf(maxHeight - 28.dp, maxWidth * 0.44f)
            else minOf(maxWidth - 16.dp, maxHeight * (if (compactClock) 0.44f else 0.36f), 420.dp)

            val clockHeader: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(clock)),
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = if (compactClock) 13.sp else 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        IconButton(
                            onClick = { AppSettings.setLockScreenCompactClock(!compactClock) },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Toggle clock size",
                                tint = Color.White.copy(alpha = 0.58f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Text(
                        text = android.text.format.DateFormat.getTimeFormat(context).format(Date(clock)),
                        fontSize = when {
                            wide -> 40.sp
                            compactClock -> 42.sp
                            else -> 68.sp
                        },
                        lineHeight = if (compactClock) 46.sp else 72.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2).sp,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                }
            }

            val cover: @Composable () -> Unit = {
                Box(
                    Modifier
                        .size(artSize.coerceAtLeast(88.dp))
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artwork != null) {
                        AsyncImage(
                            model = artwork,
                            contentDescription = metadata?.albumTitle?.toString() ?: "Album artwork",
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = scale?.value ?: 1f
                                scaleY = scaleX
                            },
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = Color.White.copy(alpha = 0.50f),
                        )
                    }
                }
            }

            val controls: @Composable () -> Unit = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
                        .background(
                            if (reduceBlur) Color(0xFF1D1D22).copy(alpha = 0.92f)
                            else Color.White.copy(alpha = 0.11f),
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = metadata?.title?.toString()
                            ?: if (player == null && error == null) "Connecting…" else "Nothing playing",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = listOfNotNull(
                        metadata?.artist?.toString()?.takeIf { it.isNotBlank() },
                        metadata?.albumTitle?.toString()?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifEmpty { error ?: "Start a song in Klyra to use this player." }
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp,
                    )

                    var scrub by remember(metadata?.title, player?.currentMediaItem?.mediaId) { mutableStateOf<Float?>(null) }
                    val seekable = duration > 0 && player?.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) == true
                    Slider(
                        value = scrub ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                        onValueChange = { scrub = it },
                        enabled = seekable,
                        onValueChangeFinished = {
                            scrub?.let { player?.seekTo((it * duration).toLong()) }
                            scrub = null
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White.copy(alpha = 0.90f),
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                        ),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(lockTime((scrub?.let { (it * duration).toLong() }) ?: position), fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                        val remaining = (duration - ((scrub?.let { (it * duration).toLong() }) ?: position)).coerceAtLeast(0L)
                        Text("-${lockTime(remaining)}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { player?.shuffleModeEnabled = !shuffle },
                            enabled = hasTrack,
                        ) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Toggle shuffle",
                                tint = Color.White.copy(alpha = if (shuffle) 1f else 0.42f),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        IconButton(
                            onClick = { player?.seekToPrevious() },
                            enabled = player?.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS) == true,
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(34.dp))
                        }
                        FilledIconButton(
                            onClick = { if (playing) player?.pause() else player?.play() },
                            enabled = hasTrack && player?.isCommandAvailable(Player.COMMAND_PLAY_PAUSE) == true,
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black),
                        ) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        IconButton(
                            onClick = { player?.seekToNextMediaItem() },
                            enabled = player?.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM) == true,
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(34.dp))
                        }
                        IconButton(
                            onClick = {
                                val next = when (repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                                player?.repeatMode = next
                            },
                            enabled = hasTrack,
                        ) {
                            Icon(
                                if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Toggle repeat",
                                tint = Color.White.copy(alpha = if (repeatMode != Player.REPEAT_MODE_OFF) 1f else 0.42f),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

            val footer: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp),
                    )
                    TextButton(onClose) {
                        Text("Swipe up or tap to return to Klyra", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                    }
                }
            }

            if (wide) {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    cover()
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        clockHeader()
                        controls()
                        footer()
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    clockHeader()
                    Spacer(Modifier.height(10.dp))
                    cover()
                    Spacer(Modifier.height(12.dp))
                    controls()
                    footer()
                }
            }
        }
    }
}

private fun lockTime(ms: Long): String = "%d:%02d".format(Locale.US, ms / 60000, (ms / 1000) % 60)
