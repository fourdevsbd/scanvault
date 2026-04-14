package com.fourdevs.scanvault.viewmodel

import com.fourdevs.scanvault.core.model.Document

enum class DocumentSortOption(val label: String, val dbKey: String) {
    NEWEST("Newest", "createdAt"),
    TITLE("Title", "title"),
}

sealed interface DocumentsUiState {
    data object Loading : DocumentsUiState
    data class Success(
        val documents: List<Document>,
        val isGrid: Boolean,
        val selectedSort: DocumentSortOption,
        val selectedCategory: String,
    ) : DocumentsUiState

    data class Error(val message: String) : DocumentsUiState
}
