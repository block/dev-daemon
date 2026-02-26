package com.squareup.dev.daemon.util

import app.cash.turbine.test
import com.squareup.dev.daemon.model.Source
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class JobCancellationManagerTest {
    private val registry: JobStatusRegistry = mock()
    private val subject: JobCancellationManager = JobCancellationManager.create(registry)

    @Test
    fun `verify that cancel emits jobId into pendingCancellations`() =
        runTest(UnconfinedTestDispatcher()) {
            whenever(registry.getStatus("job123")).thenReturn(JobStatus.Started)
            val jobId = "job123"

            subject.pendingCancellations.test {
                subject.cancel(PendingCancellation(jobId, Source.OnIdeBuildStart))

                assertEquals(PendingCancellation(jobId, Source.OnIdeBuildStart), awaitItem())
            }
        }

    @Test
    fun `verify that multiple job cancellations are emitted`() =
        runTest(UnconfinedTestDispatcher()) {
            whenever(registry.getStatus("job123")).thenReturn(JobStatus.Started)
            whenever(registry.getStatus("job456")).thenReturn(JobStatus.Started)
            whenever(registry.getStatus("job789")).thenReturn(JobStatus.Started)
            val jobIds = listOf("job123", "job456", "job789")

            subject.pendingCancellations.test {
                jobIds.forEach { jobId -> subject.cancel(PendingCancellation(jobId, Source.OnIdeBuildStart)) }

                jobIds.forEach { jobId -> assertEquals(PendingCancellation(jobId, Source.OnIdeBuildStart), awaitItem()) }
            }
        }

    @Test
    fun `verify if previous job was cancelled then do not publish another cancellation`() =
        runTest(UnconfinedTestDispatcher()) {
            whenever(registry.getStatus("job123")).thenReturn(JobStatus.Canceled)
            val jobId = "job123"

            subject.pendingCancellations.test {
                subject.cancel(PendingCancellation(jobId, Source.OnIdeBuildStart))

                expectNoEvents()
            }
        }
}
