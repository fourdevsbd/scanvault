package com.fourdevs.scanvault.viewmodel

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import com.fourdevs.scanvault.export.PdfExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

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

    // NEW: Safe Scoped Storage PDF Export
    fun exportToPdf(context: Context, document: Document) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bitmap = BitmapFactory.decodeFile(document.fileUri) ?: throw Exception("Image missing")

                // Export to temporary cache file first
                val tempFile = File.createTempFile("export_", ".pdf", context.cacheDir)
                PdfExporter.export(listOf(bitmap), tempFile)

                // Move to public Downloads folder via MediaStore
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "${document.title}_${System.currentTimeMillis()}.pdf")
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ScanVault")
                    }
                }

                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let { destUri ->
                    resolver.openOutputStream(destUri)?.use { outStream ->
                        tempFile.inputStream().use { inStream ->
                            inStream.copyTo(outStream)
                        }
                    }
                }
                tempFile.delete()

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "PDF Saved to Downloads/ScanVault", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Export Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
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