package com.squareup.dev.daemon.location

import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists

interface Location {
    val directory: Path

    fun resolve(
        other: String,
        vararg others: String,
    ): Path = directory.resolve(other, *others)

    fun exists(): Boolean = directory.exists()

    fun create(): Path = directory.createDirectories()
}
