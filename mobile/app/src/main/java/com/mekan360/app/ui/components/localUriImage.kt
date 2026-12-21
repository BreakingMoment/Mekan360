package com.mekan360.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private const val MAX_DECODE_SIDE = 1080

private val remoteBitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
    ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(8 * 1024, 32 * 1024)
) {
    override fun sizeOf(key: String, value: Bitmap): Int {
        return (value.byteCount / 1024).coerceAtLeast(1)
    }
}

private fun decodeSampledBytes(bytes: ByteArray, maxSide: Int = MAX_DECODE_SIDE): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val srcMax = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
    var sampleSize = 1
    while (srcMax / (sampleSize * 2) >= maxSide) {
        sampleSize *= 2
    }
    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    )
}

private fun downloadRemoteBitmap(urlString: String): Bitmap? {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 15_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android Mekan360)")
    }
    return try {
        if (conn.responseCode !in 200..299) return null
        val bytes = conn.inputStream.use { it.readBytes() }
        decodeSampledBytes(bytes)
    } finally {
        conn.disconnect()
    }
}

@Composable
fun LocalUriImage(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholderColor: Color = Color(0xFFE6E2DA)
) {
    val context = LocalContext.current
    var imageBitmap by remember(uriString) {
        mutableStateOf<ImageBitmap?>(remoteBitmapCache.get(uriString)?.asImageBitmap())
    }

    LaunchedEffect(uriString) {
        if (imageBitmap != null) return@LaunchedEffect
        imageBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                    downloadRemoteBitmap(uriString)
                } else {
                    val uri = Uri.parse(uriString)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val maxSide = maxOf(info.size.width, info.size.height)
                            if (maxSide > MAX_DECODE_SIDE) {
                                val scale = MAX_DECODE_SIDE.toFloat() / maxSide
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1)
                                )
                            }
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            decodeSampledBytes(stream.readBytes())
                        }
                    }
                }
                bitmap?.also { decoded ->
                    if (uriString.startsWith("http")) {
                        remoteBitmapCache.put(uriString, decoded)
                    }
                }?.asImageBitmap()
            }.getOrNull()
        }
    }

    val loaded = imageBitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(placeholderColor))
    }
}

