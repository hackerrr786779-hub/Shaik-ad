package ai.reality.agent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CodingTaskDao {
    @Query(
        "SELECT * FROM coding_tasks WHERE projectId = :projectId AND ownerId = :ownerId ORDER BY updatedAt DESC",
    )
    fun observeTasks(projectId: String, ownerId: String): Flow<List<CodingTaskEntity>>

    @Query("SELECT * FROM coding_tasks WHERE id = :taskId AND ownerId = :ownerId LIMIT 1")
    suspend fun findTask(taskId: String, ownerId: String): CodingTaskEntity?

    @Insert
    suspend fun insert(task: CodingTaskEntity)

    @Update
    suspend fun update(task: CodingTaskEntity): Int

    @Query(
        """
        UPDATE coding_tasks
        SET status = 'INTERRUPTED', error = 'App closed before this task finished.', updatedAt = :updatedAt
        WHERE ownerId = :ownerId AND status IN ('PLANNING', 'WRITING_FILES', 'REVIEWING')
        """,
    )
    suspend fun markInterrupted(ownerId: String, updatedAt: Long)
}
