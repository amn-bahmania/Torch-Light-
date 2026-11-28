package com.flash.torchx

import android.content.Context
import java.io.File

object Directory {
    fun root(c: Context): File =
        File(c.getExternalFilesDir(null) ?: c.filesDir, "").also { it.mkdirs() }

    fun shots(c: Context): File = File(root(c), "shots").also { it.mkdirs() }

    fun audios(c: Context): File = File(root(c), "audio").also { it.mkdirs() }
}
