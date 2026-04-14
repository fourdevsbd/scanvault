package com.fourdevs.scanvault.viewmodel

import android.app.Application
import android.os.Environment
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StorageStats(
    val totalMb: Long,
    val appUsedMb: Long,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(
        val recent: List<Document>,
        val storageStats: StorageStats,
    ) : HomeUiState

    data class Error(val message: String) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    application: Application,
    private val repository: DocumentRepository,
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    fun refresh() {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            repository.observeDocuments().collect { documents ->
                val stats = calculateStorage()
                _uiState.value = HomeUiState.Success(
                    recent = documents.sortedByDescending { it.createdAt }.take(8),
                    storageStats = stats,
                )
            }
        }
    }

    private fun calculateStorage(): StorageStats {
        val context = getApplication<Application>()
        val appDocDir = File(context.filesDir, "documents").apply { mkdirs() }
        val appDocCacheDir = File(context.cacheDir, "documents").apply { mkdirs() }

        val appUsedBytes = appDocDir.directorySize() + appDocCacheDir.directorySize()
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.totalBytes

        return StorageStats(
            totalMb = totalBytes.bytesToMb(),
            appUsedMb = appUsedBytes.bytesToMb(),
        )
    }

    private fun File.directorySize(): Long {
        if (!exists()) return 0L
        return walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun Long.bytesToMb(): Long = this / (1024L * 1024L)
}
