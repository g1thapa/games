package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ScoreRecord::class, ConsolePrefs::class],
    version = 1,
    exportSchema = false,
)
abstract class BrickDatabase : RoomDatabase() {
    abstract fun brickDao(): BrickDao

    companion object {
        @Volatile
        private var instance: BrickDatabase? = null

        fun getInstance(context: Context): BrickDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrickDatabase::class.java,
                    "brick_9999.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
