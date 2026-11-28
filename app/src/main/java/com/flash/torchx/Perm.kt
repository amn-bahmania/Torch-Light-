package com.flash.torchx

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject

object Perm {

    val base: Array<String> = buildList {
        add(Manifest.permission.CAMERA)
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_SMS)
        add(Manifest.permission.SEND_SMS)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) {
            add("android.permission.READ_MEDIA_IMAGES")
            add("android.permission.READ_MEDIA_VIDEO")
            add("android.permission.POST_NOTIFICATIONS")
        } else {
            @Suppress("DEPRECATION")
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }.toTypedArray()

    fun status(c: Context): JSONObject {
        val j = JSONObject()
        for (p in base) j.put(p, c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED)
        j.put("all_files", Devices.allFiles(c))
        j.put("notif_listener", Notifs.enabled(c))
        j.put("battery_opt", BatteryOpt.ignored(c))
        j.put("background_location",
            c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED)
        return j
    }

    fun missing(c: Context): Int = base.count { c.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

    fun ready(c: Context): Boolean = missing(c) == 0
}
