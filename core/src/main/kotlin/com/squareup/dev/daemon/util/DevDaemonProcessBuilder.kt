package com.squareup.dev.daemon.util

import java.io.File

interface DevDaemonProcessBuilder {
    fun buildProcess(
        root: File,
        command: List<String>,
    ): ProcessBuilder

    companion object {
        fun create(): DevDaemonProcessBuilder = DefaultDevDaemonProcessBuilder()
    }
}

class DefaultDevDaemonProcessBuilder : DevDaemonProcessBuilder {
    override fun buildProcess(
        root: File,
        command: List<String>,
    ): ProcessBuilder {
        return ProcessBuilder(command)
            .directory(root)
            .redirectErrorStream(true)
    }
}
