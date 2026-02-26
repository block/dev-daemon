package com.squareup.dev.daemon.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.slf4j.Logger

class ProcessExitCodeHandlerTest {
    private lateinit var registry: JobStatusRegistry
    private lateinit var logger: Logger
    private lateinit var handler: ProcessExitCodeHandler

    @BeforeEach
    fun setUp() {
        registry = mock()
        logger = mock()
        handler = ProcessExitCodeHandler(registry, logger)
    }

    @Test
    fun `handleExitCode should complete job successfully on exit code 0`() {
        handler.handleExitCode(0, "jobId123", "job", "jobName")
        verify(registry).setStatus("jobId123", "jobName", JobStatus.Completed, null)
        verify(logger).info("Job job completed successfully")
    }

    @Test
    fun `handleExitCode should cancel job on exit code 143`() {
        handler.handleExitCode(143, "jobId123", "job", "jobName")
        verify(registry).setStatus("jobId123", "jobName", JobStatus.Canceled, null)
        verify(logger).info("Job job was cancelled (SIGTERM)")
    }

    @Test
    fun `handleExitCode should fail job on unknown non-zero exit code`() {
        val exception =
            assertThrows<RuntimeException> {
                handler.handleExitCode(1, "jobId123", "job", "jobName")
            }

        assertEquals("Process exited with error code 1", exception.message)
        // Designed by default that the handler here doesn't update the job status and leaves it up to the caller
        // Because the caller might want to do some custom handling
    }
}
