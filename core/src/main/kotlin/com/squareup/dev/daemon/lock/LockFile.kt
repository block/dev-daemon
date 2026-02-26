package com.squareup.dev.daemon.lock

import com.squareup.dev.daemon.location.Location
import java.nio.file.Path

/**
 * A [LockFile] is a file that is created while a job is running to hold a lock on it. This file
 * offers a job-id that can be extracted in the event of a termination.
 */
interface LockFile : Location {
    /**
     * Read contents of lock file
     */
    fun read(): String?

    /**
     * Write content to a lock file
     */
    fun write(content: String): Path

    /**
     * Delete lock file if it exists
     */
    fun deleteIfExists(): Boolean
}
