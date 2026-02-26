package com.squareup.dev.daemon.service

import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.util.JobStatus

/**
 * Service interface for reporting analytics events from DevDaemon.
 *
 * Consumers of DevDaemon should implement this interface to send job execution
 * metrics to their preferred analytics/telemetry backend (e.g., Eventstream, Datadog,
 * custom REST APIs, etc.).
 *
 * Implementations are provided via [com.squareup.dev.daemon.DaemonPlugin.modules] as
 * a Koin binding.
 */
interface AnalyticsService {
    /**
     * Report a job status change event.
     *
     * Called whenever a job transitions to a new status (started, completed, failed, etc.).
     *
     * @param jobId Unique identifier for this job execution
     * @param jobName Human-readable name of the job
     * @param status The new status of the job
     * @param source The trigger source that initiated the job, if known
     */
    fun reportJobStatus(
        jobId: String,
        jobName: String,
        status: JobStatus,
        source: Source?,
    )
}
