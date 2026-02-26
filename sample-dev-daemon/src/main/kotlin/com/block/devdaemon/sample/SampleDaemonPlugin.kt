package com.block.devdaemon.sample

import com.block.devdaemon.sample.service.SampleFeatureFlagService
import com.squareup.dev.daemon.DaemonPlugin
import com.squareup.dev.daemon.service.FeatureFlagService
import com.squareup.dev.daemon.util.GenericKoinModule.Companion.genericModule
import org.koin.core.module.Module

/**
 * Sample [DaemonPlugin] implementation that wires up no-op/sample service
 * implementations for local development and testing.
 *
 * Registered via META-INF/services/com.squareup.dev.daemon.DaemonPlugin.
 */
class SampleDaemonPlugin : DaemonPlugin {
    override fun portEnvVar(): String = "SAMPLE_DEV_DAEMON_PORT"

    override fun defaultPort(): Int = 2001

    override fun modules(): List<Module> =
        listOf(
            genericModule {
                single<FeatureFlagService> { SampleFeatureFlagService() }
            }
        )
}
