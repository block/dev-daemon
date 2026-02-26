package com.squareup.dev.daemon.di

import com.squareup.dev.daemon.configuration.CancelConfiguration
import com.squareup.dev.daemon.configuration.CancelConfigurationData
import com.squareup.dev.daemon.configuration.Configuration
import com.squareup.dev.daemon.configuration.JobExecutionConfiguration
import com.squareup.dev.daemon.controller.CancelRequestController
import com.squareup.dev.daemon.controller.ExecuteRequestController
import com.squareup.dev.daemon.location.DevDaemon.Companion.toDevDaemon
import com.squareup.dev.daemon.location.GlobalScope
import com.squareup.dev.daemon.location.UserHome
import com.squareup.dev.daemon.lock.LockFile
import com.squareup.dev.daemon.lock.LockFileFactory
import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.provider.ExecuteRequestProvider
import com.squareup.dev.daemon.service.GitProjectService
import com.squareup.dev.daemon.service.PeriodicJobService
import com.squareup.dev.daemon.service.SystemSleepService
import com.squareup.dev.daemon.util.DevDaemonProcessBuilder
import com.squareup.dev.daemon.util.GenericKoinModule.Companion.genericModule
import com.squareup.dev.daemon.util.GradleManager
import com.squareup.dev.daemon.util.JobBuilder
import com.squareup.dev.daemon.util.JobCancellationManager
import com.squareup.dev.daemon.util.JobExecutor
import com.squareup.dev.daemon.util.JobIdFactory
import com.squareup.dev.daemon.util.LocateDaemonPaths
import com.squareup.dev.daemon.util.ProcessExitCodeHandler
import com.squareup.dev.daemon.util.WorkingDirectoryExpander
import org.slf4j.Logger
import java.awt.Desktop

/**
 * [ApplicationComponent] provides the generic Koin modules for the DevDaemon framework.
 *
 * Company-specific bindings (FeatureFlagService, RolesService, VpnCheckService,
 * JobStatusRegistry, etc.) must be provided via [com.squareup.dev.daemon.DaemonPlugin].
 */
internal class ApplicationComponent(
    private val daemonLogger: Logger,
    private val globalScope: GlobalScope,
) {
    val utils =
        genericModule {
            single<Logger> { daemonLogger }
            single<GitProjectService> {
                GitProjectService.create(logger = get())
            }
            single<JobIdFactory> { JobIdFactory.create() }
            single<JobExecutor> {
                JobExecutor.create(
                    logger = get(),
                    registry = get(),
                    jobIdFactory = get(),
                    jobCancellationManager = get(),
                )
            }
            single<PeriodicJobService> {
                PeriodicJobService(
                    logger = get(),
                    rolesService = get(),
                )
            }
            single<SystemSleepService> {
                SystemSleepService.create(
                    vpnCheck = get(),
                    logger = get(),
                    desktop = get(),
                )
            }
            single<Desktop> { Desktop.getDesktop() }
            single<DevDaemonProcessBuilder> { DevDaemonProcessBuilder.create() }
            single<JobCancellationManager> { JobCancellationManager.create(registry = get()) }
            single<GradleManager> {
                GradleManager.create(
                    logger = get(),
                    devDaemonProcessBuilder = get(),
                )
            }
            single<JobBuilder> { JobBuilder.create(workingDirectoryExpander = get()) }
            single<WorkingDirectoryExpander> { WorkingDirectoryExpander.create(globalScope.userHome) }
            single<ExecuteRequestProvider> {
                ExecuteRequestProvider.create(featureFlagService = get(), jobBuilder = get())
            }
            single { ProcessExitCodeHandler(registry = get(), logger = get()) }
            single { LocateDaemonPaths(daemonDirectory = globalScope.userHome.toDevDaemon()) }
        }

    val controllers =
        genericModule {
            single {
                ExecuteRequestController(
                    globalScope = globalScope,
                    logger = get(),
                    lockFileFactory = get(),
                    cancelJobConfiguration = get(),
                    jobExecutionConfiguration = get(),
                    rolesService = get(),
                    vpnCheck = get(),
                )
            }

            single {
                CancelRequestController(
                    lockFileFactory = get(),
                    cancelConfiguration = get(),
                )
            }
        }

    val configurations =
        genericModule {
            single<Configuration<CancelConfigurationData, LockFile>> {
                CancelConfiguration(
                    logger = get(),
                    jobCancellationManager = get(),
                )
            }

            single<Configuration<ExecuteRequest, GlobalScope>> {
                JobExecutionConfiguration(
                    logger = get(),
                    jobExecutor = get(),
                    devDaemonProcessBuilder = get(),
                    registry = get(),
                    lockFileFactory = get(),
                    workingDirectoryExpander = get(),
                    exitCodeHandler = get(),
                )
            }
        }

    val locations =
        genericModule {
            single { globalScope }
            single { globalScope.userHome }
        }

    val lockFiles =
        genericModule {
            single { LockFileFactory.create(directory = get<UserHome>().directory.resolve(".lock")) }
        }
}
