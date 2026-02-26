package com.squareup.dev.daemon.util

import org.slf4j.Logger
import java.nio.file.FileSystem
import java.nio.file.Path

interface Distribution {
    /** Find a catalog, which is stored in the dist root, at dist/[name]. */
    fun findCatalog(name: String): Path
}

fun createDistribution(
    fs: FileSystem,
    logger: Logger,
): Distribution {
    return if (System.getenv("IS_DEBUG_MODE") == "true") {
        logger.info("🛠 Using DevelopmentDistribution")
        DevelopmentDistribution.of(fs)
    } else {
        logger.info("🚀 Using RealDistribution")
        RealDistribution.of()
    }
}
