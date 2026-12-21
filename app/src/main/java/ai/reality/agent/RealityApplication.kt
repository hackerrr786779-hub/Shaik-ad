package ai.reality.agent

import android.app.Application
import androidx.room.Room
import ai.reality.agent.data.provider.ConfigurableAiProvider
import ai.reality.agent.data.local.RealityDatabase
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.data.preferences.SecureApiKeyStore
import ai.reality.agent.data.repository.RoomChatRepository
import ai.reality.agent.domain.chat.SendMessage
import ai.reality.agent.data.local.RealityDatabase.Companion.MIGRATION_1_2
import ai.reality.agent.data.local.RealityDatabase.Companion.MIGRATION_2_3
import ai.reality.agent.data.repository.RoomCodingProjectRepository
import ai.reality.agent.data.workspace.FileProjectFileStore
import ai.reality.agent.data.workspace.StarterTemplateCatalog
import ai.reality.agent.data.repository.RoomMemoryRepository
import ai.reality.agent.data.repository.RoomTaskRepository
import ai.reality.agent.domain.task.TaskEngine
import ai.reality.agent.actions.AndroidActionRegistry
import ai.reality.agent.actions.AndroidTaskExecutor
import ai.reality.agent.domain.coding.CodingAgentService
import ai.reality.agent.domain.coding.CodingToolRegistry
import ai.reality.agent.domain.coding.LocalDeviceUserScope
import ai.reality.agent.domain.coding.UnavailableCodingBuildWorker

class RealityApplication : Application() {
    lateinit var database: RealityDatabase
        private set
    lateinit var chatRepository: RoomChatRepository
        private set
    lateinit var sendMessage: SendMessage
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var secureApiKeyStore: SecureApiKeyStore
        private set
    lateinit var memoryRepository: RoomMemoryRepository
        private set
    lateinit var taskEngine: TaskEngine
        private set
    lateinit var codingRepository: RoomCodingProjectRepository
        private set
    lateinit var projectFileStore: FileProjectFileStore
        private set
    lateinit var codingAgentService: CodingAgentService
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            RealityDatabase::class.java,
            "reality-ai-agent.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
        chatRepository = RoomChatRepository(database.conversationDao(), database.messageDao())
        memoryRepository = RoomMemoryRepository(database.memoryDao())
        settingsRepository = SettingsRepository(applicationContext)
        secureApiKeyStore = SecureApiKeyStore(applicationContext)
        sendMessage = SendMessage(
            chatRepository,
            memoryRepository,
            ConfigurableAiProvider(settingsRepository, secureApiKeyStore),
        )
        codingRepository = RoomCodingProjectRepository(database.codingProjectDao(), database.codingTaskDao())
        projectFileStore = FileProjectFileStore(filesDir)
        codingAgentService = CodingAgentService(
            projects = codingRepository,
            tasks = codingRepository,
            files = projectFileStore,
            starterProvider = StarterTemplateCatalog,
            provider = ConfigurableAiProvider(settingsRepository, secureApiKeyStore),
            tools = CodingToolRegistry(projectFileStore),
            buildWorker = UnavailableCodingBuildWorker(),
            userScope = LocalDeviceUserScope,
        )
        taskEngine = TaskEngine(
            RoomTaskRepository(database.taskDao()),
            AndroidActionRegistry(applicationContext),
            AndroidTaskExecutor(applicationContext),
        )
    }
}
