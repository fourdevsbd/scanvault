package com.fourdevs.scanvault.data.repository

import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.core.model.toDomain
import com.fourdevs.scanvault.core.model.toEntity
import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DocumentRepositoryImpl @Inject constructor(
    private val dao: DocumentDao
) : DocumentRepository {

    override fun observeDocuments(): Flow<List<Document>> =
        dao.getDocuments().map { list -> list.map { it.toDomain() } }

    override fun search(query: String): Flow<List<Document>> =
        dao.search(query).map { list -> list.map { it.toDomain() } }

    override fun filter(category: String): Flow<List<Document>> =
        dao.filterByCategory(category).map { list -> list.map { it.toDomain() } }

    override fun sort(sortBy: String): Flow<List<Document>> =
        dao.sort(sortBy).map { list -> list.map { it.toDomain() } }

    override suspend fun insert(document: Document): AppResult<Unit> = dbCall {
        val entity = document.toEntity().copy(lastModified = System.currentTimeMillis())
        dao.insert(entity)
    }

    override suspend fun update(document: Document): AppResult<Unit> = dbCall {
        val entity = document.toEntity().copy(lastModified = System.currentTimeMillis())
        dao.update(entity)
    }

    override suspend fun delete(document: Document): AppResult<Unit> = dbCall {
        dao.delete(document.toEntity())
    }

    override suspend fun moveToTrash(id: String): AppResult<Unit> = dbCall {
        dao.moveToTrash(id)
    }

    override suspend fun restoreFromTrash(id: String): AppResult<Unit> = dbCall {
        dao.restoreFromTrash(id)
    }

    override fun observeTrash(): Flow<List<Document>> =
        dao.getTrashedDocuments().map { list -> list.map { it.toDomain() } }

    private suspend fun dbCall(block: suspend () -> Unit): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { block() }
                .fold(
                    onSuccess = { AppResult.Success(Unit) },
                    onFailure = { AppResult.Error(it.message ?: "DB error", it) }
                )
        }
}