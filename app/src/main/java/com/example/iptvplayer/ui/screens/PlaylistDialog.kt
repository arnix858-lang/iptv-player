package com.example.iptvplayer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.iptvplayer.R
import com.example.iptvplayer.data.Playlist

@Composable
fun PlaylistDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    initialPlaylist: Playlist? = null
) {
    val name by remember { mutableStateOf(initialPlaylist?.name ?: "") }
    val url by remember { mutableStateOf(initialPlaylist?.url ?: "") }
    val epgUrl by remember { mutableStateOf(initialPlaylist?.epgUrl ?: "") }
    val nameError by remember { mutableStateOf(false) }
    val urlError by remember { mutableStateOf(false) }

    val isEditing = initialPlaylist != null

    Column(
        modifier = Modifier.padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (isEditing) stringResource(R.string.edit) else stringResource(R.string.add_playlist),
            fontSize = 20.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        )

        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = { name = it; nameError = false },
            label = { Text(stringResource(R.string.playlist_name)) },
            singleLine = true,
            isError = nameError,
            colors = TextFieldDefaults.textFieldColors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )

        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = url,
            onValueChange = { url = it; urlError = false },
            label = { Text(stringResource(R.string.playlist_url)) },
            singleLine = true,
            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(keyboardType = KeyboardType.Url),
            isError = urlError,
            colors = TextFieldDefaults.textFieldColors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )

        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = epgUrl,
            onValueChange = { epgUrl = it },
            label = { Text(stringResource(R.string.epg_url)) },
            singleLine = true,
            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(keyboardType = KeyboardType.Url),
            colors = TextFieldDefaults.textFieldColors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    var valid = true
                    if (name.isBlank()) { nameError = true; valid = false }
                    if (url.isBlank()) { urlError = true; valid = false }
                    if (valid) {
                        onSave(name, url, epgUrl)
                    }
                }
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}
