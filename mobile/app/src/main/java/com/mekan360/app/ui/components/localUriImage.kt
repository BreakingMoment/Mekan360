package com.mekan360.app.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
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
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private val remoteBitmapCache = ConcurrentHashMap<String, ImageBitmap>()

@Composable
fun LocalUriImage(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholderColor: Color = Color(0xFFE6E2DA)
) {
    val context = LocalContext.current
    var imageBitmap by remember(uriString) {
        mutableStateOf(remoteBitmapCache[uriString])
    }

    LaunchedEffect(uriString) {
        if (imageBitmap != null) return@LaunchedEffect
        imageBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                    URL(uriString).openStream().use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } else {
                    val uri = Uri.parse(uriString)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val maxSide = maxOf(info.size.width, info.size.height)
                            if (maxSide > 1280) {
                                val scale = 1280f / maxSide
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1)
                                )
                            }
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }
                }
                bitmap?.asImageBitmap()?.also { loaded ->
                    if (uriString.startsWith("http")) {
                        remoteBitmapCache[uriString] = loaded
                    }
                }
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

