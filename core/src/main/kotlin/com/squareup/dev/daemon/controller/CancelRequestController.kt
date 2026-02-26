package com.squareup.dev.daemon.controller

import com.squareup.dev.daemon.configuration.CancelConfigurationData
import com.squareup.dev.daemon.configuration.Configuration
import com.squareup.dev.daemon.configuration.Status
import com.squareup.dev.daemon.lock.LockFile
import com.squareup.dev.daemon.lock.LockFileFactory
import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.model.toCancelConfigurationData
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A [CancelRequestController] is responsible for cancelling a request based on job-id.
 * Job cancellation runs by finding the lock file for the job that is running and extracting
 * the job-id. The cancellation occurs within the [Configuration] provided.
 *
 * @param lockFileFactory Factory to find the lock file
 * @param cancelConfiguration Configuration for cancelling the [ExecuteRequest]
 */
class CancelRequestController(
    private val lockFileFactory: LockFileFactory,
    private val cancelConfiguration: Configuration<CancelConfigurationData, LockFile>,
) : SuspendingRequestController<ExecuteRequest, Status> {
    private val mutex: Mutex = Mutex()

    override suspend fun run(request: ExecuteRequest): Status {
        return mutex.withLock {
            val lockFile = lockFileFactory.find(request.jobName)
            cancelConfiguration.applyFor(
                from = request.toCancelConfigurationData(),
                to = lockFile,
            )
        }
    }
}
