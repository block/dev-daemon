package com.squareup.dev.daemon.configuration

import com.squareup.dev.daemon.lock.LockFile
import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.util.JobCancellationManager
import com.squareup.dev.daemon.util.PendingCancellation
import org.slf4j.Logger

data class CancelConfigurationData(
    val jobName: String,
    val source: Source,
    val workingDirectory: String,
)

/**
 * [CancelConfiguration] performs a generic cancel by reading the lock file
 * and emitting a cancellation event.
 */
internal class CancelConfiguration(
    private val logger: Logger,
    private val jobCancellationManager: JobCancellationManager,
) : Configuration<CancelConfigurationData, LockFile> {
    override suspend fun applyFor(
        from: CancelConfigurationData,
        to: LockFile,
    ): Status {
        val jobId = to.read()
        jobId?.let {
            logger.info("Cancelling $jobId...")
            jobCancellationManager.cancel(
                PendingCancellation(jobId.trim(), from.source),
            )
        }
        to.deleteIfExists()
        return Status.VALID
    }
}
