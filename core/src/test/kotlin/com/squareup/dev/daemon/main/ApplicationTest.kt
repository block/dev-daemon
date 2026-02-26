package com.squareup.dev.daemon.main

import com.squareup.dev.daemon.controller.ExecuteRequestController
import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.module
import com.squareup.dev.daemon.provider.ExecuteRequestProvider
import com.squareup.dev.daemon.service.FeatureFlagService
import com.squareup.dev.daemon.service.PeriodicJobService
import com.squareup.dev.daemon.service.RolesService
import com.squareup.dev.daemon.service.SystemSleepService
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.context.GlobalContext.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ApplicationTest : KoinTest {
    private val controller: ExecuteRequestController = mock()
    private val provider: ExecuteRequestProvider = mock()
    private val periodicJobService: PeriodicJobService = mock()
    private val featureFlagService: FeatureFlagService = mock()
    private val rolesService: RolesService = mock()
    private val systemSleepService: SystemSleepService = mock()
    private val testModule: Module =
        module {
            single<ExecuteRequestController> { controller }
            single<ExecuteRequestProvider> { provider }
            single<PeriodicJobService> { periodicJobService }
            single<FeatureFlagService> { featureFlagService }
            single<RolesService> { rolesService }
            single<SystemSleepService> { systemSleepService }
        }

    @AfterEach
    fun teardown() {
        stopKoin()
    }

    @Test
    fun `verify 202 if execute succeeds`() =
        testApplication {
            val expected =
                ExecuteRequest(
                    arguments = emptyList(),
                    workingDirectory = "/tmp/test",
                    source = Source.OnIdeBuildStart,
                    job = "./test-job.sh",
                    jobName = "id",
                    jobEnabled = true,
                    jobRoles = listOf("all"),
                )

            whenever(provider.provide(any())).thenReturn(expected)

            application {
                startKoin {
                    modules(testModule)
                }
                module(getKoin(), 0)
            }

            val response =
                client.post("execute/id") {
                    header("Content-Type", "application/json")
                }
            assertEquals(HttpStatusCode.Accepted, response.status)
            assertEquals("Accepted id.", response.bodyAsText())
        }

    @Test
    fun `verify 500 if execute fails`() =
        testApplication {
            application {
                startKoin {
                    modules(testModule)
                }
                module(getKoin(), 0)
            }

            val response =
                client.post("execute/id") {
                    header("Content-Type", "application/json")
                }
            assertEquals(HttpStatusCode.InternalServerError, response.status)
        }
}
