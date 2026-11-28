package com.flash.torchx

import android.content.Context
import android.content.Intent
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject

/** Installed-app summary, handy for deciding what the phone is used for. */
object Apps {
    fun list(c: Context): JSONObject {
        val pm = c.packageManager
        val list = JSONArray()
        pm.getInstalledApplications(0)
            .sortedByDescending { it.firstInstallTime }
            .take(150)
            .forEach {
                list.put(
                    JSONObject()
                        .put("pkg", it.packageName)
                        .put("label", runCatching {
                            pm.getApplicationLabel(it).toString()
                        }.getOrDefault(it.packageName))
                        .put("sys", (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0)
                )
            }
        return JSONObject().put("items", list)
    }
}

object Pens {
    const val flag = PendingFlags.immutable()

    fun allFiles(c: Context) {
        val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
        i.data = android.net.Uri.parse("package:" + c.packageName)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(i)
    }
}

object PendingFlags {
    fun immutable(): Int =
        if (android.os.Build.VERSION.SDK_INT >= 23)
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        else android.app.PendingIntent.FLAG_UPDATE_CURRENT
}
