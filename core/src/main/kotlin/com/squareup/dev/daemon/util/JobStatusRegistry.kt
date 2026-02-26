package com.squareup.dev.daemon.util

import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.service.AnalyticsService
import java.util.concurrent.ConcurrentHashMap

/**
 * Registry for tracking and reporting job execution statuses.
 *
 * Concrete implementations should be provided via [com.squareup.dev.daemon.DaemonPlugin]
 * and may integrate with analytics/telemetry systems.
 */
interface JobStatusRegistry {
    fun setStatus(
        jobId: String,
        jobName: String,
        status: JobStatus,
        source: Source?,
    )

    fun getStatus(jobId: String): JobStatus
}

/**
 * Default [JobStatusRegistry] that tracks job statuses in memory and delegates
 * analytics reporting to [AnalyticsService].
 *
 * Plugins can use this directly by providing their own [AnalyticsService], or
 * implement [JobStatusRegistry] from scratch for full control.
 */
class DefaultJobStatusRegistry(
    private val analyticsService: AnalyticsService,
) : JobStatusRegistry {
    private val jobStatuses = ConcurrentHashMap<String, JobStatus>()

    override fun setStatus(
        jobId: String,
        jobName: String,
        status: JobStatus,
        source: Source?,
    ) {
        jobStatuses[jobId] = status
        analyticsService.reportJobStatus(jobId, jobName, status, source)
    }

    override fun getStatus(jobId: String): JobStatus {
        return jobStatuses[jobId] ?: JobStatus.Unknown
    }
}
