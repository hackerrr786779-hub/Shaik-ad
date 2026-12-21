package ai.reality.agent.data.workspace

import ai.reality.agent.domain.coding.GeneratedProjectFile
import ai.reality.agent.domain.coding.ProjectFileStore
import ai.reality.agent.domain.model.ProjectFileInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FileProjectFileStore(filesDirectory: File) : ProjectFileStore {
    private val projectsRoot = File(filesDirectory, PROJECTS_DIRECTORY).canonicalFile.apply {
        check(exists() || mkdirs()) { "Could not initialize private project storage." }
        check(isDirectory) { "Private project storage is not a directory." }
    }

    override suspend fun listFiles(projectId: String): List<ProjectFileInfo> = withContext(Dispatchers.IO) {
        val root = projectRoot(projectId)
        if (!root.exists()) return@withContext emptyList()
        root.walkTopDown()
            .onEnter { directory ->
                ensureInside(root, directory, allowRoot = true)
                true
            }
            .filter { it.isFile && !(it.name.startsWith('.') && ".tmp-" in it.name) }
            .map { file ->
                ensureInside(root, file)
                ProjectFileInfo(
                    path = file.relativeTo(root).invariantSeparatorsPath,
                    sizeBytes = file.length(),
                    updatedAt = file.lastModified(),
                )
            }
            .sortedBy(ProjectFileInfo::path)
            .toList()
            .also { require(it.size <= MAX_PROJECT_FILES) { "Project contains too many files to display." } }
    }

    override suspend fun readFile(projectId: String, path: String): String = withContext(Dispatchers.IO) {
        val file = resolveFile(projectId, path)
        require(file.isFile) { "Project file does not exist." }
        require(file.length() <= MAX_FILE_BYTES) { "Project file is too large to open in the editor." }
        file.readText(Charsets.UTF_8)
    }

    override suspend fun writeFiles(
        projectId: String,
        files: List<GeneratedProjectFile>,
    ): List<ProjectFileInfo> = withContext(Dispatchers.IO) {
        require(files.isNotEmpty() && files.size <= MAX_PROJECT_FILES) { "Choose between 1 and $MAX_PROJECT_FILES files." }
        val normalizedPaths = files.map { validateRelativePath(it.path) }
        require(normalizedPaths.distinct().size == normalizedPaths.size) { "File paths must be unique." }
        files.forEach { generated ->
            GeneratedFilePolicy.validate(generated.content)
            require(generated.content.toByteArray(Charsets.UTF_8).size <= MAX_FILE_BYTES) {
                "A project file exceeds the $MAX_FILE_BYTES byte limit."
            }
        }
        val incomingPaths = normalizedPaths.toSet()
        val existingFiles = listFiles(projectId)
        val existingBytes = existingFiles
            .filterNot { it.path.replace('/', File.separatorChar) in incomingPaths }
            .sumOf(ProjectFileInfo::sizeBytes)
        val incomingBytes = files.sumOf { it.content.toByteArray(Charsets.UTF_8).size.toLong() }
        require(existingFiles.count { it.path.replace('/', File.separatorChar) !in incomingPaths } + files.size <= MAX_PROJECT_FILES) {
            "A project can contain at most $MAX_PROJECT_FILES files."
        }
        require(existingBytes + incomingBytes <= MAX_PROJECT_BYTES) {
            "Generated files exceed the project size limit."
        }
        files.zip(normalizedPaths).map { (generated, normalizedPath) ->
            val destination = resolveFile(projectId, normalizedPath)
            val parent = destination.parentFile ?: throw IllegalArgumentException("Invalid project file path.")
            if (!parent.exists()) require(parent.mkdirs()) { "Could not create the project folder." }
            ensureInside(projectRoot(projectId), parent, allowRoot = true)
            val temporary = File(parent, ".${destination.name}.tmp-${UUID.randomUUID()}")
            try {
                temporary.writeText(generated.content, Charsets.UTF_8)
                try {
                    Files.move(
                        temporary.toPath(),
                        destination.toPath(),
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                if (temporary.exists()) temporary.delete()
            }
            ProjectFileInfo(
                generated.path,
                destination.length(),
                destination.lastModified(),
            )
        }
    }

    override suspend fun deleteFile(projectId: String, path: String) = withContext(Dispatchers.IO) {
        val target = resolveFile(projectId, path)
        require(target.isFile && target.delete()) { "Could not delete the project file." }
        pruneEmptyParents(projectRoot(projectId), target.parentFile)
    }

    override suspend fun deleteWorkspace(projectId: String) = withContext(Dispatchers.IO) {
        val root = projectRoot(projectId)
        if (!root.exists()) return@withContext
        deleteTreeSafely(root, root)
    }

    override suspend fun exportWorkspace(projectId: String, output: OutputStream) = withContext(Dispatchers.IO) {
        val root = projectRoot(projectId)
        require(root.isDirectory) { "Project workspace does not exist." }
        ZipOutputStream(output).use { zip ->
            var totalBytes = 0L
            listFiles(projectId).forEach { info ->
                val file = resolveFile(projectId, info.path)
                totalBytes += file.length()
                require(totalBytes <= MAX_PROJECT_BYTES) { "Project exceeds the export size limit." }
                zip.putNextEntry(ZipEntry(info.path))
                file.inputStream().use { input -> input.copyTo(zip, bufferSize = COPY_BUFFER_SIZE) }
                zip.closeEntry()
            }
        }
    }

    private fun projectRoot(projectId: String): File {
        require(PROJECT_ID.matches(projectId)) { "Invalid project identifier." }
        val root = File(projectsRoot, projectId).canonicalFile
        ensureInside(projectsRoot, root)
        return root
    }

    private fun resolveFile(projectId: String, path: String): File {
        val normalized = validateRelativePath(path)
        val root = projectRoot(projectId)
        val file = File(root, normalized).canonicalFile
        ensureInside(root, file)
        return file
    }

    private fun validateRelativePath(path: String): String {
        require(path.isNotBlank() && path.length <= MAX_PATH_LENGTH) { "Project file path is invalid." }
        require(!path.startsWith('/') && '\\' !in path && ':' !in path && '\u0000' !in path) {
            "Project file paths must be relative."
        }
        val segments = path.split('/')
        require(segments.all { it.isNotBlank() && it != "." && it != ".." }) { "Project file path is invalid." }
        require(segments.all { segment -> segment.none { it.code < 0x20 || it.code == 0x7f } }) {
            "Project file paths cannot contain control characters."
        }
        require(segments.none {
            it.equals(".git", ignoreCase = true) ||
                it.equals(".gradle", ignoreCase = true) ||
                it.equals("local.properties", ignoreCase = true) ||
                it.startsWith(".env", ignoreCase = true) ||
                it.contains("credential", ignoreCase = true) ||
                it.contains("secret", ignoreCase = true) ||
                it.equals("id_rsa", ignoreCase = true) ||
                it.endsWith(".jks", ignoreCase = true) ||
                it.endsWith(".keystore", ignoreCase = true) ||
                it.endsWith(".pem", ignoreCase = true) ||
                it.endsWith(".p12", ignoreCase = true) ||
                it.endsWith(".pfx", ignoreCase = true) ||
                it.endsWith(".key", ignoreCase = true) ||
                it.equals(".npmrc", ignoreCase = true) ||
                it.equals(".pypirc", ignoreCase = true)
        }) { "Project files cannot contain credentials, build caches, or repository metadata." }
        return segments.joinToString(File.separator)
    }

    private object GeneratedFilePolicy {
        private val secretPatterns = listOf(
            Regex("\\bsk-[A-Za-z0-9_-]{20,}\\b"),
            Regex("\\bgh[pousr]_[A-Za-z0-9]{20,}\\b"),
            Regex("\\bAKIA[0-9A-Z]{16}\\b"),
            Regex("\\bAIza[0-9A-Za-z_-]{35}\\b"),
            Regex("(?i)\\bbearer\\s+[A-Za-z0-9._~+/-]{24,}"),
            Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----"),
            Regex("\\beyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\b"),
        )

        fun validate(content: String) {
            require(secretPatterns.none { it.containsMatchIn(content) }) {
                "A generated file appears to contain a credential or private key and was not saved."
            }
        }
    }

    private fun ensureInside(root: File, file: File, allowRoot: Boolean = false) {
        val base = root.canonicalFile
        val candidate = file.canonicalFile
        require((allowRoot && candidate == base) || candidate.path.startsWith(base.path + File.separator)) {
            "Project file access escaped the private workspace."
        }
    }

    private fun pruneEmptyParents(root: File, start: File?) {
        var current = start?.canonicalFile
        while (current != null && current != root && current.list()?.isEmpty() == true) {
            if (!current.delete()) break
            current = current.parentFile
        }
    }

    private fun deleteTreeSafely(root: File, target: File) {
        ensureInside(root.parentFile ?: root, target)
        if (target.isDirectory) {
            target.listFiles()?.forEach { child ->
                ensureInside(root, child)
                deleteTreeSafely(root, child)
            }
        }
        require(target.delete()) { "Could not remove the private project workspace." }
    }

    private companion object {
        val PROJECT_ID = Regex("[0-9a-fA-F-]{36}")
        const val PROJECTS_DIRECTORY = "coding-projects"
        const val MAX_PATH_LENGTH = 240
        const val MAX_PROJECT_FILES = 100
        const val MAX_FILE_BYTES = 131_072L
        const val MAX_PROJECT_BYTES = 2_097_152L
        const val COPY_BUFFER_SIZE = 8_192
    }
}
