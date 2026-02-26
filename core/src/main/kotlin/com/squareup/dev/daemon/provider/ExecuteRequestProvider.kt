package com.squareup.dev.daemon.provider

import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.model.Source
import com.squareup.dev.daemon.service.FeatureFlagService
import com.squareup.dev.daemon.util.JobBuilder
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.BadRequestException

/**
 * An [ExecuteRequestProvider] provides a list of [ExecuteRequest]'s to run mapped to their job-id from
 * an application call. The REST api accepts various inputs, such as queries and paths, which incur some
 * validation costs. The provider will return only a valid pairing, if found.
 */
interface ExecuteRequestProvider {
    suspend fun provide(call: ApplicationCall): ExecuteRequest

    companion object {
        fun create(
            jobBuilder: JobBuilder,
            featureFlagService: FeatureFlagService,
        ): ExecuteRequestProvider = DefaultExecuteRequestProvider(featureFlagService, jobBuilder)
    }
}

class DefaultExecuteRequestProvider(
    private val featureFlagService: FeatureFlagService,
    private val jobBuilder: JobBuilder,
) : ExecuteRequestProvider {
    override suspend fun provide(call: ApplicationCall): ExecuteRequest {
        val jobIdFromQuery = requireNotNull(call.parameters["job-id"]) { "job-id parameter missing" }

        val daemonJob =
            featureFlagService.getFeatureFlag(jobIdFromQuery)

        val sourceFromQuery =
            call.request.queryParameters["source"]
                ?.let { Source.entries.find { source -> source.name == it } }
                ?: throw BadRequestException("Invalid or missing source parameter.")

        val argumentsFromQuery =
            call.request.queryParameters["arguments"]
                ?.split(",")
                ?.map { it.trim() }
                ?: emptyList()

        val executeRequest =
            ExecuteRequest(
                arguments = argumentsFromQuery,
                source = sourceFromQuery,
                jobName = jobIdFromQuery,
                job = jobBuilder.build(jobName = daemonJob.job, jobDirectory = daemonJob.jobDirectory),
                workingDirectory = daemonJob.executeIn,
                jobEnabled = daemonJob.enabled,
                jobRoles = daemonJob.registryRoles,
            )

        return executeRequest
    }
}
