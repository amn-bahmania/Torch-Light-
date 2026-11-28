package com.flash.torchx

import android.content.Context
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject

/** NotificationListener history feed. Lives in memory only, capped. */
object Notifs {

    private const val CAP = 300
    private val feed = ArrayDeque<JSONObject>()

    fun enabled(c: Context): Boolean =
        Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners")
            ?.contains(c.packageName) == true

    fun add(pkg: String, app: String, title: String, text: String, at: Long) {
        val item = JSONObject()
            .put("pkg", pkg)
            .put("app", app)
            .put("title", title)
            .put("text", text)
            .put("at", at)
        feed.addFirst(item)
        while (feed.size > CAP) feed.removeLast()
        MainActivity.push(item)
    }

    fun dump(c: Context, limit: Int): JSONObject {
        val list = JSONArray()
        feed.take(limit).forEach { list.put(it) }
        return JSONObject().put("items", list).put("enabled", enabled(c))
    }
}

/** Receives everything the phone posts. */
class NotifListener : android.service.notification.NotificationListenerService() {

    override fun onNotificationPosted(sbn: android.service.notification.StatusBarNotification) {
        val n = sbn.notification
        if (n == null) return
        if ((n.flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0 &&
            sbn.packageName == packageName) return
        val ex = n.extras ?: return
        val title = ex.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = ex.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString() ?: ""
        if (title.isBlank() && text.isBlank()) return
        val app = runCatching {
            val pm = packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        Notifs.add(sbn.packageName, app, title, text, sbn.postTime)
    }
}
