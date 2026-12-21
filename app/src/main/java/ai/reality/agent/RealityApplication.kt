package ai.reality.agent

import android.app.Application
import androidx.room.Room
import ai.reality.agent.data.local.RealityDatabase
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.data.repository.RoomChatRepository
import ai.reality.agent.domain.chat.LocalDevelopmentProvider
import ai.reality.agent.domain.chat.SendMessage

class RealityApplication : Application() {
    lateinit var database: RealityDatabase
        private set
    lateinit var chatRepository: RoomChatRepository
        private set
    lateinit var sendMessage: SendMessage
        private set
    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            RealityDatabase::class.java,
            "reality-ai-agent.db",
        ).build()
        chatRepository = RoomChatRepository(database.conversationDao(), database.messageDao())
        sendMessage = SendMessage(chatRepository, LocalDevelopmentProvider())
        settingsRepository = SettingsRepository(applicationContext)
    }
}
