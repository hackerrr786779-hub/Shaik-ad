package ai.reality.agent.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "assistant_tasks", indices = [Index("state"), Index("createdAt")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val payload: String,
    val state: String,
    val result: String?,
    val createdAt: Long,
    val updatedAt: Long,
)
