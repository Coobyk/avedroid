package com.inboxdeck.data

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class ThemeColors(
    val primary: String = "#0F766E",
    val onPrimary: String = "#FFFFFF",
    val primaryContainer: String = "#CCFBF1",
    val onPrimaryContainer: String = "#134E4A",
    val secondary: String = "#5B5F71",
    val onSecondary: String = "#FFFFFF",
    val background: String = "#F6F6F9",
    val onBackground: String = "#111114",
    val surface: String = "#FFFFFF",
    val onSurface: String = "#111114",
    val surfaceVariant: String = "#F1F1F5",
    val onSurfaceVariant: String = "#8A8A8E",
    val outline: String = "#E3E3E9",
    val outlineVariant: String = "#EDEDF2",
    val error: String = "#C0392B",
    val done: String = "#2E7D32",
    val later: String = "#B26A1B",
    val trash: String = "#C0392B",
)

/**
 * A theme definition. A zip file placed in the app's theme folder is:
 *
 *   theme.json   (this shape, with `light` required and `dark` optional)
 *   logo.png     (optional — replaces the big "A" on the sign-in screen)
 */
@Serializable
data class ThemeSpec(
    val id: String,
    val name: String,
    val author: String = "",
    val light: ThemeColors,
    val dark: ThemeColors? = null,
    val logo: String? = null,
    val strings: Map<String, String> = emptyMap(),
    /** Launcher identity preset: "default" or "avec". */
    val launcher: String? = null,
)

data class AppTheme(
    val id: String,
    val name: String,
    val author: String,
    val light: ThemeColors,
    val dark: ThemeColors,
    val logoFile: File? = null,
    val builtIn: Boolean = false,
    val strings: ThemeStrings = ThemeStrings(),
    val launcher: String? = null,
)

object BuiltInThemes {

    val InboxDeck = AppTheme(
        id = "default",
        name = "InboxDeck",
        author = "Built-in",
        light = ThemeColors(),
        dark = ThemeColors(
            primary = "#5EEAD4",
            onPrimary = "#003733",
            primaryContainer = "#115E59",
            onPrimaryContainer = "#CCFBF1",
            secondary = "#B9BDD1",
            onSecondary = "#1B1E2B",
            background = "#0D0D10",
            onBackground = "#F2F2F5",
            surface = "#1A1A1F",
            onSurface = "#F2F2F5",
            surfaceVariant = "#232329",
            onSurfaceVariant = "#9A9AA2",
            outline = "#2E2E36",
            outlineVariant = "#26262D",
            error = "#F08A7E",
        ),
        builtIn = true,
    )

    /** The original indigo/blue look. */
    val Classic = AppTheme(
        id = "classic",
        name = "Classic",
        author = "Built-in",
        light = ThemeColors(
            primary = "#4F5BD5",
            onPrimary = "#FFFFFF",
            primaryContainer = "#E2E4FF",
            onPrimaryContainer = "#1B1F5C",
            secondary = "#5B5F71",
            onSecondary = "#FFFFFF",
            background = "#F6F6F9",
            onBackground = "#111114",
            surface = "#FFFFFF",
            onSurface = "#111114",
            surfaceVariant = "#F1F1F5",
            onSurfaceVariant = "#8A8A8E",
            outline = "#E3E3E9",
            outlineVariant = "#EDEDF2",
            error = "#C0392B",
        ),
        dark = ThemeColors(
            primary = "#8E97FF",
            onPrimary = "#14163A",
            primaryContainer = "#2A2F6E",
            onPrimaryContainer = "#E2E4FF",
            secondary = "#B9BDD1",
            onSecondary = "#1B1E2B",
            background = "#0D0D10",
            onBackground = "#F2F2F5",
            surface = "#1A1A1F",
            onSurface = "#F2F2F5",
            surfaceVariant = "#232329",
            onSurfaceVariant = "#9A9AA2",
            outline = "#2E2E36",
            outlineVariant = "#26262D",
            error = "#F08A7E",
        ),
        builtIn = true,
    )

    val all: List<AppTheme> = listOf(InboxDeck, Classic)
}

fun parseThemeColor(hex: String, fallback: Long = 0xFF111114): Color {
    val clean = hex.trim().removePrefix("#")
    return runCatching {
        when (clean.length) {
            6 -> Color(0xFF000000L or clean.toLong(16))
            8 -> Color(clean.toLong(16))
            else -> Color(fallback)
        }
    }.getOrElse { Color(fallback) }
}
