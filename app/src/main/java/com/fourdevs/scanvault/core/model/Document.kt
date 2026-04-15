package com.fourdevs.scanvault.core.model

import com.fourdevs.scanvault.data.local.entity.DocumentEntity

data class Document(
    val id: String,
    val title: String,
    val fileUri: String,
    val thumbnailUri: String,
    val ocrText: String,
    val createdAt: Long,
    val isSynced: Boolean,
    val pageCount: Int,
    val fileSize: Long,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val tags: List<String>,
    val category: String,
    val isTrashed: Boolean,
    val lastModified: Long,
    val syncVersion: Int,
    val remoteId: String?,
    val deletedAt: Long?
)

fun DocumentEntity.toDomain() = Document(
    id = id,
    title = title,
    fileUri = fileUri,
    thumbnailUri = thumbnailUri,
    ocrText = ocrText,
    createdAt = createdAt,
    isSynced = isSynced,
    pageCount = pageCount,
    fileSize = fileSize,
    isFavorite = isFavorite,
    isPinned = isPinned,
    tags = tags.split(",").filter { it.isNotBlank() },
    category = category,
    isTrashed = isTrashed,
    lastModified = lastModified,
    syncVersion = syncVersion,
    remoteId = remoteId,
    deletedAt = deletedAt
)

fun Document.toEntity() = DocumentEntity(
    id = id,
    title = title,
    fileUri = fileUri,
    thumbnailUri = thumbnailUri,
    ocrText = ocrText,
    createdAt = createdAt,
    isSynced = isSynced,
    pageCount = pageCount,
    fileSize = fileSize,
    isFavorite = isFavorite,
    isPinned = isPinned,
    tags = tags.joinToString(","),
    category = category,
    isTrashed = isTrashed,
    lastModified = lastModified,
    syncVersion = syncVersion,
    remoteId = remoteId,
    deletedAt = deletedAt
)