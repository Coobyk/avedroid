package com.inboxdeck.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Switches the launcher icon / app label by toggling activity-alias entries
 * declared in AndroidManifest.xml. Each alias carries its own label + icon,
 * so the set of possible identities is fixed at build time.
 */
object LauncherManager {

    private const val DEFAULT = "com.inboxdeck.LauncherDefault"
    private const val AVEC = "com.inboxdeck.LauncherAvec"

    private val components = listOf(DEFAULT, AVEC)

    fun apply(context: Context, preset: String?) {
        val wanted = when (preset?.lowercase()) {
            "avec" -> AVEC
            else -> DEFAULT
        }
        val pm = context.packageManager
        components.forEach { name ->
            val state = if (name == wanted) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(context, name),
                    state,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
