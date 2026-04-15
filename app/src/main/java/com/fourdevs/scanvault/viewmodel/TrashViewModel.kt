package com.fourdevs.scanvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrashViewModel @Inject constructor(
    private val repository: DocumentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<TrashUiState>(TrashUiState.Loading)
    val uiState: StateFlow<TrashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeTrash().collect { docs ->
                _uiState.value = TrashUiState.Success(docs)
            }
        }
    }

    fun restore(document: Document) {
        viewModelScope.launch {
            repository.restoreFromTrash(document.id)
        }
    }

    fun deletePermanently(document: Document) {
        viewModelScope.launch {
            repository.delete(document)
        }
    }
}

sealed interface TrashUiState {
    data object Loading : TrashUiState
    data class Success(val documents: List<Document>) : TrashUiState
    data class Error(val message: String) : TrashUiState
}