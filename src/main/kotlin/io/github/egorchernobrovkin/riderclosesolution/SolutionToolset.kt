package io.github.egorchernobrovkin.riderclosesolution

import com.intellij.mcpserver.McpExpectedError
import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.project.ex.ProjectManagerEx
import com.jetbrains.rider.projectView.solutionDirectoryPath
import com.jetbrains.rider.projectView.solutionPath
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.nio.file.Path
import kotlin.io.path.exists

@Suppress("FunctionName")
class SolutionToolset : McpToolset {
    @McpTool(name = "list_open_solutions")
    @McpDescription(description = "Lists the solutions open in this IDE, one per line. Also pass rootFolder: the folder of any open solution.")
    suspend fun list_open_solutions(): String =
        openProjects().joinToString("\n", transform = ::describe).ifEmpty { "No solutions are open." }

    @McpTool(name = "close_solution")
    @McpDescription(
        description = "Closes every open solution whose solution file or folder is the given path or lies under it. " +
            "Other solutions stay open and the IDE keeps running. " +
            "Also pass rootFolder: the folder of any open solution, such as the one being closed.",
    )
    suspend fun close_solution(
        @McpDescription(description = "Absolute path of a solution file, or of a folder that contains one, such as a git worktree.")
        path: String,
        @McpDescription(description = "When true, only report which solutions would close.")
        dryRun: Boolean = false,
    ): String {
        val target = normalize(path)
        val open = openProjects()
        val matches = open.filter { project -> locations(project).any { it.startsWith(target) } }
        if (matches.isEmpty()) {
            val listing = open.joinToString("\n", transform = ::describe).ifEmpty { "none" }
            throw McpExpectedError("No open solution is at or under $target. Open solutions:\n$listing")
        }
        if (dryRun) return matches.joinToString("\n", prefix = "Would close:\n", transform = ::describe)

        val manager = ProjectManagerEx.getInstanceEx()
        return matches.map { project ->
            val description = describe(project)
            // The calling MCP session may be bound to the project being closed, which cancels this coroutine.
            val closed = withContext(NonCancellable) { manager.forceCloseProjectAsync(project, true) }
            (if (closed) "Closed: " else "Not closed: ") + description
        }.joinToString("\n")
    }
}

private fun openProjects(): List<Project> =
    ProjectManager.getInstance().openProjects.filter { !it.isDisposed && !it.isDefault }

private fun solutionFile(project: Project): String? =
    runCatching { project.solutionPath }.getOrNull()?.takeIf { it.isNotBlank() }

private fun locations(project: Project): List<Path> =
    listOfNotNull(
        solutionFile(project),
        runCatching { project.solutionDirectoryPath }.getOrNull()?.toString(),
        project.presentableUrl,
        project.basePath,
    ).map(::normalize).distinct()

private fun describe(project: Project): String =
    "${project.name}: ${solutionFile(project) ?: project.basePath ?: "(no path)"}"

private fun normalize(path: String): Path {
    val absolute = Path.of(path).toAbsolutePath().normalize()
    return if (absolute.exists()) absolute.toRealPath() else absolute
}
