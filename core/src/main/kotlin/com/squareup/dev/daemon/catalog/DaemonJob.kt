package com.squareup.dev.daemon.catalog

import kotlinx.serialization.Serializable

@Serializable
data class DaemonJob(
    val id: String = "",
    val enabled: Boolean = false,
    val job: String = "",
    val jobDirectory: String = "",
    val executeIn: String = "",
    val registryRoles: List<String> = emptyList(),
    val cronSchedule: String? = null,
    val maxScheduleDelaySeconds: Int? = null,
)
