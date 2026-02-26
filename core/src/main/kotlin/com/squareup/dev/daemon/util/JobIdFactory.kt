package com.squareup.dev.daemon.util

import java.util.UUID

internal interface JobIdFactory {
    fun create(): String

    companion object {
        fun create(): JobIdFactory = DefaultJobIdFactory()
    }
}

internal class DefaultJobIdFactory : JobIdFactory {
    override fun create(): String = UUID.randomUUID().toString()
}
