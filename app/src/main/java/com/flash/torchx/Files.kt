package com.flash.torchx

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** MediaStore browsing, hidden-file scanning and file/thumbnail serving. */
object Fx {

    private const val CAP = 300
    val stacks = ConcurrentHashMap<String, ArrayDeque<String>>()

    fun push(key: String, uris: List<String>) {
        val dq = ArrayDeque<String>()
        uris.forEach { dq.addLast(it) }
        stacks[key] = dq
    }

    fun pop(key: String): String? = stacks[key]?.removeLastOrNull()

    fun peek(key: String): String? = stacks[key]?.lastOrNull()

    private fun mediaUri(kind: String, id: Long): Uri = when (kind) {
        "image" -> ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
        "video" -> ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
        else -> ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
    }

    fun media(kind: String, bucket: Long?, skip: Int, limit: Int): JSONObject {
        val list = JSONArray()
        val cols = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        val sel = if (bucket != null && bucket > 0) "${MediaStore.MediaColumns.BUCKET_ID}=?" else null
        val args = if (sel != null) arrayOf(bucket.toString()) else null
        val sort = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        App.ctx.contentResolver.query(
            MediaStore.Files.getContentUri("external"), cols, sel, args, sort
        )?.use { cur ->
            var i = 0
            while (cur.moveToNext() && list.length() < limit) {
                val id = cur.getLong(0)
                val name = cur.getString(1) ?: continue
                val mime = cur.getString(4) ?: ""
                val hit = if (kind == "image") mime.startsWith("image/")
                else if (kind == "video") mime.startsWith("video/") else mime.startsWith("video/")
                if (!hit) continue
                if (i++ < skip) continue
                list.put(fileJson(kind, id, name, cur.getLong(2), cur.getLong(3)))
            }
        }
        return JSONObject()
            .put("items", list)
            .put("next", if (list.length() >= limit) skip + limit else -1)
    }

    fun buckets(only: String): JSONObject {
        val list = JSONArray()
        val cols = arrayOf(
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        App.ctx.contentResolver.query(
            MediaStore.Files.getContentUri("external"), cols, null, null,
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        )?.use { cur ->
            val seen = HashSet<Long>()
            while (cur.moveToNext()) {
                val id = cur.getLong(0)
                if (id <= 0) continue
                if (!seen.add(id)) continue
                if (list.length() >= 400) break
                list.put(
                    JSONObject()
                        .put("id", id)
                        .put("name", cur.getString(1) ?: "Unknown")
                )
            }
        }
        return JSONObject().put("buckets", list).put("kind", only)
    }

    fun fileJson(kind: String, id: Long, name: String, size: Long, mod: Long): JSONObject {
        val uri = mediaUri(kind, id)
        return JSONObject()
            .put("kind", kind)
            .put("id", id)
            .put("name", name)
            .put("size", size)
            .put("mod", mod * 1000L)
            .put("mime", MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                name.substringAfterLast('.', "").lowercase()
            ) ?: "")
            .put("uri", uri.toString())
    }

    @Suppress("unused")
    fun thumbJson(id: Long, name: String, size: Long, mod: Long, folder: String): JSONObject =
        JSONObject()
            .put("kind", if (isVideoName(name)) "video" else "image")
            .put("id", 0)
            .put("name", name)
            .put("size", size)
            .put("mod", mod)
            .put("mime", "")
            .put("path", folder)
            .put("uri", "file:$folder/$name")

    private fun isVideoName(n: String) = n.substringAfterLast('.', "").lowercase() in
            setOf("mp4", "mkv", "avi", "3gp", "mov", "webm", "flv", "m4v")

    // ---------- hidden / all files ----------

    private val HIDDEN_DIRS = listOf(
        ".thumbnails", ".nomedia", ".trashed", ".secure",
        "WhatsApp/Media/.Statuses", "WhatsApp/Media/WhatsApp Images/.Thumbs",
        "Telegram/Telegram Images", "Telegram/Telegram Video", "Android/data",
        "Android/media/com.whatsapp", "DCIM/.thumbnails", "Pictures/.pending",
        "Snapchat", "Instagram", "Movies/.pending"
    )

