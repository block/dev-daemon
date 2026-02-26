package com.squareup.dev.daemon

import com.squareup.dev.daemon.configuration.Status
import com.squareup.dev.daemon.controller.CancelRequestController
import com.squareup.dev.daemon.controller.ExecuteRequestController
import com.squareup.dev.daemon.di.ApplicationComponent
import com.squareup.dev.daemon.location.GlobalScope
import com.squareup.dev.daemon.provider.ExecuteRequestProvider
import com.squareup.dev.daemon.service.FeatureFlagService
import com.squareup.dev.daemon.service.PeriodicJobService
import com.squareup.dev.daemon.service.RolesService
import com.squareup.dev.daemon.service.SystemSleepService
import com.squareup.dev.daemon.util.GenericKoinModule.Companion.genericKoinApplication
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.net.BindException
import java.util.concurrent.TimeUnit

private val plugin = DaemonPlugin.load()
private val baseLogger = LoggerFactory.getLogger("dev-daemon")
private val LOGGER: Logger = plugin.createLogger(baseLogger)
private val root = GlobalScope.fromEnv()

/**
 * Starts the DevDaemon server.
 *
 * This is the main entry point for consumers of the devdaemon library.
 * Call this from your project's `main` function to launch the daemon
 * with your [DaemonPlugin] implementation (discovered via ServiceLoader).
 */
fun startDevDaemon(vararg args: String) {
    plugin.runInSession(userName = root.user, logger = LOGGER) { logger ->
        val applicationComponent =
            ApplicationComponent(
                daemonLogger = LOGGER,
                globalScope = root,
            )

        val koin =
            genericKoinApplication {
                modules(
                    applicationComponent.utils,
                    applicationComponent.controllers,
                    applicationComponent.configurations,
                    applicationComponent.locations,
                    applicationComponent.lockFiles,
                    *DefaultDaemonPlugin().modules().toTypedArray(),
                    *plugin.modules().toTypedArray(),
                )
            }

        try {
            val port = System.getenv(plugin.portEnvVar())?.toIntOrNull() ?: plugin.defaultPort()
            logger.info("Dev Daemon ${Version.APP_VERSION} started on port $port...")
            val server =
                embeddedServer(
                    Netty,
                    host = "127.0.0.1",
                    port = port,
                    module = { module(koin.koinApplication.koin, port) },
                ).start(wait = true)

            Runtime.getRuntime().addShutdownHook(
                Thread {
                    server.stop(1, 3, TimeUnit.SECONDS)
                },
            )
            Thread.currentThread().join()
        } catch (ex: BindException) {
            // Don't want error reporting to trigger this as an error since it doesn't cause a failure
            logger.info("DevDaemon is already bound", ex)
        } catch (ex: Exception) {
            logger.error("Error running dev-daemon", ex)
        }
    }
}

fun Application.module(
    koin: Koin,
    port: Int,
) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }

    // Initialize job scheduler
    val periodicJobService: PeriodicJobService = koin.get()
    val featureFlagService: FeatureFlagService = koin.get()
    val rolesService: RolesService = koin.get()
    val systemSleepService: SystemSleepService = koin.get()

    // Fetch/cache user roles
    rolesService.getRoles()

    // Schedule all cron jobs
    val daemonJobs = featureFlagService.getAllFeatureFlags()
    periodicJobService.scheduleJobs(daemonJobs, port)

    // Register launch darkly changed listener
    featureFlagService.registerFeatureFlagChangeListener { refreshedJob ->
        // add/remove/reset cron job
        periodicJobService.handleJob(refreshedJob, port)
    }

    // Register roles changed listener
    rolesService.registerRolesChangedListener {
        // reschedule all cron jobs
        val refreshedJobs = featureFlagService.getAllFeatureFlags()
        periodicJobService.resetJobs(refreshedJobs, port)
    }

    // Register system wake up listener
    systemSleepService.registerSystemSleepListener {
        periodicJobService.handleMissedJobs(port)
        rolesService.getRoles()
    }

    routing {
        // Single job execution
        post("execute/{job-id}") {
            try {
                val executeRequestProvider: ExecuteRequestProvider = koin.get()
                val controller: ExecuteRequestController = koin.get()

                val executeRequests = executeRequestProvider.provide(call)
                launch { controller.run(executeRequests) }

                call.respond(HttpStatusCode.Accepted, "Accepted ${executeRequests.jobName}.")
            } catch (e: Exception) {
                LOGGER.error("Caught exception: ${e.javaClass.name}: ${e.message}")
                e.printStackTrace()
                call.respond(HttpStatusCode.InternalServerError, "Error executing command: ${e.message}")
            }
        }

        // Single job cancellation
        post("cancel/{job-id}") {
            try {
                val executeRequestProvider: ExecuteRequestProvider = koin.get()
                val controller: CancelRequestController = koin.get()

                val executeRequest = executeRequestProvider.provide(call)

                val cancelResult = async { controller.run(executeRequest) }.await()
                when (cancelResult) {
                    Status.VALID, Status.WARN -> {
                        call.respond(HttpStatusCode.OK, "Cancelled ${executeRequest.jobName} successfully!")
                    }

                    Status.ERROR -> {
                        call.respond(HttpStatusCode.ExpectationFailed, "Failed to cancel ${executeRequest.job}!")
                    }
                }
            } catch (ex: Exception) {
                call.respond(HttpStatusCode.InternalServerError, "Could not cancel command: ${ex.message}")
            }
        }
    }
}
