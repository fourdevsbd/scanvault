package com.fourdevs.scanvault.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.core.graphics.scale
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.data.preferences.PreferencesManager
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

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

    data class OcrEditing(
        val bitmap: Bitmap,
        val originalOcr: String,
        val editedOcr: String,
    ) : ScannerUiState

    data class Error(val message: String) : ScannerUiState
}

@HiltViewModel
class ScannerViewModel @Inject constructor(
    application: Application,
    private val documentRepository: DocumentRepository,
    private val preferencesManager: PreferencesManager
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.LivePreview)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun onCaptureStarted() {
        _uiState.value = ScannerUiState.Capturing
    }

    fun onImageCaptured(bitmap: Bitmap, cropRect: CropRect) {
        viewModelScope.launch {
            val safeRect = cropRect.coerce(bitmap.width, bitmap.height)
            val cropped = bitmap.crop(safeRect)

            val textResult = withContext(Dispatchers.Default) {
                runOcr(cropped)
            }

            _uiState.value = ScannerUiState.PreviewCaptured(
                bitmap = cropped,
                ocrText = textResult,
                cropRect = CropRect(0, 0, cropped.width, cropped.height),
                rotationDegrees = 0,
            )
        }
    }

    fun editOcr() {
        val current = _uiState.value as? ScannerUiState.PreviewCaptured ?: return
        _uiState.value = ScannerUiState.OcrEditing(
            bitmap = current.bitmap,
            originalOcr = current.ocrText,
            editedOcr = current.ocrText
        )
    }

    fun updateOcrText(newText: String) {
        val editing = _uiState.value as? ScannerUiState.OcrEditing ?: return
        _uiState.value = editing.copy(editedOcr = newText)
    }

    fun confirmOcrEdit() {
        val editing = _uiState.value as? ScannerUiState.OcrEditing ?: return
        _uiState.value = ScannerUiState.PreviewCaptured(
            bitmap = editing.bitmap,
            ocrText = editing.editedOcr,
            cropRect = CropRect(0, 0, editing.bitmap.width, editing.bitmap.height),
            rotationDegrees = 0
        )
    }

    fun saveDocument(title: String, category: String, tags: List<String>) {
        val current = _uiState.value as? ScannerUiState.PreviewCaptured ?: return

        viewModelScope.launch {
            try {
                val filePath = saveBitmap(current.bitmap, "doc_${System.currentTimeMillis()}.jpg")
                val thumbPath = saveBitmap(current.bitmap.scale(300, 300), "thumb_${System.currentTimeMillis()}.jpg")

                val document = Document(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    fileUri = filePath,
                    thumbnailUri = thumbPath,
                    ocrText = current.ocrText,
                    createdAt = System.currentTimeMillis(),
                    isSynced = false,
                    pageCount = 1,
                    fileSize = File(filePath).length(),
                    isFavorite = false,
                    isPinned = false,
                    tags = tags,
                    category = category,
                    isTrashed = false,
                    lastModified = System.currentTimeMillis(),
                    syncVersion = 1,
                    remoteId = null,
                    deletedAt = null
                )

                val result = documentRepository.insert(document)
                when (result) {
                    is AppResult.Success -> _uiState.value = ScannerUiState.LivePreview
                    is AppResult.Error -> _uiState.value = ScannerUiState.Error(result.message ?: "Failed to save")
                    AppResult.Loading -> { /* not used */ }
                }
            } catch (e: Exception) {
                _uiState.value = ScannerUiState.Error(e.message ?: "Failed to save document")
            }
        }
    }

    fun rotateClockwise() {
        val current = _uiState.value as? ScannerUiState.PreviewCaptured ?: return
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(
            current.bitmap, 0, 0,
            current.bitmap.width, current.bitmap.height,
            matrix, true
        )
        onImageCaptured(rotated, CropRect(0, 0, rotated.width, rotated.height))
    }

    fun applyCrop(rect: CropRect) {
        val current = _uiState.value as? ScannerUiState.PreviewCaptured ?: return
        val coerced = rect.coerce(current.bitmap.width, current.bitmap.height)
        val cropped = current.bitmap.crop(coerced)
        onImageCaptured(cropped, CropRect(0, 0, cropped.width, cropped.height))
    }

    fun retake() {
        _uiState.value = ScannerUiState.LivePreview
    }

    private suspend fun getRecognizerForScript(script: String): TextRecognizer {
        return withContext(Dispatchers.IO) {
            when (script) {
                "chinese" -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
                "devanagari" -> TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
                "japanese" -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
                "korean" -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
                else -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) // Latin
            }
        }
    }

    private suspend fun runOcr(bitmap: Bitmap): String {
        val script = preferencesManager.ocrScript.first()
        val recognizer = getRecognizerForScript(script)
        val scaled = bitmap.scale(
            (bitmap.width * 0.8f).toInt().coerceAtLeast(1),
            (bitmap.height * 0.8f).toInt().coerceAtLeast(1),
        )
        val image = InputImage.fromBitmap(scaled, 0)
        return recognizer.process(image).await().text
    }

    private fun saveBitmap(bitmap: Bitmap, fileName: String): String {
        val dir = File(getApplication<Application>().filesDir, "documents")
        dir.mkdirs()
        val file = File(dir, fileName)
        FileOutputStream(file).use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
        }
        return file.absolutePath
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