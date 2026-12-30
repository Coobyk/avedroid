package com.inboxdeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.inboxdeck.data.AppTheme
import com.inboxdeck.data.Appearance
import com.inboxdeck.data.BuiltInThemes
import com.inboxdeck.data.ThemeColors
import com.inboxdeck.data.ThemeStrings
import com.inboxdeck.data.parseThemeColor

data class Accents(val done: Color, val later: Color, val trash: Color)

val LocalAccents = compositionLocalOf {
    Accents(Color(0xFF2E7D32), Color(0xFFB26A1B), Color(0xFFC0392B))
}

val LocalThemeStrings = compositionLocalOf { ThemeStrings() }

@Composable
fun InboxDeckTheme(
    appearance: Appearance,
    theme: AppTheme = BuiltInThemes.InboxDeck,
    content: @Composable () -> Unit,
) {
    val dark = when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    val palette = if (dark) theme.dark else theme.light
    CompositionLocalProvider(
        LocalAccents provides Accents(
            done = parseThemeColor(palette.done),
            later = parseThemeColor(palette.later),
            trash = parseThemeColor(palette.trash),
        ),
        LocalThemeStrings provides theme.strings,
    ) {
        MaterialTheme(colorScheme = palette.toColorScheme(dark), content = content)
    }
}

fun ThemeColors.toColorScheme(dark: Boolean = false): ColorScheme {
    fun c(hex: String, fallback: Long = 0xFF111114): Color = parseThemeColor(hex, fallback)
    return if (dark) {
        darkColorScheme(
            primary = c(primary),
            onPrimary = c(onPrimary),
            primaryContainer = c(primaryContainer),
            onPrimaryContainer = c(onPrimaryContainer),
            secondary = c(secondary),
            onSecondary = c(onSecondary),
            background = c(background),
            onBackground = c(onBackground),
            surface = c(surface),
            onSurface = c(onSurface),
            surfaceVariant = c(surfaceVariant),
            onSurfaceVariant = c(onSurfaceVariant),
            outline = c(outline),
            outlineVariant = c(outlineVariant),
            error = c(error),
        )
    } else {
        lightColorScheme(
            primary = c(primary),
            onPrimary = c(onPrimary),
            primaryContainer = c(primaryContainer),
            onPrimaryContainer = c(onPrimaryContainer),
            secondary = c(secondary),
            onSecondary = c(onSecondary),
            background = c(background),
            onBackground = c(onBackground),
            surface = c(surface),
            onSurface = c(onSurface),
            surfaceVariant = c(surfaceVariant),
            onSurfaceVariant = c(onSurfaceVariant),
            outline = c(outline),
            outlineVariant = c(outlineVariant),
            error = c(error),
        )
    }
}
