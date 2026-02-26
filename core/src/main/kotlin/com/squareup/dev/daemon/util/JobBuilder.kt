package com.squareup.dev.daemon.util

interface JobBuilder {
    fun build(
        jobName: String,
        jobDirectory: String,
    ): String

    companion object {
        fun create(workingDirectoryExpander: WorkingDirectoryExpander): JobBuilder = DefaultJobBuilder(workingDirectoryExpander)
    }
}

internal class DefaultJobBuilder(
    private val workingDirectoryExpander: WorkingDirectoryExpander,
) : JobBuilder {
    override fun build(
        jobName: String,
        jobDirectory: String,
    ): String {
        val sb = StringBuilder()
        val fullJobDir = workingDirectoryExpander.expand(jobDirectory)
        sb.apply {
            append(fullJobDir)
            append("/")
            append(jobName)
        }
        return sb.toString()
    }
}
