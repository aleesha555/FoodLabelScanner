package uk.ac.tees.mad.s3616168

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * A product the user has looked up. Only public product data is stored locally
 * (no personal information). [productJson] is the full product so it can be shown offline.
 */
@Entity(tableName = "history")
data class HistoryItem(
    @PrimaryKey val barcode: String,
    val name: String?,
    val brands: String?,
    val imageUrl: String?,
    val productJson: String,
    val scannedAt: Long
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY scannedAt DESC")
    fun observeAll(): Flow<List<HistoryItem>>

    @Query("SELECT * FROM history WHERE barcode = :barcode")
    suspend fun getByBarcode(barcode: String): HistoryItem?

    @Upsert
    suspend fun upsert(item: HistoryItem)

    @Query("DELETE FROM history WHERE barcode = :barcode")
    suspend fun delete(barcode: String)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Database(entities = [HistoryItem::class], version = 1, exportSchema = false)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var instance: HistoryDatabase? = null

        fun get(context: Context): HistoryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HistoryDatabase::class.java,
                    "history.db"
                ).build().also { instance = it }
            }
    }
}
