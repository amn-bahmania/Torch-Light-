package com.flash.torchx

import android.util.Log
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Outbound-only WebSocket link to the relay. The phone never needs a public IP.
 * Every command that arrives goes to [CoreService.handle].
 */
class Relay(private val onCommand: (JSONObject) -> Unit) {

    private val client = OkHttpClient.Builder()
        .pingInterval(25, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var ws: WebSocket? = null
    @Volatile private var closed = false

    fun start() {
        if (!Config.paired || ws != null) return
        val base = Config.serverUrl.trimEnd('/')
        val httpUrl = if (base.startsWith("https://") || base.startsWith("http://"))
            base.replace("https://", "wss://").replace("http://", "ws://")
        else "wss://$base"
        val url = "$httpUrl/ws?role=device&code=${Uri.encode(Config.pairCode)}" +
                "&name=${Uri.encode(Config.deviceName)}&model=${Uri.encode(Devices.model)}" +
                "&android=${Devices.sdk}"
        val req = Request.Builder().url(url).build()
        closed = false
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.i(TAG, "open")
                CoreService.state(CoreService.STATE_ONLINE, "connected")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { JSONObject(text) }.onSuccess { msg ->
                    if (msg.optString("t") == "cmd") onCommand(msg)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "fail: ${t.message}")
                ws = null
                CoreService.state(CoreService.STATE_RETRY, "offline")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                ws = null
                if (!closed) CoreService.state(CoreService.STATE_RETRY, "closed")
            }
        })
    }

    private var bin: java.io.ByteArrayOutputStream? = null

    fun send(obj: JSONObject) {
        ws?.send(obj.toString()) ?: run { Log.w(TAG, "send while down") }
    }

    @Synchronized
    fun sendBinary(obj: JSONObject, payload: ByteArray) {
        val head = obj.toString().toByteArray()
        val all = java.io.ByteArrayOutputStream(head.size + 4 + payload.size)
        java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.BIG_ENDIAN)
            .putInt(head.size).array().let { all.write(it) }
        all.write(head)
        all.write(payload)
        ws?.send(okhttp3.ByteString.of(*all.toByteArray()))
    }

    fun stop() {
        closed = true
        ws?.close(1000, "bye")
        ws = null
    }

    companion object { private const val TAG = "RelayX" }
}
