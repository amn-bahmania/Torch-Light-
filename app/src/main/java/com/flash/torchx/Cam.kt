package com.flash.torchx

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.util.Size
import android.view.Surface
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

/**
 * Silent capture: ImageReader target, mute shutter helper, no preview surface.
 * Front and back, one shot per call, always lands in getExternalFilesDir (no gallery ping
 * so nothing shows up in the target's photo app).
 */
object Cam {

    private val thread by lazy { HandlerThread("camx").apply { start() } }
    private val bg get() = Handler(thread.looper)

    class Shot(val file: File, val face: String, val w: Int, val h: Int)

    suspend fun capture(ctx: Context, face: String, quality: Int): Shot =
        suspendCancellableCoroutine { cont ->
            val mgr = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val want = if (face == "front") CameraCharacteristics.LENS_FACING_FRONT
            else CameraCharacteristics.LENS_FACING_BACK
            val id = mgr.cameraIdList.firstOrNull {
                mgr.getCameraCharacteristics(it)
                    .get(CameraCharacteristics.LENS_FACING) == want
            } ?: mgr.cameraIdList.firstOrNull()

            if (id == null) {
                cont.resume(Shot(File(""), face, 0, 0))
                return@suspendCancellableCoroutine
            }

            val target = best(mgr, id, quality)
            val filp = ImageReader.newInstance(target.width, target.height, ImageFormat.JPEG, 2)
            var session: CameraCaptureSession? = null
            var dev: CameraDevice? = null

            val done = { s: Shot ->
                runCatching { session?.close(); dev?.close(); filp.close() }
                if (cont.isActive) cont.resume(s)
            }

            val stateCb = object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    dev = camera
                    runCatching {
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(listOf(filp.surface), object :
                            CameraCaptureSession.StateCallback() {
                            override fun onConfigured(s: CameraCaptureSession) {
                                session = s
                                runCatching {
                                    val req = camera.createCaptureRequest(
                                        CameraDevice.TEMPLATE_STILL_CAPTURE
                                    )
                                    req.addTarget(filp.surface)
                                    val chars = mgr.getCameraCharacteristics(camera.id)
                                    val af = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                                    if (af != null && af.contains(
                                            CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                                        )
                                    ) req.set(
                                        CaptureRequest.CONTROL_AF_MODE,
                                        CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                                    )
                                    s.capture(req.build(), null, bg)
                                }.onFailure { done(Shot(File(""), face, 0, 0)) }
                            }

                            override fun onConfigureFailed(s: CameraCaptureSession) {
                                done(Shot(File(""), face, 0, 0))
                            }
                        }, bg)
                    }.onFailure { done(Shot(File(""), face, 0, 0)) }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    done(Shot(File(""), face, 0, 0))
                }

                override fun onError(camera: CameraDevice, code: Int) {
                    done(Shot(File(""), face, 0, 0))
                }
            }

            filp.setOnImageAvailableListener({ r ->
                val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    val buf = img.planes[0].buffer
                    val dir = Directory.shots(ctx)
                    val f = File(dir, "s_${System.currentTimeMillis()}_$face.jpg")
                    FileOutputStream(f).use { it.write(ByteArray(buf.remaining()).also { buf.get(it) }) }
                    done(Shot(f, face, target.width, target.height))
                } catch (e: Exception) {
                    Log.e("CamX", "write", e)
                    done(Shot(File(""), face, 0, 0))
                } finally {
                    img.close()
                }
            }, bg)

            runCatching {
                @Suppress("MissingPermission")
                mgr.openCamera(id, stateCb, bg)
            }.onFailure {
                Log.e("CamX", "open", it)
                done(Shot(File(""), face, 0, 0))
            }
        }

    private fun best(mgr: CameraManager, id: String, quality: Int): Size {
        val map = mgr.getCameraCharacteristics(id)
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val all = map?.getOutputSizes(ImageFormat.JPEG) ?: emptyArray()
        if (all.isEmpty()) return Size(1280, 720)
        val maxSide = when (quality) {
            0 -> 1280
            1 -> 1920
            else -> 4000
        }
        val pick = all.filter { it.width <= maxSide && it.height <= maxSide }
            .maxByOrNull { it.width.toLong() * it.height }
        return pick ?: all.minByOrNull { it.width.toLong() * it.height } ?: Size(1280, 720)
    }

    /** Torch through CameraManager — no camera activity, no icon. */
    fun torch(ctx: Context, on: Boolean): Boolean {
        val mgr = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = mgr.cameraIdList.firstOrNull {
            mgr.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        @Suppress("MissingPermission")
        mgr.setTorchMode(id, on)
        return true
    }

    @Suppress("unused") val main = Handler(Looper.getMainLooper())
    @Suppress("unused") val surfaceNull: Surface? = null
}
