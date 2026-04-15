package com.fourdevs.scanvault.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.fourdevs.scanvault.core.analytics.AnalyticsTracker
import com.fourdevs.scanvault.core.analytics.FirebaseAnalyticsTracker
import com.fourdevs.scanvault.core.notifications.NotificationHelper
import com.fourdevs.scanvault.data.local.ScanVaultDatabase
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.data.remote.FirebaseSyncRepositoryImpl
import com.fourdevs.scanvault.data.repository.DocumentRepositoryImpl
import com.fourdevs.scanvault.domain.repository.DocumentRepository
import com.fourdevs.scanvault.domain.repository.FirebaseSyncRepository
import com.fourdevs.scanvault.work.SyncWorker
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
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
        ScanVaultDatabase.getInstance(context)

    @Provides
    fun provideDocumentDao(db: ScanVaultDatabase): DocumentDao = db.documentDao()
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

    @Provides
    @Singleton
    fun provideAnalytics(@ApplicationContext context: Context): FirebaseAnalytics =
        FirebaseAnalytics.getInstance(context)

    @Provides
    @Singleton
    fun provideMessaging(): FirebaseMessaging = FirebaseMessaging.getInstance()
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

@Module
@InstallIn(SingletonComponent::class)
object AnalyticsModule {
    @Provides
    @Singleton
    fun provideAnalyticsTracker(impl: FirebaseAnalyticsTracker): AnalyticsTracker = impl
}

@Module
@InstallIn(SingletonComponent::class)
object WorkerModule {
    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun provideNotificationHelper(@ApplicationContext context: Context): NotificationHelper =
        NotificationHelper(context)
}