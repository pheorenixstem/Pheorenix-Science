package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey val cacheKey: String, // "$entryId|$languageCodeOrName"
    val entryId: String,
    val languageName: String,
    val translatedText: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translation_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getByKey(key: String): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TranslationCacheEntity)

    @Query("DELETE FROM translation_cache")
    suspend fun clearAll()
}

@Database(
    entities = [TranslationCacheEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PhysicaDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao

    companion object {
        @Volatile
        private var INSTANCE: PhysicaDatabase? = null

        fun getInstance(context: Context): PhysicaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PhysicaDatabase::class.java,
                    "physica_cache.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
