package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Renders an admin-configurable image source supporting:
 * 1) Base64 data URIs (`data:image/jpeg;base64,...`) saved from the Android Photo Picker
 * 2) Remote HTTPS image URLs loaded via Coil
 * 3) Bundled drawable fallback resource when blank or unreachable
 */
@Composable
fun BrandingImage(
    source: String,
    @DrawableRes fallbackRes: Int?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
) {
    val trimmed = source.trim()
    val dataBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = trimmed) {
        value = if (trimmed.startsWith("data:image/")) {
            withContext(Dispatchers.Default) {
                decodeDataUriBitmap(trimmed)
            }
        } else {
            null
        }
    }

    val bmp = dataBitmap
    when {
        bmp != null -> {
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                modifier = modifier
            )
        }
        trimmed.startsWith("https://") || trimmed.startsWith("http://") -> {
            val fallbackPainter = fallbackRes?.let { painterResource(id = it) }
            AsyncImage(
                model = trimmed,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                modifier = modifier
            )
        }
        fallbackRes != null -> {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                modifier = modifier
            )
        }
    }
}

private fun decodeDataUriBitmap(dataUri: String): androidx.compose.ui.graphics.ImageBitmap? {
    val commaIndex = dataUri.indexOf(',')
    if (commaIndex == -1 || commaIndex >= dataUri.lastIndex) return null
    return try {
        val base64 = dataUri.substring(commaIndex + 1)
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

/**
 * Compresses a zero-permission Photo Picker URI into a compact JPEG data URI
 * safe for storing in Firestore's `/publicBranding/default` document (well under 240 KB per field).
 */
suspend fun encodeUriToDataUrl(
    context: Context,
    uri: Uri,
    maxDimension: Int = 640,
    initialQuality: Int = 78,
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

        val srcMax = max(bounds.outWidth, bounds.outHeight)
        if (srcMax <= 0) {
            return@withContext Result.failure(IllegalArgumentException("Invalid image dimensions."))
        }

        var sampleSize = 1
        while (srcMax / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode image."))

        val scaled = scaleDownBitmap(decoded, maxDimension)
        if (scaled !== decoded) decoded.recycle()

        var quality = initialQuality
        var currentBitmap = scaled
        var bestEncoded = ""
        try {
            repeat(4) {
                val out = ByteArrayOutputStream()
                currentBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                bestEncoded = "data:image/jpeg;base64,$b64"
                if (bestEncoded.length <= 210_000) {
                    return@withContext Result.success(bestEncoded)
                }
                quality = (quality - 16).coerceAtLeast(36)
                val nextSize = (max(currentBitmap.width, currentBitmap.height) * 0.78f).toInt().coerceAtLeast(180)
                val smaller = scaleDownBitmap(currentBitmap, nextSize)
                if (smaller !== currentBitmap) {
                    currentBitmap.recycle()
                    currentBitmap = smaller
                }
            }
        } finally {
            if (!currentBitmap.isRecycled) currentBitmap.recycle()
        }

        if (bestEncoded.length <= 235_000) {
            Result.success(bestEncoded)
        } else {
            Result.failure(IllegalStateException("Image is too large even after compression. Please choose a simpler photo or paste an HTTPS URL."))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    val longest = max(w, h)
    if (longest <= maxDim) return src
    val ratio = maxDim.toFloat() / longest.toFloat()
    val newW = (w * ratio).toInt().coerceAtLeast(1)
    val newH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, newW, newH, true)
}

fun isValidBrandingUrlOrData(src: String): Boolean {
    val t = src.trim()
    return t.isEmpty() ||
        t.startsWith("https://") ||
        t.startsWith("http://") ||
        t.startsWith("data:image/")
}
