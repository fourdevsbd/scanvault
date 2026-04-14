package com.fourdevs.scanvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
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
    private var selectedSort = DocumentSortOption.NEWEST
    private var selectedCategory = "All"
    private var currentQuery = ""
    private var observeJob: Job? = null

    init {
        observe()
    }

    fun toggleLayout() {
        isGrid = !isGrid
        observe()
    }

    fun selectSort(option: DocumentSortOption) {
        selectedSort = option
        observe()
    }

    fun selectCategory(category: String) {
        selectedCategory = category
        observe()
    }

    fun setQuery(query: String) {
        currentQuery = query
        observe()
    }

    fun moveToTrash(document: Document) {
        viewModelScope.launch {
            repository.update(document.copy(isTrashed = true))
        }
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            val source = when {
                currentQuery.isNotBlank() -> repository.search(currentQuery)
                selectedCategory != "All" -> repository.filter(selectedCategory)
                selectedSort == DocumentSortOption.TITLE -> repository.sort("title")
                else -> repository.observeDocuments()
            }
            source.collectLatest { docs ->
                _uiState.value = DocumentsUiState.Success(
                    documents = docs,
                    isGrid = isGrid,
                    selectedSort = selectedSort,
                    selectedCategory = selectedCategory,
                )
            }
        }
    }
}
