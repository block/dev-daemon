package com.squareup.dev.daemon.configuration

import com.squareup.dev.daemon.location.GlobalScope
import com.squareup.dev.daemon.lock.LockFileFactory
import com.squareup.dev.daemon.model.ExecuteRequest
import com.squareup.dev.daemon.util.DevDaemonProcessBuilder
import com.squareup.dev.daemon.util.JobExecutor
import com.squareup.dev.daemon.util.JobStatus
import com.squareup.dev.daemon.util.JobStatusRegistry
import com.squareup.dev.daemon.util.ProcessExitCodeHandler
import com.squareup.dev.daemon.util.WorkingDirectoryExpander
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.slf4j.Logger

internal class JobExecutionConfiguration(
    private val logger: Logger,
    private val jobExecutor: JobExecutor,
    private val devDaemonProcessBuilder: DevDaemonProcessBuilder,
    private val registry: JobStatusRegistry,
    private val lockFileFactory: LockFileFactory,
    private val workingDirectoryExpander: WorkingDirectoryExpander,
    private val exitCodeHandler: ProcessExitCodeHandler,
) : Configuration<ExecuteRequest, GlobalScope> {
    override suspend fun applyFor(
        from: ExecuteRequest,
        to: GlobalScope,
    ): Status =
        CoroutineScope(Dispatchers.IO).async {
            val job = from.job
            val jobName = from.jobName
            val source = from.source
            val arguments = from.arguments
            val file = workingDirectoryExpander.expand(from.workingDirectory)

            logger.info("Executing job $job")
            logger.info("Job Name [$jobName] | Action [Start] | Source [$source]")
            val jobStatus = CompletableDeferred<Status>()

            val lockFile = lockFileFactory.find(jobName)
            val command =
                mutableListOf<String>().apply {
                    add(job)
                    addAll(arguments)
                    add("--source=${source.name}")
                }
            val process =
                devDaemonProcessBuilder.buildProcess(root = file, command = command).start()
            jobExecutor.executeJobInBackground(jobName, process, source) { jobId ->
                try {
                    lockFile.write(jobId)
                    process.inputStream.bufferedReader().use { reader ->
                        reader.lines().forEach { line -> logger.info(line) }
                    }
                    val code = process.waitFor()
                    exitCodeHandler.handleExitCode(code = code, jobId = jobId, job = job, jobName = jobName)
                    jobStatus.complete(Status.VALID)
                } catch (ex: Exception) {
                    logger.error("Failed to execute $job", ex)
                    registry.setStatus(jobId, jobName, JobStatus.Failed, null)
                    jobStatus.complete(Status.ERROR)
                } finally {
                    lockFile.deleteIfExists()
                }
            }
            jobStatus.await()
        }.await()
}
