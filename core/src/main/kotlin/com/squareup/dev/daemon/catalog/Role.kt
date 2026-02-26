package com.squareup.dev.daemon.catalog

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val uid: Int,
)

@Serializable
data class Role(
    val slug: String,
)
