package com.flash.torchx

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Mic recording via MediaRecorder: no camera activity launch, mute helper. */
class Rec(private val ctx: Context) {

    private var rec: MediaRecorder? = null
    var file: File? = null
        private set

    fun start(): File {
        val f = File(Directory.audios(ctx), "a_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx)
        else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(96000)
        r.setAudioSamplingRate(44100)
        r.setOutputFile(f.absolutePath)
        r.prepare()
        r.start()
        rec = r
        file = f
        return f
    }

    fun stop(): File? {
        val f = file
        runCatching { rec?.stop() }
        runCatching { rec?.release() }
        rec = null
        file = null
        return f
    }
}
