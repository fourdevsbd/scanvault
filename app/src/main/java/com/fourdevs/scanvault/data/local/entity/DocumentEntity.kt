package com.fourdevs.scanvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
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
    val tags: String,
    val category: String,
    val isTrashed: Boolean,

    // NEW: Conflict resolution & sync improvements
    val lastModified: Long = System.currentTimeMillis(),
    val syncVersion: Int = 1,
    val remoteId: String? = null,       // Firestore doc ID if different from local id
    val deletedAt: Long? = null         // soft-delete timestamp for trash auto-cleanup
)