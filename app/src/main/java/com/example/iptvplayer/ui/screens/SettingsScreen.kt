package com.example.iptvplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemHeadline
import androidx.compose.material3.ListItemSecondaryText
import androidx.compose.material3.ListItemLeading
import androidx.compose.material3.ListItemTrailing
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.iptvplayer.R
import com.example.iptvplayer.data.PreferencesRepository
import com.example.iptvplayer.ui.theme.IPTVTheme

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = PreferencesRepository.getInstance()

    val theme by prefs.themeFlow.collectAsStateWithLifecycle(0)
    val hwAcceleration by prefs.hwAccelerationFlow.collectAsStateWithLifecycle(true)
    val autoPlay by prefs.autoPlayFlow.collectAsStateWithLifecycle(true)
    val bufferSize by prefs.bufferSizeFlow.collectAsStateWithLifecycle(5000L)
    val language by prefs.languageFlow.collectAsStateWithLifecycle("system")
    val groupByCategory by prefs.groupByCategoryFlow.collectAsStateWithLifecycle(true)
    val sortOrder by prefs.sortOrderFlow.collectAsStateWithLifecycle("name")

    IPTVTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = androidx.compose.material3.MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(stringResource(R.string.settings)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = androidx.compose.material.icons.filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                    )
                )

                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Player settings section
                    item {
                        SettingsSection(title = stringResource(R.string.player_settings)) {
                            SettingRow(
                                title = stringResource(R.string.hw_acceleration),
                                subtitle = "Use hardware decoder for better performance",
                                trailing = {
                                    Switch(
                                        checked = hwAcceleration,
                                        onCheckedChange = { prefs.setHwAcceleration(it) }
                                    )
                                }
                            )
                            Divider()
                            SettingRow(
                                title = stringResource(R.string.auto_play),
                                subtitle = "Auto play next channel",
                                trailing = {
                                    Switch(
                                        checked = autoPlay,
                                        onCheckedChange = { prefs.setAutoPlay(it) }
                                    )
                                }
                            )
                            Divider()
                            SettingRow(
                                title = stringResource(R.string.buffer_size),
                                subtitle = "Buffer size in milliseconds",
                                trailing = {
                                    BufferSizeSelector(
                                        currentValue = bufferSize,
                                        onChange = { prefs.setBufferSize(it) }
                                    )
                                }
                            )
                        }
                    }

                    // Appearance section
                    item {
                        SettingsSection(title = "Appearance") {
                            SettingRow(
                                title = stringResource(R.string.theme),
                                subtitle = "Choose app theme",
                                trailing = {
                                    ThemeSelector(
                                        currentValue = theme,
                                        onChange = { prefs.setTheme(it) }
                                    )
                                }
                            )
                            Divider()
                            SettingRow(
                                title = stringResource(R.string.language),
                                subtitle = "App language",
                                trailing = {
                                    LanguageSelector(
                                        currentValue = language,
                                        onChange = { prefs.setLanguage(it) }
                                    )
                                }
                            )
                        }
                    }

                    // Channel list settings
                    item {
                        SettingsSection(title = "Channel List") {
                            SettingRow(
                                title = stringResource(R.string.group_by_category),
                                subtitle = "Group channels by category",
                                trailing = {
                                    Switch(
                                        checked = groupByCategory,
                                        onCheckedChange = { prefs.setGroupByCategory(it) }
                                    )
                                }
                            )
                            Divider()
                            SettingRow(
                                title = stringResource(R.string.sort_by_name),
                                subtitle = "Sort channels by name",
                                trailing = {
                                    SortOrderSelector(
                                        currentValue = sortOrder,
                                        onChange = { prefs.setSortOrder(it) }
                                    )
                                }
                            )
                        }
                    }

                    // Import/Export section
                    item {
                        SettingsSection(title = stringResource(R.string.import_export)) {
                            SettingRow(
                                title = stringResource(R.string.export_playlists),
                                subtitle = "Export playlists to file",
                                trailing = {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.FileDownload,
                                        contentDescription = ""
                                    )
                                },
                                onClick = { /* TODO: Export */ }
                            )
                            Divider()
                            SettingRow(
                                title = stringResource(R.string.import_playlists),
                                subtitle = "Import playlists from file",
                                trailing = {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.FileUpload,
                                        contentDescription = ""
                                    )
                                },
                                onClick = { /* TODO: Import */ }
                            )
                        }
                    }

                    // About section
                    item {
                        SettingsSection(title = stringResource(R.string.about)) {
                            SettingRow(
                                title = stringResource(R.string.app_name),
                                subtitle = stringResource(R.string.version),
                                trailing = {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.Info,
                                        contentDescription = ""
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
            )
        ) {
            content()
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .let { if (onClick != null) it.clickable { onClick() } else it }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = title, fontSize = 16.sp)
            subtitle?.let {
                Text(text = it, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

@Composable
fun ThemeSelector(currentValue: Int, onChange: (Int) -> Unit) {
    val themes = listOf(
        0 to stringResource(R.string.theme_system),
        1 to stringResource(R.string.theme_light),
        2 to stringResource(R.string.theme_dark)
    )
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        menuAnchorType = MenuAnchorType.Primary
    ) {
        TextField(
            modifier = Modifier.width(160.dp),
            readOnly = true,
            value = themes.first { it.first == currentValue }.second,
            label = { Text("") },
            trailingIcon = {
                Icon(
                    imageVector = if (expanded)
                        androidx.compose.material.icons.filled.KeyboardArrowUp
                    else
                        androidx.compose.material.icons.filled.KeyboardArrowDown,
                    contentDescription = ""
                )
            },
            onClick = { expanded = !expanded },
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            themes.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onChange(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun LanguageSelector(currentValue: String, onChange: (String) -> Unit) {
    val languages = listOf(
        "system" to stringResource(R.string.language_system),
        "ru" to stringResource(R.string.language_ru),
        "en" to stringResource(R.string.language_en)
    )
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        menuAnchorType = MenuAnchorType.Primary
    ) {
        TextField(
            modifier = Modifier.width(160.dp),
            readOnly = true,
            value = languages.first { it.first == currentValue }.second,
            label = { Text("") },
            trailingIcon = {
                Icon(
                    imageVector = if (expanded)
                        androidx.compose.material.icons.filled.KeyboardArrowUp
                    else
                        androidx.compose.material.icons.filled.KeyboardArrowDown,
                    contentDescription = ""
                )
            },
            onClick = { expanded = !expanded },
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            languages.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onChange(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun BufferSizeSelector(currentValue: Long, onChange: (Long) -> Unit) {
    val sizes = listOf(2000L, 5000L, 10000L, 20000L, 30000L)
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        menuAnchorType = MenuAnchorType.Primary
    ) {
        TextField(
            modifier = Modifier.width(160.dp),
            readOnly = true,
            value = "${currentValue / 1000} sec",
            label = { Text("") },
            trailingIcon = {
                Icon(
                    imageVector = if (expanded)
                        androidx.compose.material.icons.filled.KeyboardArrowUp
                    else
                        androidx.compose.material.icons.filled.KeyboardArrowDown,
                    contentDescription = ""
                )
            },
            onClick = { expanded = !expanded },
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            sizes.forEach { size ->
                DropdownMenuItem(
                    text = { Text("${size / 1000} sec") },
                    onClick = {
                        onChange(size)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SortOrderSelector(currentValue: String, onChange: (String) -> Unit) {
    val orders = listOf(
        "name" to stringResource(R.string.sort_by_name),
        "category" to stringResource(R.string.sort_by_category)
    )
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        menuAnchorType = MenuAnchorType.Primary
    ) {
        TextField(
            modifier = Modifier.width(160.dp),
            readOnly = true,
            value = orders.first { it.first == currentValue }.second,
            label = { Text("") },
            trailingIcon = {
                Icon(
                    imageVector = if (expanded)
                        androidx.compose.material.icons.filled.KeyboardArrowUp
                    else
                        androidx.compose.material.icons.filled.KeyboardArrowDown,
                    contentDescription = ""
                )
            },
            onClick = { expanded = !expanded },
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            orders.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onChange(value)
                        expanded = false
                    }
                )
            }
        }
    }
}
