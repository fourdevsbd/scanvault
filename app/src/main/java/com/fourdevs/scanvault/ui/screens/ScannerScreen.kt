package com.fourdevs.scanvault.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.RectF
import android.graphics.YuvImage
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.viewmodel.CropRect
import com.fourdevs.scanvault.viewmodel.ScannerUiState
import com.fourdevs.scanvault.viewmodel.ScannerViewModel
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.max

@Composable
fun ScannerScreen(padding: PaddingValues, viewModel: ScannerViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scannerState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPermission = it
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var edgeRect by remember { mutableStateOf(RectF(0.15f, 0.2f, 0.85f, 0.8f)) }
    val cameraExecutor = rememberCameraExecutor()

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val state = scannerState) {
            is ScannerUiState.LivePreview,
            is ScannerUiState.Capturing,
            is ScannerUiState.Error,
            -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    if (hasCameraPermission) {
                        AndroidCameraPreview(
                            lifecycleOwner = lifecycleOwner,
                            onImageCaptureReady = { imageCapture = it },
                            onEdgeRectChanged = { edgeRect = it },
                            executorService = cameraExecutor,
                        )
                        EdgeDetectionOverlay(edgeRect)
                    } else {
                        Text(
                            text = "Camera permission required for scanning.",
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val capture = imageCapture ?: return@Button
                            viewModel.onCaptureStarted()
                            val outputFile = File.createTempFile("scan_", ".jpg", context.cacheDir)
                            val output = ImageCapture.OutputFileOptions.Builder(outputFile).build()
                            capture.takePicture(
                                output,
                                cameraExecutor,
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        val bitmap = BitmapFactory.decodeFile(outputFile.absolutePath)
                                        if (bitmap != null) {
                                            val crop = edgeRect.toCropRect(bitmap.width, bitmap.height)
                                            viewModel.onImageCaptured(bitmap, crop)
                                        } else {
                                            viewModel.retake()
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        viewModel.retake()
                                    }
                                },
                            )
                        },
                        modifier = Modifier.weight(1f),
                        enabled = hasCameraPermission,
                    ) {
                        Text(if (state is ScannerUiState.Capturing) "Capturing..." else "Capture")
                    }
                    Button(onClick = { viewModel.retake() }, modifier = Modifier.weight(1f)) {
                        Text("Reset")
                    }
                }

                if (state is ScannerUiState.Error) {
                    Text(text = state.message, color = MaterialTheme.colorScheme.error)
                }
            }

            is ScannerUiState.PreviewCaptured -> {
                CapturedEditor(
                    state = state,
                    onRotate = viewModel::rotateClockwise,
                    onRetake = viewModel::retake,
                    onCrop = { w, h ->
                        viewModel.applyCrop(
                            CropRect((w * 0.05f).toInt(), (h * 0.05f).toInt(), (w * 0.95f).toInt(), (h * 0.95f).toInt()),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun CapturedEditor(
    state: ScannerUiState.PreviewCaptured,
    onRotate: () -> Unit,
    onRetake: () -> Unit,
    onCrop: (Int, Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Image(
            bitmap = state.bitmap.asImageBitmap(),
            contentDescription = "Captured scan",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "OCR", style = MaterialTheme.typography.titleMedium)
                Text(text = state.ocrText.ifBlank { "No text detected." })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onRotate, modifier = Modifier.weight(1f)) { Text("Rotate") }
            Button(onClick = { onCrop(state.bitmap.width, state.bitmap.height) }, modifier = Modifier.weight(1f)) { Text("Auto Crop") }
            Button(onClick = onRetake, modifier = Modifier.weight(1f)) { Text("Retake") }
        }
    }
}

@Composable
private fun AndroidCameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onEdgeRectChanged: (RectF) -> Unit,
    executorService: ExecutorService,
) {
    val context = LocalContext.current

    androidx.compose.ui.viewinterop.AndroidView(factory = { ctx ->
        PreviewView(ctx).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER

            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = surfaceProvider }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()
                val analyzer = ImageAnalysis.Builder()
                    .setTargetResolution(Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analyzer.setAnalyzer(executorService) { imageProxy ->
                    detectDocumentRect(imageProxy)?.let(onEdgeRectChanged)
                    imageProxy.close()
                }

                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture, analyzer)
                onImageCaptureReady(capture)
            }, ContextCompat.getMainExecutor(ctx))
        }
    }, modifier = Modifier.fillMaxSize())
}

