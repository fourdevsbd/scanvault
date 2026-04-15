package com.fourdevs.scanvault.data.remote

import android.net.Uri
import android.os.Bundle
import com.fourdevs.scanvault.core.analytics.AnalyticsTracker
import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.data.local.entity.DocumentEntity
import com.fourdevs.scanvault.domain.repository.FirebaseSyncRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.math.pow

class FirebaseSyncRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val dao: DocumentDao,
    private val analytics: AnalyticsTracker
) : FirebaseSyncRepository {

    override fun authState(): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser != null).isSuccess
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signInWithGoogle(idToken: String): AppResult<Unit> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).await()
        analytics.logEvent("login_success")
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { e ->
            analytics.logEvent("login_failed", Bundle().apply { putString("error", e.message) })
            AppResult.Error(e.message ?: "Google sign-in failed", e)
        }
    )

    override suspend fun signOut(): AppResult<Unit> = runCatching {
        auth.signOut()
        analytics.logEvent("logout")
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { e -> AppResult.Error(e.message ?: "Sign out failed", e) }
    )

    override suspend fun syncPendingDocuments(): AppResult<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: error("Not authenticated")
            val unsynced = dao.getUnsyncedDocuments()
            if (unsynced.isEmpty()) {
                analytics.logEvent("sync_skipped_no_documents")
                return AppResult.Success(Unit)
            }

            val startTime = System.currentTimeMillis()
            val anyFailure = AtomicBoolean(false)
            val semaphore = Semaphore(3)

            coroutineScope {
                val jobs = unsynced.map { doc ->
                    async {
                        semaphore.acquire()
                        try {
                            syncSingleDocument(userId, doc)
                        } catch (e: Exception) {
                            anyFailure.set(true)
                            Timber.e(e, "Failed to sync ${doc.id}")
                            analytics.logEvent("document_sync_failed", Bundle().apply {
                                putString("doc_id", doc.id)
                                putString("error", e.message)
                            })
                        } finally {
                            semaphore.release()
                        }
                    }
                }
                jobs.forEach { it.await() }
            }

            val duration = System.currentTimeMillis() - startTime
            analytics.logEvent("documents_synced", Bundle().apply {
                putInt("count", unsynced.size)
                putBoolean("partial_failure", anyFailure.get())
                putLong("duration_ms", duration)
            })

            if (anyFailure.get()) AppResult.Error("Some documents failed to sync")
            else AppResult.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Critical sync failure")
            analytics.logEvent("sync_critical_failure", Bundle().apply { putString("error", e.message) })
            AppResult.Error(e.message ?: "Sync failed", e)
        }
    }

    private suspend fun syncSingleDocument(userId: String, doc: DocumentEntity) {
        var lastException: Exception? = null
        val maxAttempts = 3
        val baseDelayMs = 1000L

        for (attempt in 1..maxAttempts) {
            try {
                val remoteDocRef = firestore.collection("users")
                    .document(userId)
                    .collection("documents")
                    .document(doc.remoteId ?: doc.id)

                val snapshot = withTimeoutOrNull(5000L) { remoteDocRef.get().await() }
                if (snapshot != null && snapshot.exists()) {
                    val remoteLastModified = snapshot.getLong("lastModified") ?: 0L
                    if (remoteLastModified > doc.lastModified) {
                        analytics.logEvent("sync_conflict_skipped", Bundle().apply {
                            putString("doc_id", doc.id)
                            putLong("remote", remoteLastModified)
                            putLong("local", doc.lastModified)
                        })
                        return
                    }
                }

                val fileExt = if (doc.fileUri.endsWith(".pdf")) "pdf" else "jpg"
                val storageRef = storage.reference
                    .child("users/$userId/documents/${doc.id}.$fileExt")
                storageRef.putFile(Uri.parse(doc.fileUri)).await()
                val downloadUrl = storageRef.downloadUrl.await().toString()

                val metadata = mapOf(
                    "id" to doc.id,
                    "title" to doc.title,
                    "downloadUrl" to downloadUrl,
                    "ocrText" to doc.ocrText,
                    "createdAt" to doc.createdAt,
                    "lastModified" to doc.lastModified,
                    "syncVersion" to doc.syncVersion,
                    "fileSize" to doc.fileSize,
                    "pageCount" to doc.pageCount,
                    "category" to doc.category
                )
                remoteDocRef.set(metadata).await()
                dao.updateSyncStatus(doc.id, true, System.currentTimeMillis())

                analytics.logEvent("document_synced", Bundle().apply {
                    putString("doc_id", doc.id)
                    putInt("attempt", attempt)
                })
                return
            } catch (e: Exception) {
                lastException = e
                Timber.w(e, "Attempt $attempt failed for ${doc.id}")
                if (attempt < maxAttempts) {
                    val delayMs = baseDelayMs * 2.0.pow(attempt - 1).toLong()
                    kotlinx.coroutines.delay(delayMs)
                }
            }
        }
        throw lastException ?: Exception("Unknown error syncing ${doc.id}")
    }
}