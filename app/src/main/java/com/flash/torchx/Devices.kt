package com.flash.torchx

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings

object Devices {
    val model: String get() = "${Build.MANUFACTURER} ${Build.MODEL}"
    val sdk: Int get() = Build.VERSION.SDK_INT

    fun label(c: Context): String {
        if (Config.deviceName.isNotBlank()) return Config.deviceName
        val n = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        return if (n.isBlank()) "Android" else n
    }

    /** Stable short hash of a device identifier — survives reinstall without Play services. */
    @SuppressLint("HardwareIds")
    fun id(c: Context): String {
        val raw = (Settings.Secure.getString(c.contentResolver, Settings.Secure.ANDROID_ID) ?: "") +
                Build.FINGERPRINT
        return raw.md5().take(12)
    }

    fun storage(): Pair<Long, Long> {
        return try {
            val st = StatFs(Environment.getDataDirectory().path)
            st.availableBytes to st.totalBytes
        } catch (e: Exception) {
            0L to 0L
        }
    }

    fun hasPerm(c: Context, p: String): Boolean =
        c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    fun allFiles(c: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager() else true
}

fun String.md5(): String =
    java.security.MessageDigest.getInstance("MD5").digest(toByteArray())
        .joinToString("") { "%02x".format(it) }

fun String.md5x(): String = md5()
