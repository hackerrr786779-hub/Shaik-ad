package ai.reality.agent.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "coding_projects",
    indices = [Index(value = ["ownerId", "updatedAt"])],
)
data class CodingProjectEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val description: String,
    val projectType: String,
    val createdAt: Long,
    val updatedAt: Long,
)
