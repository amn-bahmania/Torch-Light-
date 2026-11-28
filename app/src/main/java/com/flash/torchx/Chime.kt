package com.flash.torchx

import android.content.Context
import android.media.AudioManager

/**
 * Volume to 1 while silent, back on stop. On Android 12+ the camera itself runs silent;
 * the mode toggle is kept for older devices that click and for any app-caused dings.
 */
object Chime {
    private var saved = -1

    fun mute(c: Context) {
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (saved >= 0) return
        saved = am.getStreamVolume(AudioManager.STREAM_SYSTEM)
        runCatching { am.setStreamVolume(AudioManager.STREAM_SYSTEM, 0, 0) }
    }

    fun restore(c: Context) {
        if (saved < 0) return
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        runCatching { am.setStreamVolume(AudioManager.STREAM_SYSTEM, saved, 0) }
        saved = -1
    }
}
