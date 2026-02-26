package com.squareup.dev.daemon.service

import com.squareup.dev.daemon.catalog.Role

/**
 * Service for fetching and caching the current user's roles,
 * used to determine which jobs the user is authorized to run.
 *
 * Concrete implementations should be provided via [com.squareup.dev.daemon.DaemonPlugin].
 */
interface RolesService {
    fun getRoles(): List<Role>

    fun registerRolesChangedListener(onRolesChanged: () -> Unit)
}
