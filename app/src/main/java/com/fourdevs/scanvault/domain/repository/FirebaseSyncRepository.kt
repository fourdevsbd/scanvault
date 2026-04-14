package com.fourdevs.scanvault.domain.repository

import com.fourdevs.scanvault.core.util.AppResult
import kotlinx.coroutines.flow.Flow

interface FirebaseSyncRepository {
    fun authState(): Flow<Boolean>
    suspend fun signInWithGoogle(idToken: String): AppResult<Unit>
    suspend fun signOut(): AppResult<Unit>
    suspend fun syncPendingDocuments(): AppResult<Unit>
}
