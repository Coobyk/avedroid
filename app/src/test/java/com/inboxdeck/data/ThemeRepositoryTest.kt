package com.inboxdeck.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeRepositoryTest {

    private fun zipOf(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun installsThemeFromZip_andRemovesIt() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemeRepository(context)
        val zip = zipOf(
            "theme.json" to """
                {
                  "id": "ocean",
                  "name": "Ocean",
                  "author": "someone",
                  "light": {
                    "primary": "#0055AA",
                    "background": "#F0F6FF",
                    "surface": "#FFFFFF"
                  }
                }
            """.trimIndent(),
        )
        val result = repo.install(zip)
        assertTrue(result.isSuccess)
        val theme = result.getOrThrow()
        assertEquals("ocean", theme.id)
        assertEquals("Ocean", theme.name)
        assertEquals("#0055AA", theme.light.primary)
        assertFalse(theme.builtIn)
        assertTrue(repo.all().any { it.id == "ocean" })
        assertTrue(repo.remove("ocean"))
        assertFalse(repo.all().any { it.id == "ocean" })
    }

    @Test
    fun themeZipCanOverrideStrings() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemeRepository(context)
        val zip = zipOf(
            "theme.json" to """
                {
                  "id": "retro",
                  "name": "Retro",
                  "light": { "primary": "#4F5BD5", "background": "#F6F6F9", "surface": "#FFFFFF" },
                  "strings": { "appName": "RetroMail", "holdToDictate": "Hold to talk" }
                }
            """.trimIndent(),
        )
        val theme = repo.install(zip).getOrThrow()
        assertEquals("RetroMail", theme.strings.appName)
        assertEquals("Hold to talk", theme.strings.holdToDictate)
        assertEquals("Low priority", theme.strings.lowPriority)
        assertTrue(repo.remove(theme.id))
    }

    @Test
    fun themeZipCanSelectLauncherPreset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemeRepository(context)
        val zip = zipOf(
            "theme.json" to """
                {
                  "id": "avec-preset",
                  "name": "Avec Preset",
                  "light": { "primary": "#4F5BD5", "background": "#F6F6F9", "surface": "#FFFFFF" },
                  "launcher": "avec"
                }
            """.trimIndent(),
        )
        val theme = repo.install(zip).getOrThrow()
        assertEquals("avec", theme.launcher)
        assertTrue(repo.remove(theme.id))
    }

    @Test
    fun rejectsZipWithoutThemeJson() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemeRepository(context)
        val zip = zipOf("readme.txt" to "hello")
        assertTrue(repo.install(zip).isFailure)
    }

    @Test
    fun builtInThemesAreAlwaysAvailable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemeRepository(context)
        val ids = repo.all().map { it.id }
        assertTrue("default" in ids)
        assertTrue("classic" in ids)
    }

    @Test
    fun importedThemeCannotShadowABuiltInId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemeRepository(context)
        val zip = zipOf(
            "theme.json" to """
                {
                  "id": "default",
                  "name": "Shadow",
                  "light": { "primary": "#111111", "background": "#FFFFFF", "surface": "#FFFFFF" }
                }
            """.trimIndent(),
        )
        val theme = repo.install(zip).getOrThrow()
        assertEquals("default-custom", theme.id)
        assertTrue(repo.remove(theme.id))
    }
}
