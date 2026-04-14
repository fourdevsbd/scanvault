package com.fourdevs.scanvault.data.repository

import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.core.model.toDomain
import com.fourdevs.scanvault.core.model.toEntity
import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DocumentRepositoryImpl @Inject constructor(
    private val dao: DocumentDao,
) : DocumentRepository {
    override fun observeDocuments(): Flow<List<Document>> = dao.getDocuments().map { it.map { d -> d.toDomain() } }

    override fun search(query: String): Flow<List<Document>> = dao.search(query).map { it.map { d -> d.toDomain() } }

    override fun filter(category: String): Flow<List<Document>> = dao.filterByCategory(category).map { it.map { d -> d.toDomain() } }

    override fun sort(sortBy: String): Flow<List<Document>> = dao.sort(sortBy).map { it.map { d -> d.toDomain() } }

    override suspend fun insert(document: Document): AppResult<Unit> = dbCall { dao.insert(document.toEntity()) }

    override suspend fun update(document: Document): AppResult<Unit> = dbCall { dao.update(document.toEntity()) }

    override suspend fun delete(document: Document): AppResult<Unit> = dbCall { dao.delete(document.toEntity()) }

    private suspend fun dbCall(block: suspend () -> Unit): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatching { block() }
            .fold(
                onSuccess = { AppResult.Success(Unit) },
                onFailure = { AppResult.Error(it.message ?: "Database operation failed", it) },
            )
    }
}
