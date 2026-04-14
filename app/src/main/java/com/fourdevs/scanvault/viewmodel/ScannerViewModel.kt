package com.fourdevs.scanvault.viewmodel

import android.graphics.Bitmap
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

@HiltViewModel
class ScannerViewModel @Inject constructor() : ViewModel() {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun runOcr(bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.value = ScannerUiState.Processing
            runCatching {
                val image = InputImage.fromBitmap(bitmap, 0)
                recognizer.process(image).await().text
            }.fold(
                onSuccess = { _uiState.value = ScannerUiState.Success(it) },
                onFailure = { _uiState.value = ScannerUiState.Error(it.message ?: "OCR failed") },
            )
        }
    }
}
