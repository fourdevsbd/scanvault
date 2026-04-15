package com.fourdevs.scanvault.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fourdevs.scanvault.data.local.dao.DocumentDao
import com.fourdevs.scanvault.data.local.entity.DocumentEntity
import android.content.Context

@Database(
    entities = [DocumentEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ScanVaultDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao

    companion object {

        fun getInstance(context: Context): ScanVaultDatabase {
            return Room.databaseBuilder(
                        context,
                        ScanVaultDatabase::class.java,
                        "scanvault.db"
                    ).fallbackToDestructiveMigration(false)  // safety net – remove in production after migration tested
                .build()
        }
    }
}