    fun roots(): List<File> {
        val out = ArrayList<File>()
        val sd = Environment.getExternalStorageDirectory()
        if (sd != null) {
            out.add(sd)
            out.add(File(sd, "DCIM"))
            out.add(File(sd, "Pictures"))
            out.add(File(sd, "Movies"))
            out.add(File(sd, "Download"))
            out.add(File(sd, "Documents"))
            out.add(File(sd, "WhatsApp"))
            out.add(File(sd, "Telegram"))
            out.add(File(sd, "Android/media"))
        }
        for (d in HIDDEN_DIRS) {
            val f = File(sd, d)
            if (f.exists()) out.add(f)
        }
        return out.filter { it.exists() && it.isDirectory }.distinct().take(40)
    }

    fun hidden(id: String, skip: Int, limit: Int): JSONObject {
        @Suppress("UNUSED_EXPRESSION") id
        val list = JSONArray()
        val roots = roots()
        if (skip == 0) {
            roots.forEach { r ->
                if (r.isDirectory) {
                    val files = r.listFiles() ?: return@forEach
                    files.take(120).forEach { f ->
                        if (list.length() < limit && isWanted(f)) list.put(hiddenJson(f))
                    }
                }
            }
        }
        val key = "hidden"
        if (skip == 0) {
            val queue = ArrayDeque<File>()
            roots.forEach { queue.addLast(it) }
            var guard = 0
            val found = ArrayList<String>()
            while (queue.isNotEmpty() && guard++ < 12000 && found.size < 4000) {
                val d = queue.removeFirst()
                val kids = d.listFiles() ?: continue
                for (f in kids) {
                    if (found.size >= 4000) break
                    if (f.isDirectory) {
                        val n = f.name
                        val interesting = n.startsWith(".") || n.lowercase() in
                                setOf("thumbnails", "cache", "sent", "private", "media", "statuses")
                        if (interesting || d.name.startsWith(".") || d.absolutePath.contains("WhatsApp"))
                            queue.addLast(f)
                    } else if (isWanted(f)) {
                        found.add(f.absolutePath + "|" + f.length() + "|" + f.lastModified())
                    }
                }
            }
            push(key, found)
        }
        var i = 0
        while (list.length() < limit) {
            val line = popFrom(key, skip, i) ?: break
            i++
            val parts = line.split("|")
            val f = File(parts[0])
            list.put(hiddenJson(f))
        }
        return JSONObject().put("items", list).put("total", stacks[key]?.size ?: 0)
    }

    private fun popFrom(key: String, skip: Int, i: Int): String? {
        if (skip == 0 && i == 0) return null
        return stacks[key]?.removeLastOrNull()
    }

    fun isWanted(f: File): Boolean {
        if (!f.isFile || f.length() < 1024) return false
        val n = f.name.lowercase()
        val dot = n.substringAfterLast('.', "")
        return dot in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "mp4", "mkv", "mov", "3gp", "webm", "avi")
    }

    fun hiddenJson(f: File): JSONObject = JSONObject()
        .put("kind", if (isVideoName(f.name)) "video" else "image")
        .put("id", 0)
        .put("name", f.name)
        .put("size", f.length())
        .put("mod", f.lastModified())
        .put("mime", "")
        .put("path", f.parent ?: "")
        .put("uri", "file:" + f.absolutePath)

    // ---------- download sources ----------

    fun open(uri: Uri) = App.ctx.contentResolver.openInputStream(uri) ?: File(uri.path!!).inputStream()

    /** Where one MediaStore uri lands on disk (for thumbnails). */
    fun localPath(uri: Uri): File? = null

    fun size(uri: Uri): Long = try {
        if (uri.scheme == "file") File(uri.path ?: "").length()
        else App.ctx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    } catch (e: Exception) { -1L }

    @Suppress("unused")
    val sdk = Build.VERSION.SDK_INT
}
