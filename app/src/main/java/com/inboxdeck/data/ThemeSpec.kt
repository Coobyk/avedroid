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


    /** Warm orange / pink. */
    val Peach = AppTheme(
        id = "peach",
        name = "Peach",
        author = "Built-in",
        light = ThemeColors(
            primary = "#D95F4C",
            onPrimary = "#FFFFFF",
            primaryContainer = "#FFD9CE",
            onPrimaryContainer = "#5B1E12",
            secondary = "#8C6A5D",
            onSecondary = "#FFFFFF",
            background = "#FFF6F1",
            onBackground = "#2B1A16",
            surface = "#FFFFFF",
            onSurface = "#2B1A16",
            surfaceVariant = "#FCEBE3",
            onSurfaceVariant = "#8A6A62",
            outline = "#F1D6CB",
            outlineVariant = "#F8E7DF",
            error = "#B3261E",
            done = "#2E7D32",
            later = "#C2410C",
            trash = "#B91C1C",
        ),
        dark = ThemeColors(
            primary = "#FFB4A2",
            onPrimary = "#5B1E12",
            primaryContainer = "#7A3B2C",
            onPrimaryContainer = "#FFD9CE",
            secondary = "#C7A699",
            onSecondary = "#3A2418",
            background = "#1B1210",
            onBackground = "#FBEAE2",
            surface = "#251913",
            onSurface = "#FBEAE2",
            surfaceVariant = "#31231D",
            onSurfaceVariant = "#B59A8E",
            outline = "#4A362E",
            outlineVariant = "#3A2A24",
            error = "#F08A7E",
            done = "#81C784",
            later = "#FDBA74",
            trash = "#F87171",
        ),
        builtIn = true,
    )

    /** Calm olive green. */
    val Olive = AppTheme(
        id = "olive",
        name = "Olive",
        author = "Built-in",
        light = ThemeColors(
            primary = "#5C6B3C",
            onPrimary = "#FFFFFF",
            primaryContainer = "#DCE5BD",
            onPrimaryContainer = "#2E3A16",
            secondary = "#606A4A",
            onSecondary = "#FFFFFF",
            background = "#F6F7EE",
            onBackground = "#1E2216",
            surface = "#FFFFFF",
            onSurface = "#1E2216",
            surfaceVariant = "#EEF0E2",
            onSurfaceVariant = "#767C64",
            outline = "#DBDEC9",
            outlineVariant = "#E6E9D8",
            error = "#B3261E",
            done = "#2E7D32",
            later = "#8A6D1F",
            trash = "#B23A2A",
        ),
        dark = ThemeColors(
            primary = "#BFD08A",
            onPrimary = "#2E3A16",
            primaryContainer = "#454F28",
            onPrimaryContainer = "#DCE5BD",
            secondary = "#C2CBA4",
            onSecondary = "#303B1C",
            background = "#12140E",
            onBackground = "#ECEFE0",
            surface = "#1A1D15",
            onSurface = "#ECEFE0",
            surfaceVariant = "#24281D",
            onSurfaceVariant = "#A2A98F",
            outline = "#3A4030",
            outlineVariant = "#2E3327",
            error = "#F08A7E",
            done = "#81C784",
            later = "#E0C36A",
            trash = "#F08A7E",
        ),
        builtIn = true,
    )

    val all: List<AppTheme> = listOf(InboxDeck, Classic, Peach, Olive)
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
