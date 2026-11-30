package com.example.ui.components

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.ui.state.VideoCategory
import java.io.File

@Stable
class ViewportAutoPlayController(
    initialScreenActive: Boolean = true,
) {
    var isScreenActive by mutableStateOf(initialScreenActive)
    var viewportBounds by mutableStateOf<Rect?>(null)
    private val videoBoundsByPostId = mutableStateMapOf<Long, Rect>()

    val activeVideoPostId: Long? by derivedStateOf {
        val viewport = viewportBounds
        if (!isScreenActive || viewport == null || viewport.width <= 1f || viewport.height <= 1f) {
            null
        } else {
            videoBoundsByPostId.entries
                .asSequence()
                .filter { (_, bounds) -> isFullyInsideViewport(bounds, viewport) }
                .minByOrNull { it.value.top }
                ?.key
        }
    }

    fun updateVideoBounds(postId: Long, bounds: Rect?) {
        if (bounds == null) {
            videoBoundsByPostId.remove(postId)
        } else {
            videoBoundsByPostId[postId] = bounds
        }
    }

    private fun isFullyInsideViewport(bounds: Rect, viewport: Rect): Boolean {
        if (bounds.width <= 1f || bounds.height <= 1f) return false
        return bounds.top >= viewport.top - 2f &&
            bounds.bottom <= viewport.bottom + 2f &&
            bounds.left >= viewport.left - 2f &&
            bounds.right <= viewport.right + 2f
    }
}

@Composable
fun rememberViewportAutoPlayController(
    isScreenActive: Boolean = true,
): ViewportAutoPlayController {
    val controller = remember { ViewportAutoPlayController(isScreenActive) }
    controller.isScreenActive = isScreenActive
    return controller
}

fun LayoutCoordinates.unclippedBoundsInRoot(): Rect? {
    if (!isAttached) return null
    val pos = positionInRoot()
    return Rect(
        left = pos.x,
        top = pos.y,
        right = pos.x + size.width.toFloat(),
        bottom = pos.y + size.height.toFloat(),
    )
}

@Composable
fun VideoPlayerBox(
    postId: Long,
    videoSource: String,
    videoCategory: String?,
    externalWatchUrl: String?,
    shouldAutoPlay: Boolean,
    onBoundsChanged: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val category = VideoCategory.fromKey(videoCategory)

    var isMuted by remember(postId) { mutableStateOf(true) }
    var isPlayerPlaying by remember(postId) { mutableStateOf(false) }
    var hasPlaybackError by remember(postId, videoSource) { mutableStateOf(false) }

    val mediaUri = remember(videoSource) {
        if (videoSource.startsWith("http://") || videoSource.startsWith("https://")) {
            Uri.parse(videoSource)
        } else {
            Uri.fromFile(File(videoSource))
        }
    }

    val exoPlayer = remember(mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mediaUri))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = false
            prepare()
        }
    }

    // Keep volume synced with mute toggle (always starts muted on auto-play)
    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    // Auto-play muted when fully visible in viewport; pause immediately when scrolled out
    LaunchedEffect(exoPlayer, shouldAutoPlay) {
        if (shouldAutoPlay) {
            if (hasPlaybackError) {
                hasPlaybackError = false
                exoPlayer.prepare()
            }
            exoPlayer.volume = if (isMuted) 0f else 1f
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        } else {
            exoPlayer.playWhenReady = false
            exoPlayer.pause()
        }
    }

    val currentShouldAutoPlay by rememberUpdatedState(shouldAutoPlay)
    val currentIsMuted by rememberUpdatedState(isMuted)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(postId, exoPlayer, lifecycleOwner) {
        val playerListener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlayerPlaying = playing
                if (playing) hasPlaybackError = false
            }

            override fun onPlayerError(error: PlaybackException) {
                hasPlaybackError = true
                isPlayerPlaying = false
            }
        }
        exoPlayer.addListener(playerListener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer.playWhenReady = false
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (currentShouldAutoPlay) {
                        exoPlayer.volume = if (currentIsMuted) 0f else 1f
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            onBoundsChanged(null)
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(playerListener)
            exoPlayer.release()
        }
    }

    val posterGradient = when (category) {
        VideoCategory.GAMING -> Brush.linearGradient(
            listOf(Color(0xFF31105F), Color(0xFF6D28D9), Color(0xFF1D4ED8))
        )
        VideoCategory.MRBEAST -> Brush.linearGradient(
            listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF06B6D4))
        )
        VideoCategory.BIG_BOSS -> Brush.linearGradient(
            listOf(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFFF59E0B))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFF1E293B), Color(0xFF1877F2))
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(posterGradient)
            .onGloballyPositioned { coords ->
                onBoundsChanged(coords.unclippedBoundsInRoot())
            }
            .testTag("video_player_box_$postId"),
    ) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(
                    R.layout.view_video_player,
                    null,
                    false,
                ) as PlayerView).apply {
                    setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                    controllerAutoShow = false
                    player = exoPlayer
                }
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Category Badge (Top Start)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.50f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = when (category) {
                        VideoCategory.GAMING -> Icons.Filled.SportsEsports
                        VideoCategory.MRBEAST -> Icons.Filled.Whatshot
                        else -> Icons.Filled.LiveTv
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }

        // Top End Controls: YouTube link + Mute/Unmute button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        ) {
            if (!externalWatchUrl.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(externalWatchUrl))
                                )
                            }
                        }
                        .testTag("video_youtube_button_$postId"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.videos_watch_youtube),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.videos_watch_youtube),
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("video_mute_button_$postId"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.60f),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (isMuted) R.string.cd_unmute_video else R.string.cd_mute_video
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Subtle paused badge when partially out of viewport
        AnimatedVisibility(
            visible = !hasPlaybackError && !shouldAutoPlay && !isPlayerPlaying,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.55f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }

        // Graceful Retry pill if playback encounters a network error
        AnimatedVisibility(
            visible = hasPlaybackError,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) {
                        hasPlaybackError = false
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                    },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Retry video",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Tap to retry",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
