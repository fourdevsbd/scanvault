package com.fourdevs.scanvault.di

import android.content.Context
import androidx.room.Room
import com.fourdevs.scanvault.data.local.ScanVaultDatabase
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.data.remote.FirebaseSyncRepositoryImpl
import com.fourdevs.scanvault.data.repository.DocumentRepositoryImpl
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import com.fourdevs.scanvault.domain.repository.FirebaseSyncRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ScanVaultDatabase =
        Room.databaseBuilder(context, ScanVaultDatabase::class.java, "scanvault.db").build()

    @Provides
    fun provideDocumentDao(database: ScanVaultDatabase): DocumentDao = database.documentDao()
}

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    @Provides
    @Singleton
    fun provideAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideStorage(): FirebaseStorage = FirebaseStorage.getInstance()
}

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun provideDocumentRepository(impl: DocumentRepositoryImpl): DocumentRepository = impl

    @Provides
    @Singleton
    fun provideFirebaseSyncRepository(impl: FirebaseSyncRepositoryImpl): FirebaseSyncRepository = impl
}
