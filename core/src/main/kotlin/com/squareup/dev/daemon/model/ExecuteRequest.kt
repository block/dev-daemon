package com.squareup.dev.daemon.model

import com.squareup.dev.daemon.configuration.CancelConfigurationData
import kotlinx.serialization.Serializable

/**
 * [ExecuteRequest] references an input for a Job that is to be run.
 *
 * @param job Path to the job, typically a script or executable
 * @param jobName Identifier of this job which can be found in launch darkly console
 * @param arguments Any arguments that need to be passed along with the job
 * @param source Source where the request is executed from
 * @param workingDirectory The directory from which to execute the [job]
 */
@Serializable
data class ExecuteRequest(
    val arguments: List<String>,
    val workingDirectory: String,
    val source: Source,
    val job: String,
    val jobName: String,
    val jobEnabled: Boolean,
    val jobRoles: List<String>,
)

fun ExecuteRequest.toCancelConfigurationData(): CancelConfigurationData {
    return CancelConfigurationData(
        source = this.source,
        workingDirectory = this.workingDirectory,
        jobName = this.jobName,
    )
}
