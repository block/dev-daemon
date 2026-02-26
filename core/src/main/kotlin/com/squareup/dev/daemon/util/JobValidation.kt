package com.squareup.dev.daemon.util

fun isRoleValid(
    jobRoles: List<String>,
    userRoles: List<String>,
): Boolean =
    if (jobRoles.contains("all")) {
        true
    } else {
        jobRoles.intersect(userRoles.toSet()).isNotEmpty()
    }
