package com.inboxdeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.inboxdeck.data.Appearance

object InboxDeckPalette {
    val Done = Color(0xFF2E7D32)
    val Later = Color(0xFFB26A1B)
    val Trash = Color(0xFFC0392B)
    val Accent = Color(0xFF0F766E)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF5B5F71),
    onSecondary = Color.White,
    background = Color(0xFFF6F6F9),
    onBackground = Color(0xFF111114),
    surface = Color.White,
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFF1F1F5),
    onSurfaceVariant = Color(0xFF8A8A8E),
    outline = Color(0xFFE3E3E9),
    outlineVariant = Color(0xFFEDEDF2),
    error = Color(0xFFC0392B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFB9BDD1),
    onSecondary = Color(0xFF1B1E2B),
    background = Color(0xFF0D0D10),
    onBackground = Color(0xFFF2F2F5),
    surface = Color(0xFF1A1A1F),
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF232329),
    onSurfaceVariant = Color(0xFF9A9AA2),
    outline = Color(0xFF2E2E36),
    outlineVariant = Color(0xFF26262D),
    error = Color(0xFFF08A7E),
)

@Composable
fun InboxDeckTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content,
    )
}
