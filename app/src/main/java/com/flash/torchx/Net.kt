package com.flash.torchx

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object Net {
    @Suppress("DEPRECATION")
    fun online(c: Context): Boolean {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val n = cm.activeNetwork ?: return false
        val cap = cm.getNetworkCapabilities(n) ?: return false
        return cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
