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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "export_records")
data class ExportRecordEntity(
    @PrimaryKey val id: String,
    val platformName: String,
    val presetId: String,
    val presetLabel: String,
    val mediaKind: String,
    val sourceResolution: String,
    val targetResolution: String,
    val originalSizeBytes: Long,
    val exportedSizeBytes: Long,
    val outputUri: String,
    val fileName: String,
    val createdAtMillis: Long,
) {
    val platform: SocialPlatform
        get() = SocialPlatform.entries.firstOrNull { it.name == platformName } ?: SocialPlatform.WHATSAPP

    val kind: MediaKind
        get() = MediaKind.entries.firstOrNull { it.name == mediaKind } ?: MediaKind.IMAGE
}

@Dao
interface ExportDao {
    @Query("SELECT * FROM export_records ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ExportRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ExportRecordEntity)

    @Query("DELETE FROM export_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM export_records")
    suspend fun clearAll()
}

@Database(
    entities = [ExportRecordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ExportDatabase : RoomDatabase() {
    abstract fun exportDao(): ExportDao

    companion object {
        @Volatile
        private var INSTANCE: ExportDatabase? = null

        fun getInstance(context: Context): ExportDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExportDatabase::class.java,
                    "hd_ekspor.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
