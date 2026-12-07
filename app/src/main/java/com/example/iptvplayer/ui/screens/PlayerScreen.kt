package com.example.iptvplayer.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.iptvplayer.R
import com.example.iptvplayer.data.Channel
import com.example.iptvplayer.player.ExoPlayerWrapper
import com.google.android.exoplayer2.ui.PlayerView
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Composable
fun PlayerScreen(
    channel: Channel,
    onBack: () -> Unit,
    onChannelSelected: (Channel) -> Unit
) {
    val context = LocalContext.current
    var exoPlayerWrapper by remember { mutableStateOf<ExoPlayerWrapper?>(null) }
    var isControllerVisible by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var playbackState by remember { mutableStateOf(0) }
    var isBuffering by remember { mutableStateOf(false) }
    var showAudioTracks by remember { mutableStateOf(false) }
    var showQuality by remember { mutableStateOf(false) }

    // Initialize player
    LaunchedEffect(channel) {
        val wrapper = ExoPlayerWrapper(context)
        wrapper.setPlaybackListener(object : ExoPlayerWrapper.PlaybackListener {
            override fun onStateChanged(state: Int) {
                playbackState = state
            }

            override fun onError(error: com.google.android.exoplayer2.PlaybackException) {
                // Handle error
            }

            override fun onBuffering(buffering: Boolean) {
                isBuffering = buffering
            }

            override fun onPositionChanged(position: Long, dur: Long) {
                currentPosition = position
                duration = dur
            }
        })
        wrapper.prepare(channel)
        wrapper.play()
        exoPlayerWrapper = wrapper
    }

    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            exoPlayerWrapper?.release()
        }
    }

    val formattedPosition = formatTime(currentPosition)
    val formattedDuration = formatTime(duration)
    val progress = if (duration > 0) (currentPosition.toFloat() / duration) else 0f

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Player View (using AndroidView for ExoPlayer PlayerView)
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayerWrapper?.exoPlayer
                        useController = false
                        resizeMode = com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                update = { view ->
                    view.player = exoPlayerWrapper?.exoPlayer
                }
            )

            // Controls overlay
            if (isControllerVisible) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Channel info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = channel.name,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (channel.group.isNotBlank()) {
                                    Text(
                                        text = channel.group,
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onBack() }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

                        // Progress bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formattedPosition,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 8.dp),
                                value = progress,
                                onValueChange = { newProgress ->
                                    val newPosition = (newProgress * duration).toLong()
                                    exoPlayerWrapper?.seekTo(newPosition)
                                },
                                enabled = duration > 0 && playbackState == com.google.android.exoplayer2.Player.STATE_READY,
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    activeTrackColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                )
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formattedDuration,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }

                        // Playback controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Previous channel (placeholder)
                            IconButton(onClick = { /* TODO */ }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.filled.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White
                                )
                            }

                            // Rewind 10s
                            IconButton(onClick = {
                                exoPlayerWrapper?.seekTo((currentPosition - 10_000).coerceAtLeast(0))
                            }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.filled.Replay10,
                                    contentDescription = "Rewind 10s",
                                    tint = Color.White
                                )
                            }

                            // Play/Pause
                            Button(
                                onClick = { exoPlayerWrapper?.togglePlayPause() },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = if (playbackState == com.google.android.exoplayer2.Player.STATE_READY &&
                                        exoPlayerWrapper?.isPlaying() == true)
                                        androidx.compose.material.icons.filled.Pause
                                    else
                                        androidx.compose.material.icons.filled.PlayArrow,
                                    contentDescription = if (exoPlayerWrapper?.isPlaying() == true)
                                        "Pause" else "Play",
                                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                                )
                            }

                            // Forward 10s
                            IconButton(onClick = {
                                exoPlayerWrapper?.seekTo((currentPosition + 10_000).coerceAtMost(duration))
                            }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.filled.Forward10,
                                    contentDescription = "Forward 10s",
                                    tint = Color.White
                                )
                            }

                            // Next channel (placeholder)
                            IconButton(onClick = { /* TODO */ }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.filled.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White
                                )
                            }
                        }

                        // Additional controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row {
                                // Audio tracks
                                ExposedDropdownMenuBox(
                                    expanded = showAudioTracks,
                                    onExpandedChange = { showAudioTracks = it },
                                    menuAnchorType = MenuAnchorType.Primary
                                ) {
                                    IconButton(onClick = { showAudioTracks = !showAudioTracks }) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.filled.AudioTrack,
                                            contentDescription = "Audio tracks",
                                            tint = Color.White
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showAudioTracks,
                                        onDismissRequest = { showAudioTracks = false }
                                    ) {
                                        val tracks = exoPlayerWrapper?.getAudioTracks() ?: emptyList()
                                        if (tracks.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("No audio tracks", color = Color.White) },
                                                onClick = {}
                                            )
                                        } else {
                                            tracks.forEach { track ->
                                                DropdownMenuItem(
                                                    text = { Text("${track.language} (${track.mimeType})", color = Color.White) },
                                                    onClick = {
                                                        exoPlayerWrapper?.setAudioTrack(track.index)
                                                        showAudioTracks = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quality (placeholder)
                                ExposedDropdownMenuBox(
                                    expanded = showQuality,
                                    onExpandedChange = { showQuality = it },
                                    menuAnchorType = MenuAnchorType.Primary
                                ) {
                                    IconButton(onClick = { showQuality = !showQuality }) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.filled.Hd,
                                            contentDescription = "Quality",
                                            tint = Color.White
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showQuality,
                                        onDismissRequest = { showQuality = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Auto", color = Color.White) },
                                            onClick = { showQuality = false }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("1080p", color = Color.White) },
                                            onClick = { showQuality = false }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("720p", color = Color.White) },
                                            onClick = { showQuality = false }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("480p", color = Color.White) },
                                            onClick = { showQuality = false }
                                        )
                                    }
                                }

                                // Picture in Picture (placeholder)
                                IconButton(onClick = { /* TODO: PiP */ }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.PictureInPicture,
                                        contentDescription = "PiP",
                                        tint = Color.White
                                    )
                                }
                            }

                            Row {
                                // Volume
                                IconButton(onClick = { /* TODO: Volume slider */ }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.VolumeUp,
                                        contentDescription = "Volume",
                                        tint = Color.White
                                    )
                                }

                                // Fullscreen
                                IconButton(onClick = { /* TODO: Fullscreen toggle */ }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // Buffering indicator
                        if (isBuffering) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.buffering),
                                        color = Color.White,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(timeMs: Long): String {
    if (timeMs < 0) return "--:--"
    val totalSeconds = timeMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
