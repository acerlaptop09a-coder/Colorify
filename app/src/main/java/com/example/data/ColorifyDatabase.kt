package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedColorEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ColorifyDatabase : RoomDatabase() {
    abstract fun savedColorDao(): SavedColorDao

    companion object {
        @Volatile
        private var instance: ColorifyDatabase? = null

        fun getDatabase(context: Context): ColorifyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ColorifyDatabase::class.java,
                    "colorify_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
