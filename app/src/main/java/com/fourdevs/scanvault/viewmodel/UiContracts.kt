package com.fourdevs.scanvault.viewmodel

import com.fourdevs.scanvault.core.model.Document

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(val recent: List<Document>) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

sealed interface DocumentsUiState {
    data object Loading : DocumentsUiState
    data class Success(val documents: List<Document>, val isGrid: Boolean) : DocumentsUiState
    data class Error(val message: String) : DocumentsUiState
}

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data object Processing : ScannerUiState
    data class Success(val detectedText: String) : ScannerUiState
    data class Error(val message: String) : ScannerUiState
}
