package com.squareup.dev.daemon.configuration

import com.squareup.dev.daemon.lock.LockFile
import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.util.JobCancellationManager
import com.squareup.dev.daemon.util.PendingCancellation
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.slf4j.Logger

class CancelConfigurationTest {
    private val logger: Logger = mock()
    private val jobCancellationManager: JobCancellationManager = mock()
    private val lockFile: LockFile = mock()
    private val subject: Configuration<CancelConfigurationData, LockFile> =
        CancelConfiguration(logger, jobCancellationManager)

    @Test
    fun `verify cancel reads lock file and emits cancellation`() =
        runTest {
            whenever(lockFile.read()).thenReturn("some-job-id")
            val from =
                CancelConfigurationData(
                    jobName = "some-job",
                    source = Source.OnIdeBuildStart,
                    workingDirectory = "/some/path",
                )

            val result =
                subject.applyFor(
                    from = from,
                    to = lockFile,
                )

            assertEquals(result, Status.VALID)

            verify(logger).info("Cancelling some-job-id...")
            verify(jobCancellationManager).cancel(
                PendingCancellation(
                    jobId = "some-job-id",
                    Source.OnIdeBuildStart,
                ),
            )
            verify(lockFile).deleteIfExists()
        }

    @Test
    fun `verify cancel when no lock file exists`() =
        runTest {
            whenever(lockFile.read()).thenReturn(null)
            val from =
                CancelConfigurationData(
                    jobName = "some-job",
                    source = Source.OnIdeBuildStart,
                    workingDirectory = "/some/path",
                )

            val result =
                subject.applyFor(
                    from = from,
                    to = lockFile,
                )

            assertEquals(result, Status.VALID)
            verify(lockFile).deleteIfExists()
        }
}
