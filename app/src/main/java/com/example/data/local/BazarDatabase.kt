package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProductEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        NotificationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BazarDatabase : RoomDatabase() {
    abstract fun bazarDao(): BazarDao

    companion object {
        @Volatile
        private var INSTANCE: BazarDatabase? = null

        fun getInstance(context: Context): BazarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BazarDatabase::class.java,
                    "murshidabad_bazar.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
