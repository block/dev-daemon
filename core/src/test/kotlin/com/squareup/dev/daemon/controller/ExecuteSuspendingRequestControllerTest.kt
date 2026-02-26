package com.squareup.dev.daemon.controller

import com.squareup.dev.daemon.catalog.Role
import com.squareup.dev.daemon.configuration.CancelConfigurationData
import com.squareup.dev.daemon.configuration.Configuration
import com.squareup.dev.daemon.configuration.Status
import com.squareup.dev.daemon.location.GlobalScope
import com.squareup.dev.daemon.lock.LockFile
import com.squareup.dev.daemon.lock.LockFileFactory
import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.service.RolesService
import com.squareup.dev.daemon.service.VpnCheckService
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.slf4j.Logger

class ExecuteSuspendingRequestControllerTest {
    private val logger: Logger = mock()
    private val globalScope: GlobalScope = mock()
    private val lockFileFactory: LockFileFactory = mock()
    private val cancelJobConfiguration: Configuration<CancelConfigurationData, LockFile> = mock()
    private val jobExecutionConfiguration: Configuration<ExecuteRequest, GlobalScope> = mock()
    private val rolesService: RolesService = mock()
    private val vpnCheck: VpnCheckService = mock()

    private lateinit var subject: ExecuteRequestController

    @BeforeEach
    fun setUp() {
        subject =
            ExecuteRequestController(
                logger,
                globalScope,
                lockFileFactory,
                cancelJobConfiguration,
                jobExecutionConfiguration,
                rolesService,
                vpnCheck,
            )
    }

    @Test
    fun `run processes valid jobs and logs success`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = emptyList(),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = true,
                    jobRoles = listOf("all"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(true)
            whenever(lockFileFactory.find("test-job")).thenReturn(mock())
            whenever(cancelJobConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(jobExecutionConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(rolesService.getRoles())
                .thenReturn(
                    listOf(Role("slug-1")),
                )

            // Act
            subject.run(request)

            // Assert
            verify(logger, times(1)).info("Executed test-job job request")
        }

    @Test
    fun `run processes invalid job status and logs warning`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = listOf("argument1"),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = true,
                    jobRoles = listOf("all"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(true)
            whenever(lockFileFactory.find("test-job")).thenReturn(mock())
            whenever(cancelJobConfiguration.applyFor(any(), any())).thenReturn(Status.ERROR)
            whenever(jobExecutionConfiguration.applyFor(any(), any())).thenReturn(Status.ERROR)
            whenever(rolesService.getRoles())
                .thenReturn(
                    listOf(Role("slug-1")),
                )

            // Act
            subject.run(request)

            // Assert
            verify(logger).warn("Job failed or had invalid status: test-job with status ERROR")
        }

    @Test
    fun `run processes valid jobs with disabled feature flag and logs info`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = emptyList(),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = false,
                    jobRoles = listOf("all"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(true)
            whenever(lockFileFactory.find("test-job")).thenReturn(mock())
            whenever(cancelJobConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(jobExecutionConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)

            // Act
            subject.run(request)

            // Assert
            verify(logger, times(1)).info("Feature Flag for job [test-job] is disabled!")
        }

    @Test
    fun `run qualified job with matching slug and logs info`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = emptyList(),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = true,
                    jobRoles = listOf("slug-1"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(true)
            whenever(lockFileFactory.find("test-job")).thenReturn(mock())
            whenever(cancelJobConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(jobExecutionConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(rolesService.getRoles())
                .thenReturn(
                    listOf(Role("slug-1")),
                )

            // Act
            subject.run(request)

            // Assert
            verify(logger, times(1)).info("Executed test-job job request")
        }

    @Test
    fun `run qualified job with all and logs info`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = emptyList(),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = true,
                    jobRoles = listOf("all"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(true)
            whenever(lockFileFactory.find("test-job")).thenReturn(mock())
            whenever(cancelJobConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(jobExecutionConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(rolesService.getRoles())
                .thenReturn(
                    listOf(Role("slug-1")),
                )

            // Act
            subject.run(request)

            // Assert
            verify(logger, times(1)).info("User has role and feature flag enabled for job [test-job]")
            verify(logger, times(1)).info("Executed test-job job request")
        }

    @Test
    fun `run unqualified job with no matching slugs and logs info`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = emptyList(),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = true,
                    jobRoles = listOf("slug-2"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(true)
            whenever(lockFileFactory.find("test-job")).thenReturn(mock())
            whenever(cancelJobConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(jobExecutionConfiguration.applyFor(any(), any())).thenReturn(Status.VALID)
            whenever(rolesService.getRoles())
                .thenReturn(
                    listOf(Role("slug-1")),
                )

            // Act
            subject.run(request)

            // Assert
            verify(logger, times(1)).info("User does not have role for job [test-job]!")
        }

    @Test
    fun `run job with no vpn`() =
        runTest {
            // Arrange
            val request =
                ExecuteRequest(
                    arguments = emptyList(),
                    source = Source.OnIdeBuildStart,
                    job = "./test.sh",
                    jobName = "test-job",
                    workingDirectory = ".",
                    jobEnabled = true,
                    jobRoles = listOf("slug-2"),
                )

            whenever(vpnCheck.isConnected()).thenReturn(false)

            // Act
            subject.run(request)

            // Assert
            verify(logger, times(1)).info("Skipping job execution due to not connected to vpn!")
        }
}
