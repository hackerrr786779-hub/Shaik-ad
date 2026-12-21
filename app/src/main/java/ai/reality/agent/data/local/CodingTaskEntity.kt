package ai.reality.agent.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "coding_tasks",
    foreignKeys = [
        ForeignKey(
            entity = CodingProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId", "updatedAt"]), Index(value = ["ownerId", "status"])],
)
data class CodingTaskEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val ownerId: String,
    val request: String,
    val status: String,
    val plan: String,
    val result: String?,
    val error: String?,
    val filesWritten: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
