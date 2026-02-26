package com.squareup.dev.daemon.util

import org.slf4j.Logger

class ProcessExitCodeHandler(private val registry: JobStatusRegistry, private val logger: Logger) {
    private val statusMap =
        mapOf(
            0 to JobStatus.Completed,
            137 to JobStatus.Canceled,
            143 to JobStatus.Canceled,
        )

    fun handleExitCode(
        code: Int,
        jobId: String,
        job: String,
        jobName: String,
    ) {
        val status = statusMap[code]
        val message =
            when (code) {
                0 -> "Job $job completed successfully"
                143 -> "Job $job was cancelled (SIGTERM)"
                else -> "Process exited with error code $code"
            }

        if (status != null) {
            registry.setStatus(jobId, jobName, status, null)
            logger.info(message)
        } else {
            logger.error(message)
            throw RuntimeException(message)
        }
    }
}
