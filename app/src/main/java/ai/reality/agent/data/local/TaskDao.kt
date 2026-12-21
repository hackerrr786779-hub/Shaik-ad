package ai.reality.agent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(task: TaskEntity)

    @Query("SELECT * FROM assistant_tasks WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): TaskEntity?

    @Query("UPDATE assistant_tasks SET state = :state, result = :result, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateState(id: String, state: String, result: String?, updatedAt: Long)
}
