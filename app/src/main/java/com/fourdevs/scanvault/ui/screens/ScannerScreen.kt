package com.fourdevs.scanvault.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.ui.components.GlassCard
import com.fourdevs.scanvault.ui.theme.BrandBlue
import com.fourdevs.scanvault.viewmodel.CropRect
import com.fourdevs.scanvault.viewmodel.ScannerUiState
import com.fourdevs.scanvault.viewmodel.ScannerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.core.graphics.get

private enum class FilterType(val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String) {
    ORIGINAL(Icons.Default.Image, "Original"),
    MAGIC(Icons.Default.Palette, "Magic"),
    BW(Icons.Default.Contrast, "B&W"),
    SHARP(Icons.Default.AutoFixHigh, "Sharp")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    paddingValues: PaddingValues,
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var flashEnabled by remember { mutableStateOf(false) }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            hasPermission = it
        }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        AnimatedContent(targetState = state, label = "scanner_state") { uiState ->
            when (uiState) {
                ScannerUiState.LivePreview -> {
                    if (!hasPermission) {
                        PermissionDeniedView { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    } else {
                        Box(Modifier.fillMaxSize()) {
                            LiveScannerView(
                                lifecycleOwner = lifecycleOwner,
                                onCapture = {
                                    haptic.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                                    )
                                    viewModel.onCaptureStarted()
                                },
                                onImageCaptured = { bitmap, crop -> viewModel.onImageCaptured(bitmap, crop) }
                            )
                            // Top bar overlay
                            TopAppBar(
                                title = { Text("Scanner", color = Color.White) },
                                navigationIcon = {
                                    IconButton(onClick = { /* switch camera */ }) {
                                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                                    }
                                },
                                actions = {
                                    IconButton(onClick = { flashEnabled = !flashEnabled }) {
                                        Icon(
                                            if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                            contentDescription = "Flash",
                                            tint = Color.White
                                        )
                                    }
                                    IconButton(onClick = { /* open gallery */ }) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent,
                                    scrolledContainerColor = Color.Transparent,
                                    titleContentColor = Color.White,
                                    navigationIconContentColor = Color.White,
                                    actionIconContentColor = Color.White
                                ),
                                modifier = Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent)
                                    )
                                )
                            )
                        }
                    }
                }
                ScannerUiState.Capturing -> CapturingView()
                is ScannerUiState.PreviewCaptured -> {
                    CapturedPreviewEditor(
                        state = uiState,
                        onRetake = viewModel::retake,
                        onEditOcr = viewModel::editOcr,
                        onSave = {
                            scope.launch {
                                viewModel.saveDocument(
                                    title = "Scanned Document",
                                    category = "General",
                                    tags = emptyList()
                                )
                            }
                        }
                    )
                }
                is ScannerUiState.OcrEditing -> {
                    OcrEditorView(
                        state = uiState,
                        onTextChange = viewModel::updateOcrText,
                        onConfirm = viewModel::confirmOcrEdit
                    )
                }
                is ScannerUiState.Error -> ErrorView(uiState.message)
            }
        }
    }
}

@Composable
private fun LiveScannerView(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCapture: () -> Unit,
    onImageCaptured: (Bitmap, CropRect) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val mainExecutor = ContextCompat.getMainExecutor(context)
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var detectedRect by remember { mutableStateOf(RectF(0.15f, 0.2f, 0.85f, 0.8f)) }
    val isActive = remember { AtomicBoolean(true) }

    val cameraExecutor = remember {
        Executors.newSingleThreadExecutor()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) {
                if (!cameraExecutor.isShutdown) {
                    cameraExecutor.shutdown()
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER

                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        if (!isActive.get()) return@addListener

                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = surfaceProvider
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .build()
                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(1280, 720),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            ).build()

                        val analysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        var lastAnalyzed = 0L
                        analysis.setAnalyzer(analysisExecutor) { proxy ->
                            val now = System.currentTimeMillis()
                            if (now - lastAnalyzed > 300 && isActive.get()) {
                                detectDocumentRect(proxy)?.let { detectedRect = it }
                                lastAnalyzed = now
                            }
                            proxy.close()
                        }

                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            capture,
                            analysis
                        )
                        imageCapture = capture
                    }, mainExecutor)
                }
            }
        )

        DynamicEdgeOverlay(detectedRect)

        FloatingActionButton(
            onClick = {
                val capture = imageCapture
                if (capture == null || !isActive.get()) return@FloatingActionButton
                onCapture()

                val outputFile = File.createTempFile("scan_", ".jpg", context.cacheDir)
                val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

                try {
                    capture.takePicture(
                        outputOptions,
                        mainExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                if (!isActive.get()) return
                                coroutineScope.launch(Dispatchers.IO) {
                                    val bitmap = BitmapFactory.decodeFile(outputFile.absolutePath)
                                    if (bitmap != null) {
                                        val crop = detectedRect.toCropRect(bitmap.width, bitmap.height)
                                        withContext(Dispatchers.Main) {
                                            if (isActive.get()) {
                                                onImageCaptured(bitmap, crop)
                                            }
                                        }
                                    }
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Timber.tag("ScannerScreen").e(exception, "Capture failed")
                            }
                        }
                    )
                } catch (e: Exception) {
                    Timber.e(e, "Failed to start capture")
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .size(82.dp),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(Icons.Default.Camera, null, modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
private fun DynamicEdgeOverlay(rect: RectF) {
    val transition = rememberInfiniteTransition(label = "edge_animation")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearEasing)),
        label = "dash_phase"
    )

    Canvas(Modifier.fillMaxSize()) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.4f),
            topLeft = Offset(rect.left * size.width, rect.top * size.height),
            size = ComposeSize((rect.right - rect.left) * size.width, (rect.bottom - rect.top) * size.height),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 20f), phase))
        )
    }
}

