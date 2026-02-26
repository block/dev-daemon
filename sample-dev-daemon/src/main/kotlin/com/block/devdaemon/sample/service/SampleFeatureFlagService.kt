package com.block.devdaemon.sample.service

import com.squareup.dev.daemon.catalog.DaemonJob
import com.squareup.dev.daemon.service.FeatureFlagService
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.extension
import kotlin.io.path.readText

/**
 * A sample [FeatureFlagService] that reads [DaemonJob] definitions
 * from JSON files in the `sample-dev-daemon/sample-configs/` directory.
 */
class SampleFeatureFlagService : FeatureFlagService {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    private val configDir: Path = Paths.get("sample-dev-daemon/sample-configs")

    private val jobs: List<DaemonJob> by lazy { loadJobs() }

    private val listeners = mutableListOf<(DaemonJob) -> Unit>()

    private fun loadJobs(): List<DaemonJob> {
        if (!Files.exists(configDir)) return emptyList()

        return Files.list(configDir)
            .toList()
            .filter { it.extension == "json" }
            .mapNotNull { path ->
                runCatching {
                    json.decodeFromString<DaemonJob>(path.readText())
                }.getOrNull()
            }
    }

    override fun getAllFeatureFlags(): List<DaemonJob> = jobs

    override fun getFeatureFlag(key: String): DaemonJob = jobs.first { it.id == key }

    override fun registerFeatureFlagChangeListener(onJobChanged: (DaemonJob) -> Unit) {
        listeners.add(onJobChanged)
    }
}
