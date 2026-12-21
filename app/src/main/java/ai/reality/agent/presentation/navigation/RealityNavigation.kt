package ai.reality.agent.presentation.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ai.reality.agent.RealityApplication
import ai.reality.agent.presentation.chat.ChatScreen
import ai.reality.agent.presentation.chat.ChatViewModel
import ai.reality.agent.presentation.chat.ChatViewModelFactory
import ai.reality.agent.presentation.dashboard.DashboardScreen
import ai.reality.agent.presentation.memory.MemoryScreen
import ai.reality.agent.presentation.memory.MemoryViewModel
import ai.reality.agent.presentation.memory.MemoryViewModelFactory
import ai.reality.agent.presentation.settings.SettingsScreen
import ai.reality.agent.presentation.shared.PlannedFeatureScreen

@Composable
fun RealityNavigation(application: RealityApplication) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "dashboard") {
        composable("dashboard") {
            DashboardScreen(
                onOpenChat = { navController.navigate("chat") },
                onOpenMemory = { navController.navigate("memory") },
                onOpenSettings = { navController.navigate("settings") },
                onOpenPlannedFeature = { navController.navigate("planned/${Uri.encode(it)}") },
            )
        }
        composable("chat") {
            val chatViewModel: ChatViewModel = viewModel(
                factory = ChatViewModelFactory(application.chatRepository, application.sendMessage),
            )
            ChatScreen(
                viewModel = chatViewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable("memory") {
            val memoryViewModel: MemoryViewModel = viewModel(
                factory = MemoryViewModelFactory(application.chatRepository),
            )
            MemoryScreen(
                viewModel = memoryViewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable("settings") {
            SettingsScreen(
                settings = application.settingsRepository,
                onBack = { navController.popBackStack() },
                onClearConversations = {
                    application.chatRepository.clearAllMessages()
                },
            )
        }
        composable(
            route = "planned/{feature}",
            arguments = listOf(navArgument("feature") { type = NavType.StringType }),
        ) { entry ->
            PlannedFeatureScreen(
                feature = entry.arguments?.getString("feature") ?: "Feature",
                onBack = { navController.popBackStack() },
            )
        }
    }
}
