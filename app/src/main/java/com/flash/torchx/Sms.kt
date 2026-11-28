package com.flash.torchx

import android.content.ContentValues
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager
import org.json.JSONArray
import org.json.JSONObject

object Sms {

    fun read(limit: Int): JSONObject {
        val list = JSONArray()
        App.ctx.contentResolver.query(
            Uri.parse("content://sms"), arrayOf("_id", "address", "body", "date", "type"),
            null, null, "date DESC"
        )?.use { c ->
            while (c.moveToNext() && list.length() < limit) {
                list.put(
                    JSONObject()
                        .put("id", c.getString(0))
                        .put("from", c.getString(1) ?: "?")
                        .put("body", c.getString(2) ?: "")
                        .put("date", c.getLong(3))
                        .put("type", c.getInt(4))
                )
            }
        }
        return JSONObject().put("items", list)
    }

    fun send(to: String, text: String): JSONObject {
        val mgr = if (android.os.Build.VERSION.SDK_INT >= 31)
            App.ctx.getSystemService(SmsManager::class.java)
        else @Suppress("DEPRECATION") SmsManager.getDefault()
        val parts = mgr.divideMessage(text)
        mgr.sendMultipartTextMessage(to, null, parts, null, null)
        // keep a copy so it shows in the phone's thread list
        runCatching {
            val v = ContentValues()
            v.put("address", to)
            v.put("body", text)
            v.put("date", System.currentTimeMillis())
            v.put("type", 2)
            v.put("read", 1)
            App.ctx.contentResolver.insert(Uri.parse("content://sms/sent"), v)
        }
        return JSONObject().put("queued", true).put("parts", parts.size)
    }

    fun contacts(): JSONObject {
        val list = JSONArray()
        App.ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf("display_name", "data1"), null, null, "display_name ASC"
        )?.use { c ->
            while (c.moveToNext() && list.length() < 400) {
                list.put(
                    JSONObject()
                        .put("name", c.getString(0) ?: "?")
                        .put("number", c.getString(1) ?: "")
                )
            }
        }
        return JSONObject().put("items", list)
    }
}
