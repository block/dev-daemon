
package com.squareup.dev.daemon.service

import org.slf4j.Logger
import java.io.File

interface GitProjectService {
    fun getWorkingDirectoryFromExecuteIn(executeIn: String): String?

    companion object {
        fun create(logger: Logger): DefaultGitProjectService = DefaultGitProjectService(logger = logger)
    }
}

class DefaultGitProjectService(private val logger: Logger) : GitProjectService {
    private var gitUrlToWorkingDirectoryMap: MutableMap<String, String> = mutableMapOf()

    override fun getWorkingDirectoryFromExecuteIn(executeIn: String): String? {
        if (!executeIn.contains(".git")) {
            return executeIn
        }
        if (!gitUrlToWorkingDirectoryMap.containsKey(executeIn)) {
            addWorkingDirectoryToCatalog(executeIn)
        }
        return gitUrlToWorkingDirectoryMap[executeIn]
    }

    private fun addWorkingDirectoryToCatalog(gitUrl: String) {
        val homeDir = File(System.getProperty("user.home"))
        homeDir.walkTopDown()
            .maxDepth(3)
            .filter { File(it, ".git").isDirectory }
            .forEach { repoDir ->
                val url =
                    ProcessBuilder("git", "config", "--get", "remote.origin.url")
                        .directory(repoDir)
                        .redirectErrorStream(true)
                        .start()
                        .inputStream
                        .bufferedReader()
                        .readText()
                        .trim()
                if (url.isNotEmpty() && gitUrl == url) {
                    gitUrlToWorkingDirectoryMap[url] = repoDir.absolutePath
                }
            }

        logger.info(
            "Working Directory Added : $gitUrl -> ${gitUrlToWorkingDirectoryMap[gitUrl]}",
        )
    }
}
