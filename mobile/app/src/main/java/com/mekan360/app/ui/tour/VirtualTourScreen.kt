package com.mekan360.app.ui.tour

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mekan360.app.model.Listing
import com.mekan360.app.model.TourRoom
import com.mekan360.app.model.demoTourRooms
import com.mekan360.app.model.parseTourRooms
import com.mekan360.app.ui.components.LocalUriImage
import com.mekan360.app.ui.theme.BrandTerracotta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VirtualTourScreen(
    listing: Listing,
    rooms: List<TourRoom> = remember(listing.tour360Url) { parseTourRooms(listing.tour360Url) },
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val activeRooms = rooms.ifEmpty { demoTourRooms }
    var selectedRoom by remember(activeRooms) { mutableStateOf(activeRooms.first()) }
    var isAutoRotating by remember { mutableStateOf(true) }
    var isGyroEnabled by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val gyroSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    }
    val hasGyroscope = gyroSensor != null

    val renderer = remember { PanoramaSphereRenderer() }
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    var compassYaw by remember { mutableFloatStateOf(0f) }

    val transitionFadeAlpha by animateFloatAsState(
        targetValue = if (isLoading) 0.72f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "roomFade"
    )

    LaunchedEffect(isAutoRotating, isGyroEnabled) {
        renderer.setAutoRotate(isAutoRotating && !isGyroEnabled)
    }

    // Mini pusula açısını ekran yenileme hızıyla senkronize et
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                val yaw = renderer.getNormalizedYaw()
                if (abs(yaw - compassYaw) >= 0.4f) {
                    compassYaw = yaw
                }
            }
        }
    }

    // Jiroskop sensörü dinleyicisi
    DisposableEffect(isGyroEnabled, gyroSensor) {
        if (!isGyroEnabled || sensorManager == null || gyroSensor == null) {
            onDispose { }
        } else {
            var lastTimestamp = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (lastTimestamp != 0L) {
                        val dt = ((event.timestamp - lastTimestamp) / 1_000_000_000f)
                            .coerceIn(0f, 0.1f)
                        renderer.onGyroDelta(event.values[0], event.values[1], dt)
                    }
                    lastTimestamp = event.timestamp
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    // Seçili odanın 4K 360° görselini indir ve GPU'ya gönder
    LaunchedEffect(selectedRoom.imageUrl, reloadTrigger) {
        isLoading = true
        loadError = null
        val result = withContext(Dispatchers.IO) {
            loadPanoramaBitmap(context, selectedRoom.imageUrl)
        }
        result.onSuccess { loaded ->
            renderer.submitBitmap(loaded.bitmap, loaded.maxPitchDegrees)
            glViewRef?.requestRender()
            isLoading = false
        }.onFailure { err ->
            isLoading = false
            loadError = err.message ?: "360° görsel yüklenemedi."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Native OpenGL ES 2.0 4K 360° Küre Görüntüleyici
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                // Parmak temas durumunu tüketmeden takip et (atalet fiziği için)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            renderer.setTouching(event.changes.any { it.pressed })
                        }
                    }
                }
                // Tek tık: arayüzü gizle/göster · Çift tık: bakış açısını ve zoomu sıfırla
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = { renderer.resetView() }
                    )
                }
                // Sürükleme + iki parmakla yakınlaştırma
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (pan.x != 0f || pan.y != 0f) {
                            renderer.onDrag(pan.x, pan.y)
                        }
                        if (zoom != 1f) {
                            renderer.onZoom(zoom)
                        }
                    }
                },
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                }
            },
            onRelease = { view ->
                view.onPause()
                renderer.release()
                glViewRef = null
            }
        )

        // Oda değişiminde yumuşak geçiş karartması
        if (transitionFadeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = transitionFadeAlpha))
            )
        }

        // Yükleniyor katmanı
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                    Text(
                        text = "${selectedRoom.name} yükleniyor...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        // Hata katmanı
        if (loadError != null && !isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "360° görsel açılamadı",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = loadError.orEmpty(),
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { reloadTrigger++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandTerracotta,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tekrar Dene", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 2. Üst Arayüz (Gradient gölge + başlık + pusula + kontroller)
        AnimatedVisibility(
            visible = showControls || loadError != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.78f),
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable { onBackClick() }
                    ) {
                        Text(
                            text = "←",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listing.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "360° Sanal Tur · ${selectedRoom.name}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }

                    MiniCompassBadge(
                        yawProvider = { compassYaw },
                        onClick = { renderer.resetView() }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TourControlChip(
                        label = if (isAutoRotating && !isGyroEnabled) "Durdur" else "Otomatik Dön",
                        active = isAutoRotating && !isGyroEnabled,
                        onClick = {
                            if (isGyroEnabled) {
                                isGyroEnabled = false
                                isAutoRotating = true
                            } else {
                                isAutoRotating = !isAutoRotating
                            }
                        }
                    )

                    if (hasGyroscope) {
                        TourControlChip(
                            label = if (isGyroEnabled) "Jiroskop: Açık" else "Jiroskop",
                            active = isGyroEnabled,
                            onClick = {
                                val next = !isGyroEnabled
                                isGyroEnabled = next
                                if (next) isAutoRotating = false
                            }
                        )
                    }

                    TourControlChip(
                        label = "Sıfırla",
                        active = false,
                        onClick = { renderer.resetView() }
                    )
                }
            }
        }

        // 3. Alt Arayüz (Gradient gölge + ipucu + önizlemeli oda seçici)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(top = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sürükle · İki parmakla yakınlaştır · Tek tık: tam ekran · Çift tık: sıfırla",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activeRooms.forEach { room ->
                        val isSelected = room.name == selectedRoom.name && room.imageUrl == selectedRoom.imageUrl
                        Surface(
                            onClick = {
                                if (!isSelected) {
                                    selectedRoom = room
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) BrandTerracotta else Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.28f)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                LocalUriImage(
                                    uriString = room.imageUrl,
                                    contentDescription = room.name,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    placeholderColor = Color.DarkGray
                                )
                                Text(
                                    text = room.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TourControlChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) BrandTerracotta else Color.Black.copy(alpha = 0.5f),
        border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MiniCompassBadge(
    yawProvider: () -> Float,
    onClick: () -> Unit
) {
    val yaw = yawProvider()
    val degInt = yaw.roundToInt() % 360
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val needleColor = BrandTerracotta
            Canvas(modifier = Modifier.size(18.dp)) {
                val r = size.minDimension / 2f
                val center = Offset(r, r)
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = r - 1f
                )
                val rad = Math.toRadians((yaw - 90.0))
                val tip = Offset(
                    x = center.x + (r - 2.5f) * cos(rad).toFloat(),
                    y = center.y + (r - 2.5f) * sin(rad).toFloat()
                )
                drawLine(
                    color = needleColor,
                    start = center,
                    end = tip,
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color.White, radius = 2f, center = center)
            }
            Text(
                text = "${degInt}°",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

private data class LoadedPanorama(
    val bitmap: Bitmap,
    val maxPitchDegrees: Float
)

private fun loadPanoramaBitmap(context: Context, imageUrl: String): Result<LoadedPanorama> = runCatching {
    val rawBytes = if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
        val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 25_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android Mekan360)")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Sunucu hatası (HTTP $code)")
            }
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    } else {
        context.contentResolver.openInputStream(Uri.parse(imageUrl))?.use { it.readBytes() }
            ?: error("Fotoğraf okunamadı.")
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
    val srcMax = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)

    var sampleSize = 1
    while (srcMax / (sampleSize * 2) >= 4096) {
        sampleSize *= 2
    }

    val rawBitmap = try {
        BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )
    } catch (_: OutOfMemoryError) {
        BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize * 2
                inPreferredConfig = Bitmap.Config.RGB_565
            }
        )
    } ?: error("Fotoğraf verisi çözümlenemedi.")

    val maxTextureSide = 4096
    val scaled = if (rawBitmap.width > maxTextureSide || rawBitmap.height > maxTextureSide) {
        val scale = maxTextureSide.toFloat() / maxOf(rawBitmap.width, rawBitmap.height)
        val w = (rawBitmap.width * scale).toInt().coerceAtLeast(2)
        val h = (rawBitmap.height * scale).toInt().coerceAtLeast(2)
        val resized = Bitmap.createScaledBitmap(rawBitmap, w, h, true)
        if (resized !== rawBitmap) rawBitmap.recycle()
        resized
    } else {
        rawBitmap
    }

    val ratio = scaled.width.toFloat() / scaled.height.toFloat().coerceAtLeast(1f)

    // Ultra geniş telefon panoraması ise dikeyde sünmemesi için 2:1 tuvale ortala
    val (preparedBitmap, maxPitch) = if (ratio > 2.4f) {
        val targetWidth = scaled.width
        val targetHeight = (targetWidth / 2).coerceAtLeast(scaled.height)
        val canvasBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(canvasBitmap)
        canvas.drawColor(android.graphics.Color.rgb(18, 18, 18))
        val topOffset = (targetHeight - scaled.height) / 2f
        canvas.drawBitmap(scaled, 0f, topOffset, Paint(Paint.FILTER_BITMAP_FLAG))
        scaled.recycle()
        canvasBitmap to 32f
    } else {
        val argb = if (scaled.config == Bitmap.Config.ARGB_8888) {
            scaled
        } else {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, false)
            scaled.recycle()
            copy
        }
        argb to 85f
    }

    LoadedPanorama(preparedBitmap, maxPitch)
}

