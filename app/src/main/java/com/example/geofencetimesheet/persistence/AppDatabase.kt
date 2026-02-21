package com.example.geofencetimesheet.persistence

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.geofencetimesheet.models.GeofenceEntity
import com.example.geofencetimesheet.models.GeofenceLog

@Database(entities = [GeofenceEntity::class, GeofenceLog::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun geofenceDao(): GeofenceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add dwellTime column to geofences table
                db.execSQL("ALTER TABLE geofences ADD COLUMN dwellTime INTEGER NOT NULL DEFAULT 0")
                
                // Create geofence_logs table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS geofence_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        geofenceName TEXT NOT NULL,
                        transitionType TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "geofence_database"
                )
                .addMigrations(MIGRATION_1_2)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
