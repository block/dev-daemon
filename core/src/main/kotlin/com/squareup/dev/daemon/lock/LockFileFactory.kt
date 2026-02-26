package com.squareup.dev.daemon.lock

import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

interface LockFileFactory {
    fun find(jobId: String): LockFile

    companion object {
        fun create(directory: Path): LockFileFactory = DefaultLockFileFactory(directory)
    }
}

internal class DefaultLockFileFactory(
    private val directory: Path,
) : LockFileFactory {
    private val lockFiles: ConcurrentHashMap<String, LockFile> = ConcurrentHashMap()

    override fun find(jobId: String): LockFile {
        return lockFiles.computeIfAbsent(jobId) {
            GenericLockFile(directory, jobId)
        }
    }
}
