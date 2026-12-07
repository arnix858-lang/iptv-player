package com.example.iptvplayer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.NavHost
import com.example.iptvplayer.data.Channel
import com.example.iptvplayer.data.Playlist
import com.example.iptvplayer.parser.M3uParser
import com.example.iptvplayer.ui.screens.ChannelListScreen
import com.example.iptvplayer.ui.screens.ChannelViewModel
import com.example.iptvplayer.ui.screens.PlaylistDialog
import com.example.iptvplayer.ui.screens.PlayerScreen
import com.example.iptvplayer.ui.screens.SettingsScreen
import com.example.iptvplayer.ui.theme.IPTVTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ChannelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Handle intent for opening M3U files
        handleIntent(intent)

        setContent {
            IPTVTheme {
                Surface(modifier = androidx.compose.foundation.layout.Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    var showPlaylistDialog by remember { mutableStateOf(false) }
                    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }

                    NavHost(navController, "channels") {
                        composable("channels") {
                            ChannelListScreen(
                                viewModel = viewModel,
                                onChannelClick = { channel ->
                                    viewModel.updatePlayStats(channel)
                                    navController.navigate("player/${channel.id}")
                                },
                                onAddPlaylist = {
                                    editingPlaylist = null
                                    showPlaylistDialog = true
                                },
                                onOpenSettings = {
                                    navController.navigate("settings")
                                },
                                onOpenFavorites = {
                                    navController.navigate("favorites")
                                }
                            )
                        }

                        composable(
                            route = "player/{channelId}",
                            arguments = listOf(navArgument("channelId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val channelId = backStackEntry.getString()!!
                            val channel = viewModel.database.channelDao().getChannelById(channelId).await()
                            channel?.let { ch ->
                                PlayerScreen(
                                    channel = ch,
                                    onBack = { navController.popBackStack() },
                                    onChannelSelected = { c ->
                                        viewModel.updatePlayStats(c)
                                        navController.navigate("player/${c.id}") {
                                            popUpTo("player") { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }

                        composable("settings") {
                            SettingsScreen(onBack = { navController.popBackStack() })
                        }

                        composable("favorites") {
                            ChannelListScreen(
                                viewModel = viewModel,
                                onChannelClick = { channel ->
                                    viewModel.updatePlayStats(channel)
                                    navController.navigate("player/${channel.id}")
                                },
                                onAddPlaylist = {
                                    editingPlaylist = null
                                    showPlaylistDialog = true
                                },
                                onOpenSettings = {
                                    navController.navigate("settings")
                                },
                                onOpenFavorites = { /* Already on favorites */ }
                            ) {
                                // Override to show only favorites
                                // This would need a separate view model state or filter
                            }
                        }
                    }

                    // Playlist dialog
                    if (showPlaylistDialog) {
                        PlaylistDialog(
                            onDismiss = { showPlaylistDialog = false },
                            onSave = { name, url, epgUrl ->
                                showPlaylistDialog = false
                                if (editingPlaylist != null) {
                                    // Update existing
                                } else {
                                    lifecycleScope.launch {
                                        viewModel.addPlaylist(name, url, epgUrl)
                                    }
                                }
                            },
                            initialPlaylist = editingPlaylist
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val action = intent.action
        val data = intent.data
        val type = intent.type

        if (Intent.ACTION_VIEW == action && data != null) {
            val scheme = data.scheme
            val path = data.path ?: ""
            val isM3u = path.endsWith(".m3u") || path.endsWith(".m3u8") ||
                "application/x-mpegurl" == type || "application/vnd.apple.mpegurl" == type

            if (isM3u) {
                lifecycleScope.launch {
                    try {
                        val parser = M3uParser()
                        val content = data.openInputStream().buffer().readUtf8()
                        val result = parser.parseFromContent(content, "import_${System.currentTimeMillis()}")
                        val playlist = Playlist(
                            id = "import_${System.currentTimeMillis()}",
                            name = result.playlistName ?: "Imported Playlist",
                            url = data.toString()
                        )
                        viewModel.database.playlistDao().insertAll(listOf(playlist))
                        viewModel.database.channelDao().insertAll(result.channels)
                        viewModel.setCurrentPlaylist(playlist.id)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }
}
