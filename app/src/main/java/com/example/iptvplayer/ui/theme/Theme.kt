package com.example.iptvplayer.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.iptvplayer.data.PreferencesRepository
import kotlinx.coroutines.launch

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    primaryContainer = Color(0xFF4F378B),
    secondary = Color(0xFFCCC2DC),
    secondaryContainer = Color(0xFF4A4458),
    tertiary = Color(0xFFEFB8C8),
    tertiaryContainer = Color(0xFF633B48),
    surface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFF49454F),
    background = Color(0xFF1C1B1F),
    error = Color(0xFFF2B8B5),
    onPrimary = Color(0xFF381E72),
    onPrimaryContainer = Color(0xFFEADDFF),
    onSecondary = Color(0xFF332D41),
    onSecondaryContainer = Color(0xFFE8DEF8),
    onTertiary = Color(0xFF492532),
    onTertiaryContainer = Color(0xFFFFD8E4),
    onSurface = Color(0xFFE6E1E5),
    onSurfaceVariant = Color(0xFFCAC4D0),
    onBackground = Color(0xFFE6E1E5),
    onError = Color(0xFF601410),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    shadow = Color(0xFF000000),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE6E1E5),
    inversePrimary = Color(0xFF6750A4)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    primaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFF625B71),
    secondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFF7D5260),
    tertiaryContainer = Color(0xFFFFD8E4),
    surface = Color(0xFFFFFBFE),
    surfaceVariant = Color(0xFFE7E0EC),
    background = Color(0xFFFFFBFE),
    error = Color(0xFFB3261E),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF21005D),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF1D192B),
    onTertiary = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF31111D),
    onSurface = Color(0xFF1C1B1F),
    onSurfaceVariant = Color(0xFF49454F),
    onBackground = Color(0xFF1C1B1F),
    onError = Color(0xFFFFFFFF),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    shadow = Color(0xFF000000),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF313033),
    inversePrimary = Color(0xFFD0BCFF)
)

@Composable
fun IPTVTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@Composable
fun rememberThemePreference(): Int {
    val prefs = PreferencesRepository.getInstance()
    val theme by prefs.themeFlow.collectAsStateWithLifecycle(0)
    return theme
}

@Composable
fun observeThemeChanges(activity: Activity, onThemeChange: (Int) -> Unit) {
    val context = LocalContext.current
    val prefs = PreferencesRepository.getInstance()
    
    androidx.lifecycle.lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            prefs.themeFlow.collect { theme ->
                onThemeChange(theme)
            }
        }
    }
}
