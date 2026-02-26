package com.squareup.dev.daemon.util

import com.squareup.dev.daemon.model.Source
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.slf4j.Logger

internal interface JobExecutor {
    fun executeJobInBackground(
        jobName: String,
        process: Process,
        source: Source,
        job: suspend (id: String) -> Unit,
    )

    companion object {
        fun create(
            logger: Logger,
            registry: JobStatusRegistry,
            jobIdFactory: JobIdFactory,
            jobCancellationManager: JobCancellationManager,
        ): JobExecutor =
            DefaultJobExecutor(
                logger = logger,
                registry = registry,
                jobIdFactory = jobIdFactory,
                jobCancellationManager = jobCancellationManager,
                scope = CoroutineScope(Dispatchers.IO),
            )
    }
}

internal class DefaultJobExecutor(
    private val logger: Logger,
    private val jobIdFactory: JobIdFactory,
    private val registry: JobStatusRegistry,
    private val jobCancellationManager: JobCancellationManager,
    private val scope: CoroutineScope,
) : JobExecutor {
    private val jobMutex = Mutex()

    override fun executeJobInBackground(
        jobName: String,
        process: Process,
        source: Source,
        job: suspend (id: String) -> Unit,
    ) {
        val jobId = jobIdFactory.create()
        registry.setStatus(jobId, jobName, JobStatus.Started, source)
        logger.info("Job ID: $jobId started.")

        val exceptionHandler =
            CoroutineExceptionHandler { _, throwable ->
                logger.error("Error executing job for $jobId", throwable)
                registry.setStatus(jobId, jobName, JobStatus.Failed, source)
            }

        scope.launch(exceptionHandler) {
            try {
                job(jobId)
            } catch (e: Exception) {
                throw e
            }
        }

        scope.launch {
            jobCancellationManager.pendingCancellations
                .filter { it.jobId == jobId }
                .collectLatest { cancellation ->
                    logger.info("Cancelling job ${cancellation.jobId}")
                    jobMutex.withLock {
                        process.toHandle().descendants().forEach { it.destroyForcibly() }
                        process.destroyForcibly()
                        this.cancel()
                    }
                }
        }
    }
}
