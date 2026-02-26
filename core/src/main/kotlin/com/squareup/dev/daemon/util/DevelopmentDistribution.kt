package com.squareup.dev.daemon.util

import com.squareup.dev.daemon.location.resolve
import java.io.FileNotFoundException
import java.nio.file.FileSystem
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.name

/**
 * [Distribution] for development environment. This way we can validate our jobs in dev mode without having
 * to publish a new version of the daemon.
 */
internal class DevelopmentDistribution private constructor(fs: FileSystem) : Distribution {
    private val pwd = fs.getPath(".").toAbsolutePath().normalize()
    private val distPath = "/binary"

    override fun findCatalog(name: String): Path = find(name)

    private fun find(
        root: String,
        vararg others: String = emptyArray(),
    ): Path {
        pwd.resolve(distPath, root, *others).also {
            if (it.exists()) return it
        }

        // Fallback
        val filename = if (others.isNotEmpty()) others.last() else root
        return Files.walk(pwd).filter {
            it.name == filename
        }.findFirst().orElseThrow {
            FileNotFoundException("Cannot find $filename")
        }
    }

    companion object {
        fun of(fs: FileSystem): Distribution = DevelopmentDistribution(fs)
    }
}
