package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max

fun formatRupees(amount: Long): String {
  if (amount <= 0L) return "Free"
  val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  return "₹${formatter.format(amount)}"
}

fun compressUriToDataUri(context: Context, uri: Uri): String? {
  return try {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, options)
    }
    if (options.outWidth <= 0 || options.outHeight <= 0) return null

    val maxDim = 640
    var sampleSize = 1
    while (options.outWidth / sampleSize > maxDim * 2 || options.outHeight / sampleSize > maxDim * 2) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null

    val largest = max(decoded.width, decoded.height)
    val scaled = if (largest > maxDim) {
      val ratio = maxDim.toFloat() / largest.toFloat()
      Bitmap.createScaledBitmap(
        decoded,
        (decoded.width * ratio).toInt().coerceAtLeast(1),
        (decoded.height * ratio).toInt().coerceAtLeast(1),
        true,
      )
    } else {
      decoded
    }

    var quality = 70
    var bytes: ByteArray
    do {
      val out = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
      bytes = out.toByteArray()
      quality -= 12
    } while (bytes.size > 165_000 && quality >= 30)

    if (scaled !== decoded) decoded.recycle()
    scaled.recycle()

    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    val dataUri = "data:image/jpeg;base64,$encoded"
    if (dataUri.length <= 245_000) dataUri else null
  } catch (_: Exception) {
    null
  }
}

fun decodeDataUriToBitmap(dataUri: String?): ImageBitmap? {
  if (dataUri.isNullOrBlank()) return null
  return try {
    val base64Part = dataUri.substringAfter("base64,", missingDelimiterValue = dataUri)
    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
  } catch (_: Exception) {
    null
  }
}
