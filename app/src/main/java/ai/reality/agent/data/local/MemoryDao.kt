package ai.reality.agent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query(
        "SELECT * FROM memory_entries WHERE instr(lower(content), lower(:query)) > 0 " +
            "ORDER BY updatedAt DESC LIMIT :limit",
    )
    suspend fun findRelevant(query: String, limit: Int): List<MemoryEntity>

    @Insert
    suspend fun insert(entry: MemoryEntity): Long

    @Query("SELECT * FROM memory_entries WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): MemoryEntity?

    @Update
    suspend fun update(entry: MemoryEntity)

    @Query("DELETE FROM memory_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM memory_entries")
    suspend fun deleteAll()
}
