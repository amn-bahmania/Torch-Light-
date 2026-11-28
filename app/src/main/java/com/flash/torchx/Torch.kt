package com.flash.torchx

import android.content.Context
import android.os.Build
import android.os.PowerManager

object Power {
    private var wake: PowerManager.WakeLock? = null

    fun hold(c: Context) {
        if (wake?.isHeld == true) return
        val pm = c.getSystemService(Context.POWER_SERVICE) as PowerManager
        wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "torchx:core").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    fun release() {
        runCatching { wake?.takeIf { it.isHeld }?.release() }
        wake = null
    }
}
