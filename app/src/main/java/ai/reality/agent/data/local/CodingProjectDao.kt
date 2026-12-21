package ai.reality.agent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CodingProjectDao {
    @Query("SELECT * FROM coding_projects WHERE ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeProjects(ownerId: String): Flow<List<CodingProjectEntity>>

    @Query("SELECT * FROM coding_projects WHERE id = :projectId AND ownerId = :ownerId LIMIT 1")
    suspend fun findProject(projectId: String, ownerId: String): CodingProjectEntity?

    @Insert
    suspend fun insert(project: CodingProjectEntity)

    @Query("UPDATE coding_projects SET updatedAt = :updatedAt WHERE id = :projectId AND ownerId = :ownerId")
    suspend fun touch(projectId: String, ownerId: String, updatedAt: Long)

    @Query("DELETE FROM coding_projects WHERE id = :projectId AND ownerId = :ownerId")
    suspend fun delete(projectId: String, ownerId: String)
}
