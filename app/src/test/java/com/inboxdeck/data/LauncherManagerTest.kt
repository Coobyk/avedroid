package com.inboxdeck.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LauncherManagerTest {

    @Test
    fun applyingAvecEnablesItsAliasAndDisablesDefault() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LauncherManager.apply(context, "avec")
        val pm = context.packageManager
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            pm.getComponentEnabledSetting(ComponentName(context, "com.inboxdeck.LauncherAvec")),
        )
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            pm.getComponentEnabledSetting(ComponentName(context, "com.inboxdeck.LauncherDefault")),
        )
    }

    @Test
    fun applyingDefaultRestoresTheDefaultAlias() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LauncherManager.apply(context, "avec")
        LauncherManager.apply(context, null)
        val pm = context.packageManager
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            pm.getComponentEnabledSetting(ComponentName(context, "com.inboxdeck.LauncherDefault")),
        )
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            pm.getComponentEnabledSetting(ComponentName(context, "com.inboxdeck.LauncherAvec")),
        )
    }
}
