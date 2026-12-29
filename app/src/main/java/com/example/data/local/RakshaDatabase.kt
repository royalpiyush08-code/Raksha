package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationMessageEntity::class,
        QuickNoteEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RakshaDatabase : RoomDatabase() {
    abstract fun rakshaDao(): RakshaDao

    companion object {
        @Volatile
        private var instance: RakshaDatabase? = null

        fun getInstance(context: Context): RakshaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RakshaDatabase::class.java,
                    "raksha_local.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
