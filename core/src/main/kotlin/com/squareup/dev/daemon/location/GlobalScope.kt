package com.squareup.dev.daemon.location

import java.nio.file.FileSystems
import java.nio.file.Path

data class GlobalScope(override val directory: Path, val user: String) : Location {
    val userHome by lazy {
        UserHome(resolve("Users", user))
    }

    companion object {
        fun fromEnv(): GlobalScope {
            return GlobalScope(
                directory = FileSystems.getDefault().getPath("/"),
                user = System.getenv("USER"),
            )
        }
    }
}