private class PanoramaSphereRenderer : GLSurfaceView.Renderer {

    @Volatile private var yawDeg = 0f
    @Volatile private var pitchDeg = 0f
    @Volatile private var fovDeg = 82f
    @Volatile private var maxPitchDeg = 85f
    @Volatile private var autoRotate = true
    @Volatile private var isTouching = false
    @Volatile private var isResetting = false
    @Volatile private var pendingBitmap: Bitmap? = null

    @Volatile private var velYaw = 0f
    @Volatile private var velPitch = 0f
    @Volatile private var lastDragNs = 0L
    @Volatile private var lastDragTimeMs = 0L

    private var maxGpuTextureSize = 4096
    private var programId = 0
    private var textureId = 0
    private var hasTexture = false
    private var viewportAspect = 1f
    private var lastFrameNs = 0L

    private var aPositionLoc = 0
    private var aTexCoordLoc = 0
    private var uMvpMatrixLoc = 0
    private var uTextureLoc = 0

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private lateinit var vertexBuffer: FloatBuffer
    private lateinit var texCoordBuffer: FloatBuffer
    private lateinit var indexBuffer: ShortBuffer
    private var indexCount = 0

    fun getNormalizedYaw(): Float = ((yawDeg % 360f) + 360f) % 360f

    fun setAutoRotate(enabled: Boolean) {
        autoRotate = enabled
    }

