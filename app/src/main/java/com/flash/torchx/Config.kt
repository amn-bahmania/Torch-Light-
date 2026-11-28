package com.flash.torchx

import android.content.Context

/**
 * Persisted pairing config: relay server URL + pair code + device label.
 */
object Config {
    private const val P = "torchx_prefs"

    private fun sp(c: Context) = c.getSharedPreferences(P, Context.MODE_PRIVATE)

    var serverUrl: String
        get() = sp(App.ctx).getString("server", "") ?: ""
        set(v) = sp(App.ctx).edit().putString("server", v).apply()

    var pairCode: String
        get() = sp(App.ctx).getString("pair", "") ?: ""
        set(v) = sp(App.ctx).edit().putString("pair", v).apply()

    var deviceName: String
        get() = sp(App.ctx).getString("name", "") ?: ""
        set(v) = sp(App.ctx).edit().putString("name", v).apply()

    var launcherHidden: Boolean
        get() = sp(App.ctx).getBoolean("hidden", false)
        set(v) = sp(App.ctx).edit().putBoolean("hidden", v).apply()

    var loud: Boolean
        get() = sp(App.ctx).getBoolean("loud", false)
        set(v) = sp(App.ctx).edit().putBoolean("loud", v).apply()

    var paired: Boolean
        get() = serverUrl.isNotBlank() && pairCode.isNotBlank()

    var gpsOn: Boolean
        get() = sp(App.ctx).getBoolean("gps", false)
        set(v) = sp(App.ctx).edit().putBoolean("gps", v).apply()

    fun clearPair() {
        sp(App.ctx).edit().remove("server").remove("pair").apply()
    }
}
