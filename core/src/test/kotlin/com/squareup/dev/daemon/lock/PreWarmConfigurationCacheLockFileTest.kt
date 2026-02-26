package com.squareup.dev.daemon.lock

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText

class PreWarmConfigurationCacheLockFileTest {
    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `verify lock file existence check`() {
        val lockFile = GenericLockFile(tempDir, "dev-daemon-test")

        assertFalse(lockFile.exists())

        lockFile.write("Test content")
        assertTrue(lockFile.exists())
    }

    @Test
    fun `verify reading from lock file`() {
        val lockFile = GenericLockFile(tempDir, "dev-daemon-test")
        val content = "Hello, Lock File!"

        lockFile.write(content)

        val readContent = lockFile.read()
        assertEquals(content, readContent)
    }

    @Test
    fun `verify reading from non-existent lock file returns null`() {
        val lockFile = GenericLockFile(tempDir, "dev-daemon-test")

        assertNull(lockFile.read())
    }

    @Test
    fun `verify writing to lock file`() {
        val lockFile = GenericLockFile(tempDir, "dev-daemon-test")
        val content = "Content to write"

        lockFile.write(content)

        val writtenContent = tempDir.resolve("dev-daemon-test.lock").readText()
        assertEquals(content, writtenContent)
    }

    @Test
    fun `verify lock file delete operation`() {
        val lockFile = GenericLockFile(tempDir, "dev-daemon-test")

        lockFile.write("To be deleted")

        assertTrue(lockFile.exists())

        lockFile.deleteIfExists()

        assertFalse(lockFile.exists())
    }

    @Test
    fun `verify deleting non-existent lock file does not throw`() {
        val lockFile = GenericLockFile(tempDir, "dev-daemon-test")

        assertDoesNotThrow {
            lockFile.deleteIfExists()
        }
    }
}
