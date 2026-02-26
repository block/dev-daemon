package com.squareup.dev.daemon.util

import com.squareup.dev.daemon.model.Source
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

data class PendingCancellation(
    val jobId: String,
    val source: Source,
)

interface JobCancellationManager {
    val pendingCancellations: SharedFlow<PendingCancellation>

    fun cancel(job: PendingCancellation)

    companion object {
        fun create(registry: JobStatusRegistry): JobCancellationManager = DefaultJobCancellationManager(registry)
    }
}

class DefaultJobCancellationManager(
    private val registry: JobStatusRegistry,
) : JobCancellationManager {
    private val _pendingCancellations: MutableSharedFlow<PendingCancellation> = MutableSharedFlow(replay = 1)
    override val pendingCancellations: SharedFlow<PendingCancellation>
        get() = _pendingCancellations

    override fun cancel(job: PendingCancellation) {
        val currentStatus = registry.getStatus(job.jobId)
        when (currentStatus) {
            JobStatus.Started, JobStatus.Failed, JobStatus.Unknown -> {
                _pendingCancellations.tryEmit(job)
            }
            // Don't need to emit cancellation if the job was already cancelled or completed
            else -> { }
        }
    }
}
