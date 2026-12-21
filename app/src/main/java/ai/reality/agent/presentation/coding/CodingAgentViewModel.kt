package ai.reality.agent.presentation.coding

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.reality.agent.domain.coding.CodingAgentService
import ai.reality.agent.domain.coding.CodingProjectRepository
import ai.reality.agent.domain.coding.CodingTaskRepository
import ai.reality.agent.domain.coding.ProjectFileStore
import ai.reality.agent.domain.coding.UserScope
import ai.reality.agent.domain.model.BuildReport
import ai.reality.agent.domain.model.CodingProject
import ai.reality.agent.domain.model.CodingTask
import ai.reality.agent.domain.model.ProjectFileInfo
import ai.reality.agent.domain.model.ProjectType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class CodingAgentUiState(
    val projects: List<CodingProject> = emptyList(),
    val selectedProject: CodingProject? = null,
    val files: List<ProjectFileInfo> = emptyList(),
    val tasks: List<CodingTask> = emptyList(),
    val selectedFile: ProjectFileInfo? = null,
    val fileContent: String = "",
    val isEditingFile: Boolean = false,
    val isWorking: Boolean = false,
    val buildReport: BuildReport? = null,
    val error: String? = null,
    val message: String? = null,
)

class CodingAgentViewModel(
    private val context: Context,
    private val service: CodingAgentService,
    private val projectsRepository: CodingProjectRepository,
    private val tasksRepository: CodingTaskRepository,
    private val fileStore: ProjectFileStore,
    private val userScope: UserScope,
) : ViewModel() {
    private val _state = MutableStateFlow(CodingAgentUiState())
    val state: StateFlow<CodingAgentUiState> = _state.asStateFlow()
    private var projectJob: Job? = null
    private var taskJob: Job? = null
    private var taskRunJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                service.markInterruptedTasks()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "Could not recover interrupted project tasks.")
            }
            projectsRepository.observeProjects(userScope.currentUserId())
                .catch { _state.value = _state.value.copy(error = "Could not load local projects.") }
                .collect { projects ->
                    _state.value = _state.value.copy(projects = projects)
                    if (_state.value.selectedProject?.let { selected -> projects.none { it.id == selected.id } } == true) {
                        _state.value = _state.value.copy(selectedProject = null, files = emptyList(), tasks = emptyList())
                    }
                }
        }
    }

    fun createProject(name: String, description: String, type: ProjectType) {
        viewModelScope.launch {
            try {
                val project = service.createProject(name, description, type)
                openProject(project)
                _state.value = _state.value.copy(
                    error = null,
                    message = "Project and ${type.label.lowercase()} starter files created.",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Could not create this project.")
            }
        }
    }

    fun selectProject(projectId: String) {
        viewModelScope.launch {
            val project = _state.value.projects.firstOrNull { it.id == projectId } ?: try {
                    projectsRepository.findProject(projectId, userScope.currentUserId())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (exception: Exception) {
                    _state.value = _state.value.copy(error = exception.message ?: "Could not load this project.")
                    return@launch
                }
            if (project == null) {
                _state.value = _state.value.copy(error = "Project was not found in this local user workspace.")
                return@launch
            }
            openProject(project)
        }
    }

    private fun openProject(project: CodingProject) {
        projectJob?.cancel()
        taskJob?.cancel()
        _state.value = _state.value.copy(
            selectedProject = project,
            files = emptyList(),
            tasks = emptyList(),
            selectedFile = null,
            buildReport = null,
            error = null,
            message = null,
        )
        projectJob = viewModelScope.launch {
            try {
                val entries = fileStore.listFiles(project.id)
                _state.value = _state.value.copy(files = entries)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "Could not read the project workspace.")
            }
        }
        taskJob = viewModelScope.launch {
            tasksRepository.observeTasks(project.id, userScope.currentUserId())
                .catch { _state.value = _state.value.copy(error = "Could not load project task history.") }
                .collect { tasks -> _state.value = _state.value.copy(tasks = tasks) }
        }
    }

    fun showProjects() {
        taskJob?.cancel()
        projectJob?.cancel()
        _state.value = _state.value.copy(
            selectedProject = null,
            files = emptyList(),
            tasks = emptyList(),
            selectedFile = null,
            error = null,
            message = null,
        )
    }

    fun deleteProject() {
        val project = _state.value.selectedProject ?: return
        if (_state.value.isWorking) return
        viewModelScope.launch {
            try {
                service.deleteProject(project.id)
                showProjects()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Could not delete the project.")
            }
        }
    }

    fun runTask(request: String, resumeTaskId: String? = null) {
        val project = _state.value.selectedProject ?: return
        if (_state.value.isWorking) return
        _state.value = _state.value.copy(isWorking = true, error = null, message = null)
        taskRunJob = viewModelScope.launch {
            try {
                val task = service.runTask(project.id, request, resumeTaskId)
                _state.value = _state.value.copy(
                    error = task.error,
                    message = task.result,
                    selectedFile = null,
                )
                refreshFiles(project.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "The coding task could not be completed.")
            } finally {
                _state.value = _state.value.copy(isWorking = false)
            }
        }
    }

    fun cancelTask() {
        taskRunJob?.cancel()
    }

    fun runBuildAndTests() {
        val project = _state.value.selectedProject ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(buildReport = BuildReport(
                status = ai.reality.agent.domain.model.BuildStatus.QUEUED,
                message = "Checking for an isolated build worker…",
            ))
            try {
                _state.value = _state.value.copy(buildReport = service.buildAndTest(project.id))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Build worker request failed.")
            }
        }
    }

    fun openFile(file: ProjectFileInfo) {
        val project = _state.value.selectedProject ?: return
        viewModelScope.launch {
            try {
                val content = fileStore.readFile(project.id, file.path)
                _state.value = _state.value.copy(selectedFile = file, fileContent = content, isEditingFile = false, error = null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Could not open this project file.")
            }
        }
    }

    fun editFileContent(content: String) {
        _state.value = _state.value.copy(fileContent = content)
    }

    fun setEditingFile(editing: Boolean) {
        _state.value = _state.value.copy(isEditingFile = editing)
    }

    fun saveFile() {
        val project = _state.value.selectedProject ?: return
        val file = _state.value.selectedFile ?: return
        val content = _state.value.fileContent
        viewModelScope.launch {
            try {
                fileStore.writeFiles(project.id, listOf(ai.reality.agent.domain.coding.GeneratedProjectFile(file.path, content)))
                _state.value = _state.value.copy(isEditingFile = false, message = "Saved ${file.path}.", error = null)
                refreshFiles(project.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Could not save this project file.")
            }
        }
    }

    fun deleteFile(file: ProjectFileInfo) {
        val project = _state.value.selectedProject ?: return
        viewModelScope.launch {
            try {
                fileStore.deleteFile(project.id, file.path)
                _state.value = _state.value.copy(selectedFile = null, message = "Deleted ${file.path}.", error = null)
                refreshFiles(project.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Could not delete this project file.")
            }
        }
    }

    fun exportProject(uri: Uri) {
        val project = _state.value.selectedProject ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Android could not open the selected export destination.")
                output.use { service.export(project.id, it) }
                _state.value = _state.value.copy(error = null, message = "Project exported as a ZIP archive.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _state.value = _state.value.copy(error = exception.message ?: "Could not export this project.")
            }
        }
    }

    fun dismissFile() {
        _state.value = _state.value.copy(selectedFile = null, isEditingFile = false)
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    private suspend fun refreshFiles(projectId: String) {
        try {
            _state.value = _state.value.copy(files = fileStore.listFiles(projectId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _state.value = _state.value.copy(error = "The task finished, but the file list could not be refreshed.")
        }
    }
}
