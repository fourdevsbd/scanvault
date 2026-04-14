package com.fourdevs.scanvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

    @Query(
        "SELECT * FROM documents WHERE isTrashed = 0 AND (title LIKE '%' || :query || '%' OR ocrText LIKE '%' || :query || '%') ORDER BY createdAt DESC"
    )
    fun search(query: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND category = :category ORDER BY createdAt DESC")
    fun filterByCategory(category: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY CASE WHEN :sortBy = 'title' THEN title END COLLATE NOCASE ASC, createdAt DESC")
    fun sort(sortBy: String): Flow<List<DocumentEntity>>

    @Query("UPDATE documents SET isSynced = :isSynced WHERE id = :id")
    suspend fun updateSyncStatus(id: String, isSynced: Boolean)

    @Query("SELECT * FROM documents WHERE isSynced = 0")
    suspend fun getUnsyncedDocuments(): List<DocumentEntity>
}
