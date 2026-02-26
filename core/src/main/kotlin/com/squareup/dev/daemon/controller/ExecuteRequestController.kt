package com.squareup.dev.daemon.controller

import com.squareup.dev.daemon.configuration.CancelConfigurationData
import com.squareup.dev.daemon.configuration.Configuration
import com.squareup.dev.daemon.configuration.Status
import com.squareup.dev.daemon.location.GlobalScope
import com.squareup.dev.daemon.lock.LockFile
import com.squareup.dev.daemon.lock.LockFileFactory
import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.model.toCancelConfigurationData
import com.squareup.dev.daemon.service.RolesService
import com.squareup.dev.daemon.service.VpnCheckService
import com.squareup.dev.daemon.util.isRoleValid
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.slf4j.Logger
import java.util.concurrent.BlockingQueue
import java.util.concurrent.TimeUnit

/**
 * [ExecuteRequestController] is responsible for executing a list of [ExecuteRequest]'s that are
 * provided by the user via a job-id and list of arguments. The size of the list represents the number of
 * [ExecuteRequest]'s to be considered.
 * Each request is queued and executed in a FIFO pattern.
 *
 * The backing queue for the requests is a [BlockingQueue] which waits for elements to appear in the queue
 * to be considered for execution. Once a [ExecuteRequest] is offered, the [Configuration]'s on that
 * request are run.
 *
 * @param logger Logging to Sentry and console
 * @param globalScope The root of the filesystem
 * @param lockFileFactory Factory to find the lock file for the request
 * @param cancelJobConfiguration Configuration to run for cancelling [ExecuteRequest]
 * @param jobExecutionConfiguration Configuration to run for executing [ExecuteRequest]
 */
class ExecuteRequestController(
    private val logger: Logger,
    private val globalScope: GlobalScope,
    private val lockFileFactory: LockFileFactory,
    private val cancelJobConfiguration: Configuration<CancelConfigurationData, LockFile>,
    private val jobExecutionConfiguration: Configuration<ExecuteRequest, GlobalScope>,
    private val rolesService: RolesService,
    private val vpnCheck: VpnCheckService,
) : SuspendingRequestController<ExecuteRequest, Unit> {
    override suspend fun run(request: ExecuteRequest) {
        val isVpnConnected = vpnCheck.isConnected()
        if (!isVpnConnected) {
            logger.info("Skipping job execution due to not connected to vpn!")
            return
        }

        val isJobEnabled = request.jobEnabled
        if (!isJobEnabled) {
            logger.info("Feature Flag for job [${request.jobName}] is disabled!")
            return
        }

        val userRoles = rolesService.getRoles()
        val isRoleValid = isRoleValid(request.jobRoles, userRoles.map { it.slug })
        if (!isRoleValid) {
            logger.info("User does not have role for job [${request.jobName}]!")
            return
        }

        logger.info("User has role and feature flag enabled for job [${request.jobName}]")

        try {
            val status = executeJob(request)

            if (status == Status.VALID) {
                logger.info("Executed ${request.jobName} job request")
            } else {
                logger.warn("Job failed or had invalid status: ${request.jobName} with status $status")
            }
        } catch (ex: InterruptedException) {
            logger.info("Interrupted while waiting for job to complete. Stopping jobs...")
        }
    }

    private suspend fun executeJob(request: ExecuteRequest): Status {
        return try {
            withTimeout(TimeUnit.MINUTES.toMillis(10)) {
                cancelJobConfiguration.applyFor(
                    from = request.toCancelConfigurationData(),
                    to = lockFileFactory.find(request.jobName),
                ) + jobExecutionConfiguration.applyFor(from = request, to = globalScope)
            }
        } catch (e: TimeoutCancellationException) {
            logger.warn("Job [${request.jobName}] timed out after 10 minutes")
            cancelJobConfiguration.applyFor(request.toCancelConfigurationData(), lockFileFactory.find(request.jobName))
        }
    }
}