@Composable
private fun CapturingView() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = BrandBlue)
    }
}

@Composable
private fun CapturedPreviewEditor(
    state: ScannerUiState.PreviewCaptured,
    onRetake: () -> Unit,
    onEditOcr: () -> Unit,
    onSave: () -> Unit
) {
    var filter by rememberSaveable { mutableStateOf(FilterType.ORIGINAL) }
    var rotation by rememberSaveable { mutableIntStateOf(0) }

    val processedBitmap by remember(state.bitmap, filter, rotation) {
        derivedStateOf { applyFilter(rotateBitmap(state.bitmap, rotation.toFloat()), filter) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp)) {
            Image(bitmap = processedBitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(FilterType.entries) { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item.label) },
                    leadingIcon = { Icon(item.icon, null) }
                )
            }
        }

        GlassCard(title = "OCR Result", subtitle = "Recognized text", icon = Icons.AutoMirrored.Filled.TextSnippet) {
            Text(text = state.ocrText.ifBlank { "No text detected" }, maxLines = 5)
            TextButton(onClick = onEditOcr) {
                Icon(Icons.Default.Edit, null)
                Spacer(Modifier.width(6.dp))
                Text("Edit OCR")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = { rotation = (rotation + 90) % 360 }, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, null)
                Spacer(Modifier.width(8.dp))
                Text("Rotate")
            }
            FilledTonalButton(onClick = onRetake, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text("Retake")
            }
        }

        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Save, null)
            Spacer(Modifier.width(8.dp))
            Text("Save Document")
        }
    }
}

@Composable
private fun OcrEditorView(
    state: ScannerUiState.OcrEditing,
    onTextChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = state.editedOcr,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text("Confirm OCR")
        }
    }
}

@Composable
private fun PermissionDeniedView(onRequest: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Button(onClick = onRequest) { Text("Grant Camera Permission") }
    }
}

@Composable
private fun ErrorView(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message)
    }
}

// --- Utility Functions (unchanged) ---

private fun detectDocumentRect(imageProxy: ImageProxy): RectF? {
    if (imageProxy.format != ImageFormat.YUV_420_888) return null
    val bitmap = imageProxy.toBitmap()
    val width = bitmap.width
    val height = bitmap.height
    var minX = width
    var minY = height
    var maxX = 0
    var maxY = 0
    val stepX = max(2, width / 180)
    val stepY = max(2, height / 180)
    val centerLuma = luma(bitmap[width / 2, height / 2])

    for (y in 0 until height step stepY) {
        for (x in 0 until width step stepX) {
            if (abs(luma(bitmap[x, y]) - centerLuma) > 24) {
                minX = minOf(minX, x)
                minY = minOf(minY, y)
                maxX = maxOf(maxX, x)
                maxY = maxOf(maxY, y)
            }
        }
    }
    if (maxX <= minX || maxY <= minY) return RectF(0.15f, 0.2f, 0.85f, 0.8f)

    val marginX = (maxX - minX) * 0.05f
    val marginY = (maxY - minY) * 0.05f
    val left = ((minX - marginX).coerceIn(0f, width.toFloat())) / width
    val top = ((minY - marginY).coerceIn(0f, height.toFloat())) / height
    val right = ((maxX + marginX).coerceIn(0f, width.toFloat())) / width
    val bottom = ((maxY + marginY).coerceIn(0f, height.toFloat())) / height
    return RectF(left, top, right, bottom)
}

private fun RectF.toCropRect(bitmapWidth: Int, bitmapHeight: Int) = CropRect(
    left = (left * bitmapWidth).toInt(),
    top = (top * bitmapHeight).toInt(),
    right = (right * bitmapWidth).toInt(),
    bottom = (bottom * bitmapHeight).toInt()
)

private fun luma(pixel: Int): Int {
    val r = (pixel shr 16) and 0xff
    val g = (pixel shr 8) and 0xff
    val b = pixel and 0xff
    return (0.299 * r + 0.587 * g + 0.114 * b).toInt()
}

private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
    if (degrees == 0f) return source
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun applyFilter(bitmap: Bitmap, filter: FilterType): Bitmap {
    if (filter == FilterType.ORIGINAL) return bitmap
    val result = createBitmap(bitmap.width, bitmap.height)
    val canvas = Canvas(result)
    val paint = Paint()
    when (filter) {
        FilterType.MAGIC -> paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.25f) })
        FilterType.BW -> paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        FilterType.SHARP -> paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setScale(1.2f, 1.2f, 1.2f, 1f) })
    }
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return result
}