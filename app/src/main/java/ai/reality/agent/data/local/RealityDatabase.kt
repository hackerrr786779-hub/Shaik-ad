package ai.reality.agent.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        TaskEntity::class,
        CodingProjectEntity::class,
        CodingTaskEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class RealityDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun taskDao(): TaskDao
    abstract fun codingProjectDao(): CodingProjectDao
    abstract fun codingTaskDao(): CodingTaskDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS memory_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_memory_entries_updatedAt ON memory_entries(updatedAt)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS assistant_tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        kind TEXT NOT NULL,
                        payload TEXT NOT NULL,
                        state TEXT NOT NULL,
                        result TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assistant_tasks_state ON assistant_tasks(state)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assistant_tasks_createdAt ON assistant_tasks(createdAt)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS coding_projects (
                        id TEXT NOT NULL PRIMARY KEY,
                        ownerId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        projectType TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_coding_projects_ownerId_updatedAt " +
                        "ON coding_projects(ownerId, updatedAt)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS coding_tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        projectId TEXT NOT NULL,
                        ownerId TEXT NOT NULL,
                        request TEXT NOT NULL,
                        status TEXT NOT NULL,
                        plan TEXT NOT NULL,
                        result TEXT,
                        error TEXT,
                        filesWritten INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(projectId) REFERENCES coding_projects(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_coding_tasks_projectId_updatedAt " +
                        "ON coding_tasks(projectId, updatedAt)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_coding_tasks_ownerId_status ON coding_tasks(ownerId, status)",
                )
            }
        }
    }
}
