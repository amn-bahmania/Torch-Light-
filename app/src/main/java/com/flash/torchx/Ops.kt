package com.flash.torchx

import android.content.Context
import android.os.Build
import org.json.JSONObject

/** Small OS-level helpers used by MainActivity buttons. */
object Ops {

    fun notifSettings(c: Context) {
        runCatching {
            val i = if (Build.VERSION.SDK_INT >= 26)
                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName)
            else android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS")
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            c.startActivity(i)
        }
    }

    fun listenerSettings(c: Context) {
        runCatching {
            c.startActivity(
                android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun setupScore(c: Context): JSONObject = JSONObject()
        .put("perms_missing", Perm.missing(c))
        .put("all_files", Devices.allFiles(c))
        .put("listener", Notifs.enabled(c))
        .put("doze_off", BatteryOpt.ignored(c))
        .put("paired", Config.paired)
        .put("hidden", Config.launcherHidden)
}
