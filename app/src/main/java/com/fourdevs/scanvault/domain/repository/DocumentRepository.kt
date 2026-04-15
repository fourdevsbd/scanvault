package com.fourdevs.scanvault.domain.repository

import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.core.util.AppResult
import kotlinx.coroutines.flow.Flow

interface DocumentRepository {
    fun observeDocuments(): Flow<List<Document>>
    fun search(query: String): Flow<List<Document>>
    fun filter(category: String): Flow<List<Document>>
    fun sort(sortBy: String): Flow<List<Document>>
    suspend fun insert(document: Document): AppResult<Unit>
    suspend fun update(document: Document): AppResult<Unit>
    suspend fun delete(document: Document): AppResult<Unit>

    // Trash support
    suspend fun moveToTrash(id: String): AppResult<Unit>
    suspend fun restoreFromTrash(id: String): AppResult<Unit>
    fun observeTrash(): Flow<List<Document>>
}