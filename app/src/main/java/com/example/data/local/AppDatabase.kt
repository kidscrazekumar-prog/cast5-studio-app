package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChannelEntity::class,
        UploadBatchEntity::class,
        ChannelUploadTaskEntity::class,
        MetadataTemplateEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun channelDao(): ChannelDao
    abstract fun uploadDao(): UploadDao
    abstract fun metadataTemplateDao(): MetadataTemplateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE upload_batches ADD COLUMN thumbnailLocalPath TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN customTagSuffix TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE upload_batches ADD COLUMN isShort INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "ALTER TABLE channel_upload_tasks ADD COLUMN thumbnailStatus TEXT NOT NULL DEFAULT 'NONE'"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS metadata_templates (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "titlePrefix TEXT NOT NULL, " +
                        "descriptionTemplate TEXT NOT NULL, " +
                        "tagsCsv TEXT NOT NULL, " +
                        "categoryId TEXT NOT NULL, " +
                        "isShort INTEGER NOT NULL DEFAULT 0, " +
                        "createdAt INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN viewCount TEXT NOT NULL DEFAULT '0'")
                db.execSQL("ALTER TABLE channel_upload_tasks ADD COLUMN resumableSessionUri TEXT")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN defaultPlaylistId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE channels ADD COLUMN defaultPlaylistTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE channel_upload_tasks ADD COLUMN targetPlaylistId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE channel_upload_tasks ADD COLUMN targetPlaylistTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "ALTER TABLE channel_upload_tasks ADD COLUMN playlistStatus TEXT NOT NULL DEFAULT 'NONE'"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cast5_studio.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
