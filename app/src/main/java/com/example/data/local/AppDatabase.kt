package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PendudukEntity::class,
        SuratEntity::class,
        SyncMetaEntity::class,
        DeletedSyncEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pendudukDao(): PendudukDao
    abstract fun suratDao(): SuratDao
    abstract fun syncMetaDao(): SyncMetaDao
    abstract fun deletedSyncDao(): DeletedSyncDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE penduduk ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE surat_pengantar ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sync_meta ADD COLUMN cloudSeeded INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sync_meta ADD COLUMN activeVillageId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_meta ADD COLUMN activeJoinCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_meta ADD COLUMN isVillageOwner INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS deleted_sync (
                        `key` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `collectionType` TEXT NOT NULL,
                        `docId` TEXT NOT NULL,
                        `villageId` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`key`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "desa_lon_baroh_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
