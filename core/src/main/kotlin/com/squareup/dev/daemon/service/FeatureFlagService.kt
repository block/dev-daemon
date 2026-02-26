package com.squareup.dev.daemon.service

import com.squareup.dev.daemon.catalog.DaemonJob

/**
 * Service for retrieving job definitions from a feature flag system (e.g., FeatureFlag).
 *
 * Concrete implementations should be provided via [com.squareup.dev.daemon.DaemonPlugin].
 */
interface FeatureFlagService {
    fun getAllFeatureFlags(): List<DaemonJob>

    fun getFeatureFlag(key: String): DaemonJob

    fun registerFeatureFlagChangeListener(onJobChanged: (DaemonJob) -> Unit)
}
