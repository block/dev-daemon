package com.squareup.dev.daemon.configuration

import com.squareup.dev.daemon.location.Location

/**
 * Configuration applies a transformation on a [MODEL] to a defined [LOCATION].
 * The [Configuration]'s that exist can be applied with + operators as [Status]
 * operations can be stacked.
 */
fun interface Configuration<MODEL : Any, LOCATION : Location> {
    suspend fun applyFor(
        from: MODEL,
        to: LOCATION,
    ): Status
}
