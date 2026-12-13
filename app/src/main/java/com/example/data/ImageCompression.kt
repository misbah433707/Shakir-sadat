package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageCompression {
  private const val MAX_DIMENSION_PX = 840
  private const val MAX_BASE64_LENGTH = 600_000

  suspend fun uriToCompressedBase64(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val resolver = context.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return@withContext Result.failure(IllegalStateException("عکس ونه موندل شو"))

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) {
          return@withContext Result.failure(IllegalStateException("ناسم عکس دی"))
        }

        var sampleSize = 1
        while (srcWidth / sampleSize > MAX_DIMENSION_PX * 2 ||
          srcHeight / sampleSize > MAX_DIMENSION_PX * 2
        ) {
          sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext Result.failure(IllegalStateException("د عکس لوستل ناکام شول"))

        val maxSide = max(decoded.width, decoded.height)
        val scaled = if (maxSide > MAX_DIMENSION_PX) {
          val scale = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
          val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
          val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
          Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it != decoded) decoded.recycle()
          }
        } else {
          decoded
        }

        var quality = 72
        var encoded: String
        do {
          val baos = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
          val bytes = baos.toByteArray()
          encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
          quality -= 12
        } while (encoded.length > MAX_BASE64_LENGTH && quality >= 24)

        scaled.recycle()

        if (encoded.length > MAX_BASE64_LENGTH) {
          Result.failure(IllegalStateException("د عکس حجم ډېر لوی دی، مهرباني وکړئ بل عکس وټاکئ"))
        } else {
          Result.success(encoded)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  fun decodeBase64ToBitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return try {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
      null
    }
  }
}
