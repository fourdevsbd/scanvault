package com.fourdevs.scanvault.data.local.dao

import androidx.room.*
import com.fourdevs.scanvault.data.local.entity.DocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: DocumentEntity)

    @Update
    suspend fun update(document: DocumentEntity)

    @Delete
    suspend fun delete(document: DocumentEntity)

    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY createdAt DESC")
    fun getDocuments(): Flow<List<DocumentEntity>>

    @Query("""
        SELECT * FROM documents 
        WHERE isTrashed = 0 
          AND (title LIKE '%' || :query || '%' OR ocrText LIKE '%' || :query || '%')
        ORDER BY createdAt DESC
    """)
    fun search(query: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND category = :category ORDER BY createdAt DESC")
    fun filterByCategory(category: String): Flow<List<DocumentEntity>>

    // FIXED: robust sorting – separate queries for clarity
    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY title COLLATE NOCASE ASC")
    fun sortByTitle(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY createdAt DESC")
    fun sortByDate(): Flow<List<DocumentEntity>>

    // Helper for ViewModel
    fun sort(sortBy: String): Flow<List<DocumentEntity>> {
        return if (sortBy == "title") sortByTitle() else sortByDate()
    }

    @Query("UPDATE documents SET isSynced = :isSynced, lastModified = :lastModified WHERE id = :id")
    suspend fun updateSyncStatus(id: String, isSynced: Boolean, lastModified: Long = System.currentTimeMillis())

    @Query("SELECT * FROM documents WHERE isSynced = 0 AND isTrashed = 0")
    suspend fun getUnsyncedDocuments(): List<DocumentEntity>

    // Trash support
    @Query("SELECT * FROM documents WHERE isTrashed = 1 ORDER BY deletedAt DESC")
    fun getTrashedDocuments(): Flow<List<DocumentEntity>>

    @Query("UPDATE documents SET isTrashed = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun moveToTrash(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET isTrashed = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: String)

    @Query("DELETE FROM documents WHERE isTrashed = 1 AND deletedAt <= :cutoffDate")
    suspend fun deletePermanentlyOldTrashed(cutoffDate: Long)
}