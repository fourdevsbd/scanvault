package com.fourdevs.scanvault.data.remote

import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.domain.repository.FirebaseSyncRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseSyncRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val documentDao: DocumentDao,
) : FirebaseSyncRepository {

    override fun authState(): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null).isSuccess }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signInWithGoogle(idToken: String): AppResult<Unit> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).await()
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error(it.message ?: "Google sign-in failed", it) },
    )

    override suspend fun signOut(): AppResult<Unit> = runCatching {
        auth.signOut()
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error(it.message ?: "Sign out failed", it) },
    )

    override suspend fun syncPendingDocuments(): AppResult<Unit> = runCatching {
        val userId = auth.currentUser?.uid ?: error("User is not authenticated")
        documentDao.getUnsyncedDocuments().forEach { doc ->
            val ref = storage.reference.child("users/$userId/documents/${doc.id}.pdf")
            ref.putFile(android.net.Uri.parse(doc.fileUri)).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            val metadata = hashMapOf(
                "id" to doc.id,
                "title" to doc.title,
                "ocrText" to doc.ocrText,
                "createdAt" to doc.createdAt,
                "fileSize" to doc.fileSize,
                "pageCount" to doc.pageCount,
                "downloadUrl" to downloadUrl,
            )
            firestore.collection("users").document(userId)
                .collection("documents")
                .document(doc.id)
                .set(metadata)
                .await()
            documentDao.updateSyncStatus(doc.id, true)
        }
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error(it.message ?: "Cloud sync failed", it) },
    )
}
