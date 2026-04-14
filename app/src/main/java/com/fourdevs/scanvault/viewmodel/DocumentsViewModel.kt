package com.fourdevs.scanvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@HiltViewModel
class DocumentsViewModel @Inject constructor(
    private val repository: DocumentRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DocumentsUiState>(DocumentsUiState.Loading)
    val uiState: StateFlow<DocumentsUiState> = _uiState.asStateFlow()

    private var isGrid = true

    init {
        observe()
    }

    fun toggleLayout() {
        isGrid = !isGrid
        observe()
    }

    private fun observe() {
        viewModelScope.launch {
            repository.observeDocuments().collectLatest { docs ->
                _uiState.value = DocumentsUiState.Success(docs, isGrid)
            }
        }
    }
}
