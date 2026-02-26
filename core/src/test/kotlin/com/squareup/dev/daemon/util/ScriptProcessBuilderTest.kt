package com.squareup.dev.daemon.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files

class ScriptProcessBuilderTest {
    @TempDir
    lateinit var tempDir: File

    private val subject: DevDaemonProcessBuilder = DevDaemonProcessBuilder.create()

    @Test
    fun `verify returns process builder on valid script file`() {
        val scriptFile = Files.createFile(tempDir.toPath().resolve("validScript.sh")).toFile()
        scriptFile.setExecutable(true)

        val processBuilder = subject.buildProcess(tempDir, listOf("./validScript.sh"))

        assertEquals("./validScript.sh", processBuilder.command()[0])
    }
}
