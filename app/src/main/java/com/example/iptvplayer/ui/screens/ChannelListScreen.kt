package com.example.iptvplayer.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemHeadline
import androidx.compose.material3.ListItemSecondaryText
import androidx.compose.material3.ListItemLeading
import androidx.compose.material3.ListItemTrailing
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.SearchBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.iptvplayer.R
import com.example.iptvplayer.data.Channel
import com.example.iptvplayer.ui.theme.IPTVTheme
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.RoundedCornersTransformation

@Composable
fun ChannelListScreen(
    viewModel: ChannelViewModel,
    onChannelClick: (Channel) -> Unit,
    onAddPlaylist: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFavorites: () -> Unit
) {
    val channels by viewModel.channelsFlow.collectAsStateWithLifecycle(emptyList())
    val groups by viewModel.groupsFlow.collectAsStateWithLifecycle(emptyList())
    val playlists by viewModel.playlistsFlow.collectAsStateWithLifecycle(emptyList())
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle("")
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle(false)
    val error by viewModel.error.collectAsStateWithLifecycle(null)
    val currentPlaylistId by viewModel.currentPlaylistId.collectAsStateWithLifecycle(null)
    val groupByCategory by viewModel.groupByCategory.collectAsStateWithLifecycle(true)
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle(null)

    var expandedGroup by remember { mutableStateOf<String?>(null) }
    var showPlaylistMenu by remember { mutableStateOf(false) }
    var showGroupMenu by remember { mutableStateOf(false) }

    val currentPlaylist = playlists.find { it.id == currentPlaylistId } ?: playlists.firstOrNull()

    IPTVTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = androidx.compose.material3.MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Text(
                            text = currentPlaylist?.name ?: stringResource(R.string.channels),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { onOpenFavorites() }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.filled.Favorite,
                                contentDescription = stringResource(R.string.favorites)
                            )
                        }
                    },
                    actions = {
                        // Search
                        SearchBar(
                            modifier = Modifier.width(200.dp),
                            text = searchQuery,
                            onTextChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text(stringResource(R.string.search)) },
                            leadingIcon = { Icon(androidx.compose.material.icons.filled.Search, "") },
                            colors = androidx.compose.material3.SearchBarDefaults.colors(
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                            )
                        )

                        // Playlist dropdown
                        ExposedDropdownMenuBox(
                            expanded = showPlaylistMenu,
                            onExpandedChange = { showPlaylistMenu = it },
                            menuAnchorType = MenuAnchorType.Primary
                        ) {
                            val playlistNames = playlists.map { it.name }
                            val selectedName = currentPlaylist?.name ?: playlistNames.firstOrNull() ?: ""
                            androidx.compose.material3.TextField(
                                modifier = Modifier
                                    .width(180.dp)
                                    .fillMaxWidth(),
                                readOnly = true,
                                value = selectedName,
                                label = { Text(stringResource(R.string.add_playlist)) },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.LiveTv, "") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (showPlaylistMenu)
                                            androidx.compose.material.icons.filled.KeyboardArrowUp
                                        else
                                            androidx.compose.material.icons.filled.KeyboardArrowDown,
                                        contentDescription = ""
                                    )
                                },
                                onClick = { showPlaylistMenu = !showPlaylistMenu },
                                colors = androidx.compose.material3.TextFieldDefaults.colors(
                                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                            DropdownMenu(
                                expanded = showPlaylistMenu,
                                onDismissRequest = { showPlaylistMenu = false }
                            ) {
                                playlists.forEach { playlist ->
                                    DropdownMenuItem(
                                        text = { Text(playlist.name) },
                                        onClick = {
                                            viewModel.setCurrentPlaylist(playlist.id)
                                            showPlaylistMenu = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.add_playlist)) },
                                    onClick = {
                                        onAddPlaylist()
                                        showPlaylistMenu = false
                                    }
                                )
                            }
                        }

                        // Group filter dropdown
                        if (groupByCategory && groups.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = showGroupMenu,
                                onExpandedChange = { showGroupMenu = it },
                                menuAnchorType = MenuAnchorType.Primary
                            ) {
                                val groupNames = listOf(stringResource(R.string.category_all)) + groups
                                val selectedGroupName = selectedGroup ?: stringResource(R.string.category_all)
                                androidx.compose.material3.TextField(
                                    modifier = Modifier.width(160.dp),
                                    readOnly = true,
                                    value = selectedGroupName,
                                    label = { Text(stringResource(R.string.group_by_category)) },
                                    leadingIcon = { Icon(androidx.compose.material.icons.filed.Category, "") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = if (showGroupMenu)
                                                androidx.compose.material.icons.filled.KeyboardArrowUp
                                            else
                                                androidx.compose.material.icons.filled.KeyboardArrowDown,
                                            contentDescription = ""
                                        )
                                    },
                                    onClick = { showGroupMenu = !showGroupMenu },
                                    colors = androidx.compose.material3.TextFieldDefaults.colors(
                                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                                DropdownMenu(
                                    expanded = showGroupMenu,
                                    onDismissRequest = { showGroupMenu = false }
                                ) {
                                    groupNames.forEach { group ->
                                        DropdownMenuItem(
                                            text = { Text(group) },
                                            onClick = {
                                                viewModel.setSelectedGroup(if (group == stringResource(R.string.category_all)) null else group)
                                                showGroupMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Settings
                        IconButton(onClick = { onOpenSettings() }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.filled.Settings,
                                contentDescription = stringResource(R.string.settings)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                    )
                )

                // Error message
                error?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        color = androidx.compose.material3.MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = msg,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // Loading indicator
                if (isLoading && channels.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.CircularProgressIndicator()
                    }
                } else {
                    // Channel list
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (groupByCategory && selectedGroup == null && groups.isNotEmpty()) {
                            // Grouped by category
                            groups.forEach { group ->
                                val groupChannels = channels.filter { it.group == group }
                                if (groupChannels.isNotEmpty()) {
                                    val isExpanded = expandedGroup == group
                                    item {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = group,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                )
                                                Icon(
                                                    imageVector = if (isExpanded)
                                                        androidx.compose.material.icons.filled.ExpandLess
                                                    else
                                                        androidx.compose.material.icons.filled.ExpandMore,
                                                    contentDescription = ""
                                                )
                                            }
                                        }
                                            .fillMaxWidth()
                                            .clickable { expandedGroup = if (isExpanded) null else group }
                                    }
                                    if (isExpanded) {
                                        items(groupChannels) { channel ->
                                            ChannelListItem(
                                                channel = channel,
                                                onClick = { onChannelClick(channel) },
                                                onFavoriteToggle = { viewModel.toggleFavorite(channel) }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Flat list
                            items(channels) { channel ->
                                ChannelListItem(
                                    channel = channel,
                                    onClick = { onChannelClick(channel) },
                                    onFavoriteToggle = { viewModel.toggleFavorite(channel) }
                                )
                            }
                        }

                        if (channels.isEmpty() && !isLoading) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.filled.LiveTv,
                                            contentDescription = "",
                                            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = stringResource(R.string.no_channels),
                                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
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
}

@Composable
fun ChannelListItem(
    channel: Channel,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit
) {
    val logoUrl = if (channel.tvgLogo.isNotBlank()) channel.tvgLogo else channel.logo

    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        onClick = onClick,
        leadingContent = {
            if (logoUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(logoUrl)
                        .crossfade(true)
                        .transformations(RoundedCornersTransformation(8.dp))
                        .build(),
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp)
                )
            } else {
                androidx.compose.material.Icon(
                    imageVector = androidx.compose.material.icons.filled.LiveTv,
                    contentDescription = channel.name,
                    modifier = Modifier.size(48.dp),
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        trailingContent = {
            IconButton(onClick = onFavoriteToggle) {
                Icon(
                    imageVector = if (channel.isFavorite)
                        androidx.compose.material.icons.filled.Favorite
                    else
                        androidx.compose.material.icons.filled.FavoriteBorder,
                    contentDescription = if (channel.isFavorite)
                        stringResource(R.string.remove_from_favorites)
                    else
                        stringResource(R.string.add_to_favorites),
                    tint = if (channel.isFavorite)
                        androidx.compose.material3.MaterialTheme.colorScheme.error
                    else
                        androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        headlineContent = {
            ListItemHeadline(Text(text = channel.name, maxLines = 1))
        },
        supportingContent = {
            if (channel.group.isNotBlank()) {
                ListItemSecondaryText(Text(text = channel.group, maxLines = 1))
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
        )
    )
}
