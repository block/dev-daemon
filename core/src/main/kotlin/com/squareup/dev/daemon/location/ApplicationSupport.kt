package com.squareup.dev.daemon.location

import java.nio.file.Path

class ApplicationSupport(override val directory: Path) : Location {
    companion object : FromLibrary {
        fun UserHome.applicationSupport() =
            ApplicationSupport(
                library.resolve("Application Support"),
            )
    }
}
