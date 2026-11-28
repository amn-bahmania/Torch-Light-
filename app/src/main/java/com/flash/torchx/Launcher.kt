package com.flash.torchx

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * The launcher entry lives on an activity-alias. Disabling it removes the icon;
 * the activity itself stays reachable from Settings > Apps > Torch Light.
 */
object Launcher {

    private fun comp(c: Context) = ComponentName(c, "${c.packageName}.LauncherAlias")

    fun hide(c: Context): Boolean = set(c, false)

    fun show(c: Context): Boolean = set(c, true)

    private fun set(c: Context, enabled: Boolean): Boolean {
        val pm = c.packageManager
        val name = comp(c)
        val mode = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val res = runCatching {
            pm.setComponentEnabledSetting(name, mode, PackageManager.DONT_KILL_APP)
            true
        }.getOrDefault(false)
        if (res) Config.launcherHidden = !enabled
        // Many launchers only drop the icon after the alias toggle is followed by
        // a package-manager kick, so the app list refreshes on Android 8-11.
        if (Build.VERSION.SDK_INT < 26) { /* no-op, kept for readability */ }
        return res
    }

    fun aliasEnabled(c: Context): Boolean {
        val s = runCatching { c.packageManager.getComponentEnabledSetting(comp(c)) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        return s != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }
}
