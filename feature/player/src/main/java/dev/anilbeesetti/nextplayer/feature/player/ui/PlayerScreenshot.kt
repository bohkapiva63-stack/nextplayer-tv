package dev.anilbeesetti.nextplayer.feature.player.ui

import android.app.Activity
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captures the current video frame and stores it in the TV gallery. PixelCopy is the only
 * reliable way to grab a SurfaceView, so older devices fall back to a decor-view draw.
 */
fun Activity.capturePlayerScreenshot(onResult: (Boolean) -> Unit) {
    val decor = window.decorView
    if (decor.width <= 0 || decor.height <= 0) {
        onResult(false)
        return
    }
    val surfaceView = findSurfaceView(view = decor)
    val width = surfaceView?.width?.takeIf { it > 0 } ?: decor.width
    val height = surfaceView?.height?.takeIf { it > 0 } ?: decor.height
    val bitmap = Bitmap.createBitmap(
        width,
        height,
        Bitmap.Config.ARGB_8888,
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val listener = PixelCopy.OnPixelCopyFinishedListener { result ->
            if (result == PixelCopy.SUCCESS) {
                onResult(saveScreenshot(bitmap))
            } else {
                onResult(false)
            }
        }
        val handler = Handler(Looper.getMainLooper())
        if (surfaceView != null) {
            PixelCopy.request(
                surfaceView,
                bitmap,
                listener,
                handler,
            )
        } else {
            PixelCopy.request(
                window,
                bitmap,
                listener,
                handler,
            )
        }
    } else {
        decor.draw(Canvas(bitmap))
        onResult(saveScreenshot(bitmap))
    }
}

private fun findSurfaceView(view: View): SurfaceView? {
    if (view is SurfaceView && view.width > 0 && view.height > 0) return view
    if (view is ViewGroup) {
        for (index in 0 until view.childCount) {
            findSurfaceView(view = view.getChildAt(index))?.let { return it }
        }
    }
    return null
}

private fun Activity.saveScreenshot(bitmap: Bitmap): Boolean {
    val name = "NextPlayer_${
        SimpleDateFormat(
            "yyyyMMdd_HHmmss",
            Locale.US,
        ).format(Date())
    }.png"
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    name,
                )
                put(
                    MediaStore.Images.Media.MIME_TYPE,
                    "image/png",
                )
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/NextPlayer",
                )
                put(
                    MediaStore.Images.Media.IS_PENDING,
                    1,
                )
            }
            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values,
            ) ?: return false
            contentResolver.openOutputStream(uri)?.use {
                bitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    100,
                    it,
                )
            } ?: return false
            values.clear()
            values.put(
                MediaStore.Images.Media.IS_PENDING,
                0,
            )
            contentResolver.update(
                uri,
                values,
                null,
                null,
            )
            true
        } else {
            val directory = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: filesDir
            val file = File(
                directory,
                name,
            )
            file.outputStream().use { output ->
                bitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    100,
                    output,
                )
            }
        }
    }.getOrDefault(false)
}
