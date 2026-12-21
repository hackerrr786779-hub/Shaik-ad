package ai.reality.agent.data.workspace

import ai.reality.agent.domain.coding.GeneratedProjectFile
import ai.reality.agent.domain.model.ProjectType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

class ProjectWorkspaceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun writesReadsUpdatesListsAndDeletesFilesInsideProjectWorkspace() = runBlocking {
        val store = FileProjectFileStore(temporaryFolder.root)
        val projectId = UUID.randomUUID().toString()

        store.writeFiles(projectId, listOf(GeneratedProjectFile("src/main.py", "print('first')")))
        assertEquals("print('first')", store.readFile(projectId, "src/main.py"))
        store.writeFiles(projectId, listOf(GeneratedProjectFile("src/main.py", "print('updated')")))
        assertEquals("print('updated')", store.readFile(projectId, "src/main.py"))
        assertEquals(listOf("src/main.py"), store.listFiles(projectId).map { it.path })
        store.deleteFile(projectId, "src/main.py")
        assertTrue(store.listFiles(projectId).isEmpty())
    }

    @Test
    fun rejectsTraversalSecretsAndOversizedProjectsWithoutWriting() = runBlocking {
        val store = FileProjectFileStore(temporaryFolder.root)
        val projectId = UUID.randomUUID().toString()

        assertTrue(runCatching { store.writeFiles(projectId, listOf(GeneratedProjectFile("../escape.py", "bad"))) }.isFailure)
        assertTrue(runCatching { store.writeFiles(projectId, listOf(GeneratedProjectFile(".env", "secret"))) }.isFailure)
        assertTrue(
            runCatching {
                val fakeToken = "ghp_" + "a".repeat(32)
                store.writeFiles(projectId, listOf(GeneratedProjectFile("src/config.py", "token = '$fakeToken'")))
            }.isFailure,
        )
        assertTrue(
            runCatching {
                store.writeFiles(projectId, listOf(GeneratedProjectFile("large.py", "x".repeat(140_000))))
            }.isFailure,
        )
        assertTrue(store.listFiles(projectId).isEmpty())
    }

    @Test
    fun enforcesCumulativeProjectQuotaBeforeWritingTheBatch() = runBlocking {
        val store = FileProjectFileStore(temporaryFolder.root)
        val projectId = UUID.randomUUID().toString()
        val files = (1..21).map { index ->
            GeneratedProjectFile("src/file$index.txt", "a".repeat(100_000))
        }

        assertTrue(runCatching { store.writeFiles(projectId, files) }.isFailure)
        assertTrue(store.listFiles(projectId).isEmpty())
    }

    @Test
    fun exportsProjectAsZipWithRelativePathsAndSourceContents() = runBlocking {
        val store = FileProjectFileStore(temporaryFolder.root)
        val projectId = UUID.randomUUID().toString()
        store.writeFiles(
            projectId,
            listOf(
                GeneratedProjectFile("src/main.py", "print('hello')"),
                GeneratedProjectFile("README.md", "Project notes"),
            ),
        )
        val output = ByteArrayOutputStream()

        store.exportWorkspace(projectId, output)

        val entries = ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            buildMap {
                while (true) {
                    val entry = zip.nextEntry ?: break
                    put(entry.name, zip.readBytes().toString(Charsets.UTF_8))
                }
            }
        }
        assertEquals("print('hello')", entries["src/main.py"])
        assertEquals("Project notes", entries["README.md"])
    }

    @Test
    fun providesRealStarterSourceForEverySupportedProjectType() {
        ProjectType.entries.forEach { type ->
            val files = StarterTemplateCatalog.filesFor(type)
            assertTrue("${type.name} should have starter source files", files.isNotEmpty())
            assertTrue("${type.name} should include source code", files.any { isSource(it.path) })
            assertEquals(files.size, files.map { it.path }.distinct().size)
        }
        assertTrue(StarterTemplateCatalog.filesFor(ProjectType.GAME_2D).any { it.path == "game.js" })
        assertTrue(StarterTemplateCatalog.filesFor(ProjectType.ANDROID_APP).any { it.path.endsWith("MainActivity.kt") })
    }

    private fun isSource(path: String): Boolean =
        path.substringAfterLast('.', "").lowercase() in setOf("kt", "java", "py", "js", "html")
}
