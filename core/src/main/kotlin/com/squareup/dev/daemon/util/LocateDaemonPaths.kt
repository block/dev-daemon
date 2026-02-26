package com.squareup.dev.daemon.util

import com.squareup.dev.daemon.location.Location
import java.nio.file.Path

class LocateDaemonPaths(
    private val isDebug: Boolean = System.getenv("IS_DEBUG_MODE") == "true",
    private val daemonDirectory: Location,
) {
    fun findScriptsDirectory(): Path {
        return if (isDebug) {
            // Dev mode -> ~/Development
            Path.of(System.getProperty("user.home")).resolve("Development")
        } else {
            // Prod mode -> deployed daemon directory
            daemonDirectory.directory
        }
    }
}
