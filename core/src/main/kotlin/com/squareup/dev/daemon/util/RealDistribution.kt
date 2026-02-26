package com.squareup.dev.daemon.util

import java.io.FileNotFoundException
import java.nio.file.Path

/**
 * [Distribution] used in production mode. Loads job catalogs from the packaged resources (in the JAR).
 */
internal class RealDistribution : Distribution {
    override fun findCatalog(name: String): Path {
        val resourcePath = "/dist/$name"
        val resourceUrl =
            javaClass.getResource(resourcePath)
                ?: throw FileNotFoundException("Could not find resource: $resourcePath")

        // Copy the stream to a temp file
        return resourceUrl.openStream().use { input ->
            val tempFile = kotlin.io.path.createTempFile(name, ".json")
            tempFile.toFile().outputStream().use { output ->
                input.copyTo(output)
            }
            tempFile
        }
    }

    companion object {
        fun of(): Distribution = RealDistribution()
    }
}