@Composable
private fun EdgeDetectionOverlay(edgeRect: RectF) {
    val density = LocalDensity.current
    Canvas(modifier = Modifier.fillMaxSize()) {
        val left = edgeRect.left * size.width
        val top = edgeRect.top * size.height
        val right = edgeRect.right * size.width
        val bottom = edgeRect.bottom * size.height

        val path = Path().apply {
            moveTo(left, top)
            lineTo(right, top)
            lineTo(right, bottom)
            lineTo(left, bottom)
            close()
        }
        drawPath(path = path, color = Color(0xFF00E5FF), style = Stroke(width = with(density) { 2.dp.toPx() }))

        val corner = with(density) { 22.dp.toPx() }
        val stroke = with(density) { 4.dp.toPx() }
        drawLine(Color.White, Offset(left, top), Offset(left + corner, top), stroke)
        drawLine(Color.White, Offset(left, top), Offset(left, top + corner), stroke)
        drawLine(Color.White, Offset(right, top), Offset(right - corner, top), stroke)
        drawLine(Color.White, Offset(right, top), Offset(right, top + corner), stroke)
        drawLine(Color.White, Offset(left, bottom), Offset(left + corner, bottom), stroke)
        drawLine(Color.White, Offset(left, bottom), Offset(left, bottom - corner), stroke)
        drawLine(Color.White, Offset(right, bottom), Offset(right - corner, bottom), stroke)
        drawLine(Color.White, Offset(right, bottom), Offset(right, bottom - corner), stroke)
    }
}

private fun rememberCameraExecutor(): ExecutorService = remember { Executors.newSingleThreadExecutor() }

private fun detectDocumentRect(imageProxy: ImageProxy): RectF? {
    if (imageProxy.format != ImageFormat.YUV_420_888) return null
    val bitmap = imageProxy.toBitmap() ?: return null
    val width = bitmap.width
    val height = bitmap.height

    var minX = width
    var minY = height
    var maxX = 0
    var maxY = 0

    val stepX = max(2, width / 180)
    val stepY = max(2, height / 180)
    val center = bitmap.getPixel(width / 2, height / 2)
    val centerLuma = luma(center)

    for (y in 0 until height step stepY) {
        for (x in 0 until width step stepX) {
            val pixel = bitmap.getPixel(x, y)
            val delta = kotlin.math.abs(luma(pixel) - centerLuma)
            if (delta > 24) {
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

private fun ImageProxy.toBitmap(): Bitmap? {
    val yBuffer = planes[0].buffer
    val uBuffer = planes[1].buffer
    val vBuffer = planes[2].buffer

    val ySize = yBuffer.remaining()
    val uSize = uBuffer.remaining()
    val vSize = vBuffer.remaining()

    val nv21 = ByteArray(ySize + uSize + vSize)
    yBuffer.get(nv21, 0, ySize)
    vBuffer.get(nv21, ySize, vSize)
    uBuffer.get(nv21, ySize + vSize, uSize)

    val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val outputStream = ByteArrayOutputStream()
    yuvImage.compressToJpeg(android.graphics.Rect(0, 0, width, height), 92, outputStream)
    val jpegBytes = outputStream.toByteArray()
    return BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
}

private fun RectF.toCropRect(bitmapWidth: Int, bitmapHeight: Int): CropRect =
    CropRect(
        left = (left * bitmapWidth).toInt(),
        top = (top * bitmapHeight).toInt(),
        right = (right * bitmapWidth).toInt(),
        bottom = (bottom * bitmapHeight).toInt(),
    )

private fun luma(pixel: Int): Int {
    val r = (pixel shr 16) and 0xff
    val g = (pixel shr 8) and 0xff
    val b = pixel and 0xff
    return (0.299 * r + 0.587 * g + 0.114 * b).toInt()
}
