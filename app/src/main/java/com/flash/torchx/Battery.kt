package com.flash.torchx

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import org.json.JSONObject

object Battery {
    private fun st(c: Context): Intent? =
        c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    fun level(c: Context): Int {
        val i = st(c) ?: return -1
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        return if (l < 0 || s <= 0) -1 else l * 100 / s
    }

    fun charging(c: Context): Boolean {
        val i = st(c) ?: return false
        val s = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return s == BatteryManager.BATTERY_STATUS_CHARGING || s == BatteryManager.BATTERY_STATUS_FULL
    }

    fun read(c: Context): JSONObject {
        val i = st(c)
        val t = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return JSONObject()
            .put("level", level(c))
            .put("charging", charging(c))
            .put("temp", t / 10.0)
            .put("volt", (i?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0)
            .put("health", i?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0) ?: 0)
    }
}