    fun setTouching(touching: Boolean) {
        isTouching = touching
        if (touching) {
            isResetting = false
        }
    }

    fun resetView() {
        velYaw = 0f
        velPitch = 0f
        isResetting = true
    }

    fun submitBitmap(bitmap: Bitmap, maxPitch: Float) {
        synchronized(this) {
            pendingBitmap?.let { if (!it.isRecycled) it.recycle() }
            pendingBitmap = bitmap
            maxPitchDeg = maxPitch
            yawDeg = 0f
            pitchDeg = 0f
            fovDeg = 82f
            velYaw = 0f
            velPitch = 0f
            isResetting = false
        }
    }

    fun onDrag(dx: Float, dy: Float) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastDragNs) / 1_000_000_000f).coerceIn(0.008f, 0.06f)
        lastDragNs = nowNs
        lastDragTimeMs = System.currentTimeMillis()
        isResetting = false

        val sensitivity = 0.14f * (fovDeg / 82f)
        val deltaYaw = -dx * sensitivity
        val deltaPitch = -dy * sensitivity

        yawDeg = (yawDeg + deltaYaw) % 360f
        pitchDeg = (pitchDeg + deltaPitch).coerceIn(-maxPitchDeg, maxPitchDeg)

        val instYawVel = (deltaYaw / dt).coerceIn(-260f, 260f)
        val instPitchVel = (deltaPitch / dt).coerceIn(-180f, 180f)
        velYaw = velYaw * 0.35f + instYawVel * 0.65f
        velPitch = velPitch * 0.35f + instPitchVel * 0.65f
    }

    fun onZoom(zoomFactor: Float) {
        if (zoomFactor > 0f) {
            isResetting = false
            fovDeg = (fovDeg / zoomFactor).coerceIn(40f, 110f)
        }
    }

    fun onGyroDelta(wxRadSec: Float, wyRadSec: Float, dtSec: Float) {
        if (isTouching) return
        isResetting = false
        val radToDeg = (180.0 / PI).toFloat()
        yawDeg = (yawDeg - wyRadSec * radToDeg * dtSec) % 360f
        pitchDeg = (pitchDeg - wxRadSec * radToDeg * dtSec).coerceIn(-maxPitchDeg, maxPitchDeg)
    }

    fun release() {
        synchronized(this) {
            pendingBitmap?.let { if (!it.isRecycled) it.recycle() }
            pendingBitmap = null
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)

        val maxTex = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxTex, 0)
        if (maxTex[0] >= 2048) {
            maxGpuTextureSize = minOf(maxTex[0], 4096)
        }

        buildSphereGeometry(rows = 56, cols = 112)

        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vertexShader)
            GLES20.glAttachShader(prog, fragmentShader)
            GLES20.glLinkProgram(prog)
        }

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uTextureLoc = GLES20.glGetUniformLocation(programId, "uTexture")

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        textureId = textures[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        hasTexture = false
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportAspect = if (height > 0) width.toFloat() / height.toFloat() else 1f
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        val nextBitmap = synchronized(this) {
            val bmp = pendingBitmap
            pendingBitmap = null
            bmp
        }
        if (nextBitmap != null && !nextBitmap.isRecycled) {
            uploadTexture(nextBitmap)
            hasTexture = true
        }

        if (!hasTexture) return

        val nowNs = System.nanoTime()
        val dtSec = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
        lastFrameNs = nowNs

        if (isResetting) {
            val blend = 1f - exp(-9f * dtSec)
            pitchDeg += (0f - pitchDeg) * blend
            fovDeg += (82f - fovDeg) * blend
            if (abs(pitchDeg) < 0.15f && abs(fovDeg - 82f) < 0.15f) {
                pitchDeg = 0f
                fovDeg = 82f
                isResetting = false
            }
        } else if (isTouching) {
            // Parmak ekranda sabit tutuluyorsa bırakınca savrulmasın
            if (nowNs - lastDragNs > 80_000_000L) {
                velYaw = 0f
                velPitch = 0f
            }
        } else {
            // Yumuşak atalet (momentum) fiziği
            if (abs(velYaw) > 0.3f || abs(velPitch) > 0.3f) {
                yawDeg = (yawDeg + velYaw * dtSec) % 360f
                pitchDeg = (pitchDeg + velPitch * dtSec).coerceIn(-maxPitchDeg, maxPitchDeg)
                val decay = exp(-5.2f * dtSec)
                velYaw *= decay
                velPitch *= decay
            } else {
                velYaw = 0f
                velPitch = 0f
                if (autoRotate && (System.currentTimeMillis() - lastDragTimeMs > 1200L)) {
                    yawDeg = (yawDeg + 7f * dtSec) % 360f
                }
            }
        }

        Matrix.perspectiveM(projectionMatrix, 0, fovDeg, viewportAspect, 0.1f, 100f)
        Matrix.setIdentityM(viewMatrix, 0)
        Matrix.rotateM(viewMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(viewMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(programId)
        GLES20.glUniformMatrix4fv(uMvpMatrixLoc, 1, false, mvpMatrix, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniform1i(uTextureLoc, 0)

        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)

        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordBuffer)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)

        GLES20.glDisableVertexAttribArray(aPositionLoc)
        GLES20.glDisableVertexAttribArray(aTexCoordLoc)
    }

    private fun uploadTexture(source: Bitmap) {
        val uploadBitmap = if (source.width > maxGpuTextureSize || source.height > maxGpuTextureSize) {
            val scale = maxGpuTextureSize.toFloat() / maxOf(source.width, source.height)
            val w = (source.width * scale).toInt().coerceAtLeast(2)
            val h = (source.height * scale).toInt().coerceAtLeast(2)
            val resized = Bitmap.createScaledBitmap(source, w, h, true)
            if (resized !== source) source.recycle()
            resized
        } else {
            source
        }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, uploadBitmap, 0)

        val pot = isPowerOfTwo(uploadBitmap.width) && isPowerOfTwo(uploadBitmap.height)
        if (pot) {
            GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_MIN_FILTER,
                GLES20.GL_LINEAR_MIPMAP_LINEAR
            )
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        } else {
            GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_MIN_FILTER,
                GLES20.GL_LINEAR
            )
        }
        uploadBitmap.recycle()
    }

    private fun isPowerOfTwo(n: Int): Boolean = n > 0 && (n and (n - 1)) == 0

    private fun buildSphereGeometry(rows: Int, cols: Int) {
        val vertexCount = (rows + 1) * (cols + 1)
        val vertices = FloatArray(vertexCount * 3)
        val texCoords = FloatArray(vertexCount * 2)

        var vIdx = 0
        var tIdx = 0
        for (r in 0..rows) {
            val v = r.toFloat() / rows
            val phi = v * Math.PI
            val sinPhi = sin(phi)
            val cosPhi = cos(phi)
            for (c in 0..cols) {
                val u = c.toFloat() / cols
                val theta = u * 2.0 * Math.PI
                vertices[vIdx++] = (-sin(theta) * sinPhi).toFloat()
                vertices[vIdx++] = cosPhi.toFloat()
                vertices[vIdx++] = (cos(theta) * sinPhi).toFloat()
                texCoords[tIdx++] = u
                texCoords[tIdx++] = v
            }
        }

        val indices = ShortArray(rows * cols * 6)
        var iIdx = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val first = r * (cols + 1) + c
                val second = first + cols + 1
                indices[iIdx++] = first.toShort()
                indices[iIdx++] = second.toShort()
                indices[iIdx++] = (first + 1).toShort()
                indices[iIdx++] = second.toShort()
                indices[iIdx++] = (second + 1).toShort()
                indices[iIdx++] = (first + 1).toShort()
            }
        }

        indexCount = indices.size
        vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(vertices); position(0) }

        texCoordBuffer = ByteBuffer.allocateDirect(texCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(texCoords); position(0) }

        indexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply { put(indices); position(0) }
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = uMVPMatrix * aPosition;
                vTexCoord = aTexCoord;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            varying vec2 vTexCoord;
            void main() {
                gl_FragColor = texture2D(uTexture, vTexCoord);
            }
        """
    }
}