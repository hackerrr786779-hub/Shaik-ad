package ai.reality.agent.domain.model

enum class ProjectType(val label: String, val stack: String) {
    ANDROID_APP("Android application", "Kotlin, Android Gradle Plugin, Jetpack Compose"),
    KOTLIN("Kotlin project", "Kotlin/JVM and Gradle"),
    JAVA("Java project", "Java and Gradle"),
    WEB_APP("Web application", "HTML, CSS, JavaScript"),
    HTML_CSS_JS("HTML/CSS/JavaScript", "Static browser application"),
    PYTHON("Python project", "Python 3 and unittest"),
    GAME_2D("Simple 2D game", "HTML Canvas and JavaScript"),
    GENERAL("General programming", "Python fallback starter; AI may recommend another stack"),
}

data class CodingProject(
    val id: String,
    val ownerId: String,
    val name: String,
    val description: String,
    val type: ProjectType,
    val createdAt: Long,
    val updatedAt: Long,
)

data class ProjectFileInfo(
    val path: String,
    val sizeBytes: Long,
    val updatedAt: Long,
)

enum class CodingTaskStatus {
    PENDING,
    PLANNING,
    WRITING_FILES,
    REVIEWING,
    WAITING_FOR_INPUT,
    COMPLETED,
    FAILED,
    CANCELLED,
    INTERRUPTED,
}

data class CodingTask(
    val id: String,
    val projectId: String,
    val ownerId: String,
    val request: String,
    val status: CodingTaskStatus,
    val plan: String,
    val result: String?,
    val error: String?,
    val filesWritten: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class BuildStatus {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    UNAVAILABLE,
}

data class BuildReport(
    val status: BuildStatus,
    val message: String,
    val logs: String = "",
    val testSummary: String? = null,
)
