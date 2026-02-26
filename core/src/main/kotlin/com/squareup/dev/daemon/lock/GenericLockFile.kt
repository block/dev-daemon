package com.squareup.dev.daemon.lock

import java.io.IOException
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.io.path.createDirectories
import kotlin.io.path.createFile
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/**
 * Generic Lock File Implementation that handles different [JobId] lock files
 */
class GenericLockFile(
    override val directory: Path,
    jobId: String,
) : LockFile {
    private val lockFile: Path = directory.resolve("$jobId.lock")

    override fun exists(): Boolean = lockFile.exists()

    override fun read(): String? {
        return try {
            lockFile.readText()
        } catch (e: IOException) {
            null
        }
    }

    override fun write(content: String): Path {
        return try {
            if (!directory.exists()) directory.createDirectories()
            val file =
                if (!exists()) {
                    lockFile.createFile()
                } else {
                    lockFile
                }

            file.writeText(
                text = content,
                options = arrayOf(StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING),
            )
            file
        } catch (e: IOException) {
            throw IllegalStateException("Failed to write to the lock file at $lockFile", e)
        }
    }

    override fun deleteIfExists(): Boolean {
        return try {
            lockFile.deleteIfExists()
        } catch (e: IOException) {
            throw IllegalStateException("Failed to delete the lock file at $lockFile", e)
        }
    }
}
