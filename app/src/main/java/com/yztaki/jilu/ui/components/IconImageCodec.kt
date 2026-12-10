package com.yztaki.jilu.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Crops any gallery image to a centered square, scales it to 160x160 px, and encodes it as Base64 PNG/WebP.
 * Small enough (~8–20 KB) to store seamlessly inside Subscription JSON & backups without external file leaks.
 */
object IconImageCodec {

    private const val TARGET_SIZE_PX = 160

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("无法读取所选图片")
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
                val srcW = boundsOpts.outWidth
                val srcH = boundsOpts.outHeight
                if (srcW <= 0 || srcH <= 0) error("不支持的图片格式")

                var sampleSize = 1
                val minSide = min(srcW, srcH)
                while (minSide / (sampleSize * 2) >= TARGET_SIZE_PX) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                    ?: error("图片解码失败")

                val cropSide = min(decoded.width, decoded.height)
                val cropX = (decoded.width - cropSide) / 2
                val cropY = (decoded.height - cropSide) / 2
                val square = Bitmap.createBitmap(decoded, cropX, cropY, cropSide, cropSide)
                val scaled = if (cropSide != TARGET_SIZE_PX) {
                    Bitmap.createScaledBitmap(square, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
                } else {
                    square
                }

                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.WEBP_LOSSY, 86, out)
                if (scaled !== square) scaled.recycle()
                if (square !== decoded) square.recycle()
                decoded.recycle()

                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
        }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
}
