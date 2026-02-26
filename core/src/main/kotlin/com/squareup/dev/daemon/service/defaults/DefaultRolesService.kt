package com.squareup.dev.daemon.service.defaults

import com.squareup.dev.daemon.catalog.Role
import com.squareup.dev.daemon.service.RolesService

/**
 * A default [RolesService] that always returns a single "dev" role.
 */
class DefaultRolesService : RolesService {
    private val listeners = mutableListOf<() -> Unit>()

    override fun getRoles(): List<Role> = listOf(Role("dev"))

    override fun registerRolesChangedListener(onRolesChanged: () -> Unit) {
        listeners.add(onRolesChanged)
    }
}
