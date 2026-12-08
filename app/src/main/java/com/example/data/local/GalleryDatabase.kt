package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AlbumEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity

@Database(
    entities = [MediaItemEntity::class, AlbumEntity::class, SyncLogEntity::class],
    version = 3,
    exportSchema = false
)
abstract class GalleryDatabase : RoomDatabase() {
    abstract fun galleryDao(): GalleryDao

    companion object {
        @Volatile
        private var instance: GalleryDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE media_items ADD COLUMN longitude REAL")
                db.execSQL("ALTER TABLE media_items ADD COLUMN isMotionPhoto INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE media_items ADD COLUMN motionVideoOffsetBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE media_items ADD COLUMN detectedLabelsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_items ADD COLUMN detectedText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_items ADD COLUMN faceCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE media_items ADD COLUMN blurScore REAL NOT NULL DEFAULT 100.0")
                db.execSQL("ALTER TABLE media_items ADD COLUMN originalSourceUri TEXT")
                db.execSQL("ALTER TABLE media_items ADD COLUMN encryptedFilePath TEXT")
                db.execSQL("ALTER TABLE albums ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN groupName TEXT")
                db.execSQL("ALTER TABLE albums ADD COLUMN isEssential INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): GalleryDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GalleryDatabase::class.java,
                    "one_gallery_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
