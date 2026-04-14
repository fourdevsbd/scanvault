package com.fourdevs.scanvault.viewmodel

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.core.graphics.scale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class CropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

sealed interface ScannerUiState {
    data object LivePreview : ScannerUiState
    data object Capturing : ScannerUiState
    data class PreviewCaptured(
        val bitmap: Bitmap,
        val ocrText: String,
        val cropRect: CropRect,
        val rotationDegrees: Int,
    ) : ScannerUiState

    data class Error(val message: String) : ScannerUiState
}

@HiltViewModel
class ScannerViewModel @Inject constructor() : ViewModel() {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.LivePreview)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun onCaptureStarted() {
        _uiState.value = ScannerUiState.Capturing
    }

    fun onImageCaptured(bitmap: Bitmap, cropRect: CropRect) {
        viewModelScope.launch {
            val safeRect = cropRect.coerce(bitmap.width, bitmap.height)
            val cropped = bitmap.crop(safeRect)
            val textResult = runCatching { runOcr(cropped) }
                .getOrElse { error ->
                    _uiState.value = ScannerUiState.Error(error.message ?: "OCR failed")
                    return@launch
                }
            _uiState.value = ScannerUiState.PreviewCaptured(
                bitmap = cropped,
                ocrText = textResult,
                cropRect = CropRect(0, 0, cropped.width, cropped.height),
                rotationDegrees = 0,
            )
        }
    }

    fun rotateClockwise() {
        val current = _uiState.value as? ScannerUiState.PreviewCaptured ?: return
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(current.bitmap, 0, 0, current.bitmap.width, current.bitmap.height, matrix, true)
        onImageCaptured(rotated, CropRect(0, 0, rotated.width, rotated.height))
    }

    fun applyCrop(rect: CropRect) {
        val current = _uiState.value as? ScannerUiState.PreviewCaptured ?: return
        val coerce = rect.coerce(current.bitmap.width, current.bitmap.height)
        val cropped = current.bitmap.crop(coerce)
        onImageCaptured(cropped, CropRect(0, 0, cropped.width, cropped.height))
    }

    fun retake() {
        _uiState.value = ScannerUiState.LivePreview
    }

    private suspend fun runOcr(bitmap: Bitmap): String {
        val scaled = bitmap.scale((bitmap.width * 0.8f).toInt().coerceAtLeast(1), (bitmap.height * 0.8f).toInt().coerceAtLeast(1))
        val image = InputImage.fromBitmap(scaled, 0)
        return recognizer.process(image).await().text
    }

    private fun CropRect.coerce(width: Int, height: Int): CropRect {
        val leftValue = left.coerceIn(0, width - 1)
        val topValue = top.coerceIn(0, height - 1)
        val rightValue = right.coerceIn(leftValue + 1, width)
        val bottomValue = bottom.coerceIn(topValue + 1, height)
        return CropRect(leftValue, topValue, rightValue, bottomValue)
    }

    private fun Bitmap.crop(rect: CropRect): Bitmap = Bitmap.createBitmap(
        this,
        rect.left,
        rect.top,
        (rect.right - rect.left).coerceAtLeast(1),
        (rect.bottom - rect.top).coerceAtLeast(1),
    )
}
