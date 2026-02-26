package com.squareup.dev.daemon.util

import org.slf4j.Logger
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

interface GradleManager {
    fun getPid(rootProject: File): String?

    fun killPid(pid: String)

    companion object {
        fun create(
            logger: Logger,
            devDaemonProcessBuilder: DevDaemonProcessBuilder,
        ): GradleManager = DefaultGradleManager(logger, devDaemonProcessBuilder)
    }
}

class DefaultGradleManager(
    private val logger: Logger,
    private val devDaemonProcessBuilder: DevDaemonProcessBuilder,
) : GradleManager {
    /**
     * This function runs `<gradle> --status` and extracts the PID of active single-use Gradle daemon.
     * @return A PID as string.
     */
    override fun getPid(rootProject: File): String? {
        val gradlePath = if (rootProject.resolve("bin/gradle").exists()) "./bin/gradle" else "./gradlew"
        val command = listOf(gradlePath, "--status")
        val psProcessBuilder = devDaemonProcessBuilder.buildProcess(rootProject, command)
        val psProcess = psProcessBuilder.start()

        BufferedReader(InputStreamReader(psProcess.inputStream)).use { reader ->
            val lines = reader.readLines()
            for (line in lines) {
                if (line.contains("STOPREQUESTED")) {
                    logger.info("Found background build's gradle daemon process: $line")

                    val index = line.indexOf("STOPREQUESTED")

                    val result =
                        if (index != -1) {
                            val pid = line.substring(0, index).trim()
                            logger.info("Extracted gradle daemon PID: $pid")
                            pid
                        } else {
                            logger.info("The keyword 'STOPREQUESTED' was not found in the string.")
                            null
                        }
                    return result
                }
            }
        }
        return null
    }

    /**
     * This function stops the Gradle daemon with the specified PID by sending a termination signal.
     * @param pid The PID of the Gradle daemon to be stopped.
     */
    override fun killPid(pid: String) {
        try {
            // Use the 'kill' command to terminate the process
            val processBuilder = ProcessBuilder("kill", pid)
            val process = processBuilder.start()
            process.waitFor() // Wait for the command to complete

            if (process.exitValue() == 0) {
                logger.info("Successfully killed gradle daemon with PID: $pid")
            } else {
                logger.info("Failed to kill gradle daemon with PID: $pid")
            }
        } catch (e: Exception) {
            logger.error("Failed to kill gradle daemon with PID: $pid", e)
        }
    }
}
