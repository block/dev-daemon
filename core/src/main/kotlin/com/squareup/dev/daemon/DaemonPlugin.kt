package com.squareup.dev.daemon

import com.squareup.dev.daemon.service.AnalyticsService
import com.squareup.dev.daemon.service.FeatureFlagService
import com.squareup.dev.daemon.service.RolesService
import com.squareup.dev.daemon.service.VpnCheckService
import com.squareup.dev.daemon.service.defaults.DefaultAnalyticsService
import com.squareup.dev.daemon.service.defaults.DefaultFeatureFlagService
import com.squareup.dev.daemon.service.defaults.DefaultRolesService
import com.squareup.dev.daemon.service.defaults.DefaultVpnCheckService
import com.squareup.dev.daemon.util.DefaultJobStatusRegistry
import com.squareup.dev.daemon.util.GenericKoinModule.Companion.genericModule
import com.squareup.dev.daemon.util.JobStatusRegistry
import org.koin.core.module.Module
import org.slf4j.Logger
import java.util.ServiceLoader

/**
 * [DaemonPlugin] is the Service Provider Interface (SPI) for extending DevDaemon
 * with company-specific implementations.
 *
 * Implementations must be registered via META-INF/services/com.squareup.dev.daemon.DaemonPlugin.
 *
 * The plugin may optionally provide Koin modules that override any of the default bindings:
 * - [com.squareup.dev.daemon.service.AnalyticsService]
 * - [com.squareup.dev.daemon.service.FeatureFlagService]
 * - [com.squareup.dev.daemon.service.RolesService]
 * - [com.squareup.dev.daemon.service.VpnCheckService]
 * - [com.squareup.dev.daemon.util.JobStatusRegistry]
 *
 * Default implementations from [DefaultDaemonPlugin] are always loaded first.
 * Any bindings provided by [modules] will override the corresponding defaults.
 * If [modules] is not overridden, all defaults are used as-is.
 */
interface DaemonPlugin {
    /**
     * Provide Koin modules that bind company-specific service implementations.
     * Only bindings that need to differ from the defaults need to be provided;
     * any service not overridden here falls back to the [DefaultDaemonPlugin] default.
     */
    fun modules(): List<Module> = emptyList()

    /**
     * Wrap the base SLF4J Logger (e.g., for Sentry or other error reporting).
     * Default: returns the base logger as-is.
     */
    fun createLogger(baseLogger: Logger): Logger = baseLogger

    /**
     * The environment variable name used to configure the daemon port.
     * Override to use a project-specific env var (e.g., "MDX_DAEMON_PORT").
     * Default: "DEV_DAEMON_PORT".
     */
    fun portEnvVar(): String = "DEV_DAEMON_PORT"

    /**
     * The default port the daemon listens on when the environment variable
     * from [portEnvVar] is not set.
     * Default: 2964.
     */
    fun defaultPort(): Int = 2964

    /**
     * Run the daemon within a telemetry session context.
     * Implementations can set up error reporting sessions (e.g., Sentry).
     * Default: just runs the task directly.
     */
    fun <T> runInSession(
        userName: String,
        logger: Logger,
        task: (Logger) -> T,
    ): T = task(logger)

    companion object {
        /**
         * Load the first available [DaemonPlugin] via [ServiceLoader],
         * or fall back to [DefaultDaemonPlugin] if none is found.
         */
        fun load(): DaemonPlugin =
            ServiceLoader.load(DaemonPlugin::class.java).firstOrNull()
                ?: DefaultDaemonPlugin()
    }
}

/**
 * Default [DaemonPlugin] for standalone usage or development/testing.
 *
 * Provides default no-op bindings for all required services so the daemon
 * can run without an external SPI plugin (e.g., mdx-daemon).
 *
 * When a concrete plugin is registered via META-INF/services, this class
 * is never instantiated.
 */
class DefaultDaemonPlugin : DaemonPlugin {
    override fun modules(): List<Module> =
        listOf(
            genericModule {
                single<AnalyticsService> { DefaultAnalyticsService() }
                single<FeatureFlagService> { DefaultFeatureFlagService() }
                single<RolesService> { DefaultRolesService() }
                single<VpnCheckService> { DefaultVpnCheckService() }
                single<JobStatusRegistry> {
                    DefaultJobStatusRegistry(analyticsService = get())
                }
            },
        )
}
