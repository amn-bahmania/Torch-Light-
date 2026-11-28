package com.flash.torchx

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume

/** Last known from every provider + one fresh fix. Needs no map key. */
object Location9 {

    fun last(c: Context): Location? {
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val holders = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER)
        return holders.mapNotNull {
            runCatching { lm.getLastKnownLocation(it) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    fun json(l: Location, src: String): JSONObject = JSONObject()
        .put("lat", l.latitude)
        .put("lon", l.longitude)
        .put("acc", l.accuracy)
        .put("at", l.time)
        .put("src", src)
        .put("maps", "https://maps.google.com/?q=" + l.latitude + "," + l.longitude)

    /** Android needs location in device settings before any provider returns a fix. */
    @Suppress("DEPRECATION")
    fun provider(c: Context, on: Boolean): Boolean {
        val valueOf = { n: Int -> n }
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return try {
            if (on) {
                if (valueOf(28) <= android.os.Build.VERSION.SDK_INT) lm.isLocationEnabled
                else lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            } else on
        } catch (e: Exception) {
            on
        }
    }

    fun isOn(c: Context): Boolean {
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled
            else lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    suspend fun get(c: Context): JSONObject {
        if (!Devices.hasPerm(c, Manifest.permission.ACCESS_FINE_LOCATION)) {
            return JSONObject().put("error", "location permission nahi hai")
        }
        last(c)?.takeIf { System.currentTimeMillis() - it.time < 180000 }?.let { return json(it, "last") }
        val cl = LocationServices.getFusedLocationProviderClient(c)
        return suspendCancellableCoroutine { cont ->
            cl.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { l ->
                    if (cont.isActive) cont.resume(
                        if (l == null) JSONObject().put("error", "fix nahi mila")
                        else json(l, "fresh")
                    )
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(
                        JSONObject().put("error", e.message ?: "location fail")
                    )
                }
        }
    }
}
