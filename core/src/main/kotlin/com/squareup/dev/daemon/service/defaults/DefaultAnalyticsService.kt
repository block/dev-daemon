package com.squareup.dev.daemon.service.defaults

import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.service.AnalyticsService
import com.squareup.dev.daemon.util.JobStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * A default no-op [AnalyticsService] that logs events instead of sending them to a backend.
 *
 * Used as the default when no company-specific analytics implementation is provided.
 */
class DefaultAnalyticsService : AnalyticsService {
    private val logger: Logger = LoggerFactory.getLogger(DefaultAnalyticsService::class.java)

    override fun reportJobStatus(
        jobId: String,
        jobName: String,
        status: JobStatus,
        source: Source?,
    ) {
        logger.debug("Analytics event: job=$jobName, id=$jobId, status=$status, source=$source")
    }
}
