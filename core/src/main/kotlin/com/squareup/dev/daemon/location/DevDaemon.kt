package com.squareup.dev.daemon.location

import com.squareup.dev.daemon.location.ApplicationSupport.Companion.applicationSupport
import java.nio.file.Path

class DevDaemon(override val directory: Path) : Location {
    companion object {
        fun UserHome.toDevDaemon(): DevDaemon = DevDaemon(applicationSupport().resolve("Square", "dev-daemon"))
    }
}
