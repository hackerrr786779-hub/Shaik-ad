package ai.reality.agent.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ai.reality.agent.data.repository.RoomChatRepository
import ai.reality.agent.data.repository.RoomMemoryRepository
import ai.reality.agent.data.repository.RoomCodingProjectRepository
import ai.reality.agent.domain.model.ProjectType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @Test
    fun migrationsPreservePhaseOneDataAndCreatePhaseThreeWorkspaceStorage() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DATABASE_NAME)
        context.openOrCreateDatabase(DATABASE_NAME, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                "CREATE TABLE conversations (id INTEGER NOT NULL, title TEXT NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(id))",
            )
            db.execSQL(
                """
                CREATE TABLE messages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    conversationId INTEGER NOT NULL,
                    role TEXT NOT NULL,
                    content TEXT NOT NULL,
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX index_messages_conversationId_createdAt ON messages(conversationId, createdAt)")
            db.execSQL("CREATE INDEX index_messages_content ON messages(content)")
            db.execSQL("INSERT INTO conversations VALUES (1, 'Conversation', 100)")
            db.execSQL("INSERT INTO messages (conversationId, role, content, createdAt) VALUES (1, 'USER', 'kept message', 200)")
            db.version = 1
        }

        val database = Room.databaseBuilder(context, RealityDatabase::class.java, DATABASE_NAME)
            .addMigrations(RealityDatabase.MIGRATION_1_2, RealityDatabase.MIGRATION_2_3)
            .build()
        try {
            val chatRepository = RoomChatRepository(database.conversationDao(), database.messageDao())
            val memoryRepository = RoomMemoryRepository(database.memoryDao())
            val codingRepository = RoomCodingProjectRepository(database.codingProjectDao(), database.codingTaskDao())
            assertEquals("kept message", chatRepository.getMessages(1).single().content)
            assertEquals(1L, memoryRepository.addMemory("User-approved memory"))
            assertEquals("User-approved memory", memoryRepository.findRelevant("memory").single().content)
            val project = codingRepository.createProject("local-device", "Migrated project", "", ProjectType.PYTHON)
            assertEquals(
                project.id,
                codingRepository.findProject(project.id, "local-device")?.id,
            )
        } finally {
            database.close()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "phase-two-migration-test.db"
    }
}
