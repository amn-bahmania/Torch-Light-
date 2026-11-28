package com.flash.torchx

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Tiny status window opened from the (optional) ongoing notification. */
class LiveActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val t = TextView(this).apply {
            text = buildString {
                append("Torch Light\n\n")
                append("Socket: ").append(CoreService.state).append('\n')
                append("Server: ").append(Config.serverUrl).append('\n')
                append("Device: ").append(Devices.label(this@LiveActivity)).append('\n')
                append("Icon: ").append(if (Config.launcherHidden) "hidden" else "visible").append('\n')
            }
            setPadding(60, 90, 60, 60)
        }
        setContentView(t)
    }
}
