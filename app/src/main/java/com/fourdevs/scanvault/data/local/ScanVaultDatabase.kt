package com.fourdevs.scanvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.data.local.entity.DocumentEntity

@Database(entities = [DocumentEntity::class], version = 1, exportSchema = false)
abstract class ScanVaultDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
}
