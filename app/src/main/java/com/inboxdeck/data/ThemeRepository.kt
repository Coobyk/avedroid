package com.inboxdeck.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Built-in themes plus any theme zip the user imported from Settings → Themes.
 * Imported themes live in `filesDir/themes/<id>/`.
 */
class ThemeRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val root = File(context.filesDir, "themes")

    fun all(): List<AppTheme> = BuiltInThemes.all + installed()

    fun byId(id: String): AppTheme = all().firstOrNull { it.id == id } ?: BuiltInThemes.InboxDeck

    fun installed(): List<AppTheme> {
        if (!root.isDirectory) return emptyList()
        return root.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { readInstalled(it) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
    }

    private fun readInstalled(dir: File): AppTheme? {
        val specFile = File(dir, "theme.json")
        if (!specFile.isFile) return null
        val spec = runCatching { json.decodeFromString<ThemeSpec>(specFile.readText()) }.getOrNull() ?: return null
        val logo = spec.logo?.let { File(dir, it) }?.takeIf { it.isFile }
        return AppTheme(
            id = dir.name,
            name = spec.name.ifBlank { dir.name },
            author = spec.author,
            light = spec.light,
            dark = spec.dark ?: spec.light,
            logoFile = logo,
            builtIn = false,
            strings = ThemeStrings().withOverrides(spec.strings),
            launcher = spec.launcher,
        )
    }

    /** Installs a theme from an uploaded zip. Returns the parsed theme or a readable error. */
    fun install(zipBytes: ByteArray): Result<AppTheme> = runCatching {
        val temp = File(context.cacheDir, "theme-import-${System.currentTimeMillis()}")
        temp.mkdirs()
        var sawJson = false
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.removePrefix("./")
                if (!entry.isDirectory && !name.contains("..") && !name.startsWith("/")) {
                    val out = File(temp, name)
                    out.parentFile?.mkdirs()
                    out.outputStream().use { zip.copyTo(it) }
                    if (name == "theme.json") sawJson = true
                }
                entry = zip.nextEntry
            }
        }
        val specFile = File(temp, "theme.json")
        if (!sawJson || !specFile.isFile) throw IllegalArgumentException("Zip has no theme.json")
        val spec = json.decodeFromString<ThemeSpec>(specFile.readText())

        var id = spec.id.lowercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .ifBlank { "custom-${System.currentTimeMillis()}" }
        if (BuiltInThemes.all.any { it.id == id }) id = "$id-custom"

        val dest = File(root, id)
        if (dest.exists()) dest.deleteRecursively()
        root.mkdirs()
        temp.copyRecursively(dest, overwrite = true)
        temp.deleteRecursively()
        readInstalled(dest) ?: throw IllegalStateException("Invalid theme")
    }

    fun remove(id: String): Boolean {
        val dir = File(root, id)
        return dir.isDirectory && dir.deleteRecursively()
    }
}
