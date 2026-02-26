package com.squareup.dev.daemon.service

import com.squareup.dev.daemon.catalog.DaemonJob
import com.squareup.dev.daemon.util.isRoleValid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.quartz.CronExpression
import org.slf4j.Logger
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import kotlin.random.Random

class PeriodicJobService(
    private val logger: Logger,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val rolesService: RolesService,
) {
    private val activeJobs = mutableListOf<ActiveCronJob>()

    fun scheduleJobs(
        jobs: List<DaemonJob>,
        port: Int,
    ) {
        jobs.forEach { job ->
            if (isJobQualifiedToBeScheduled(job)) {
                scheduleJob(job.id, requireNotNull(job.cronSchedule), job.maxScheduleDelaySeconds, port)
            } else {
                logger.info("Periodic Job : [${job.id}] is not qualified to be scheduled")
            }
        }
    }

    fun handleJob(
        daemonJob: DaemonJob,
        port: Int,
    ) {
        if (!isJobQualifiedToBeScheduled(daemonJob)) {
            logger.info("Periodic Job : [${daemonJob.id}] is not qualified to be scheduled")
            removeJob(daemonJob)
            return
        }

        val currentActiveJob = activeJobs.find { it.id == daemonJob.id }
        when (currentActiveJob) {
            null -> {
                scheduleJob(
                    daemonJob.id,
                    requireNotNull(daemonJob.cronSchedule),
                    daemonJob.maxScheduleDelaySeconds,
                    port,
                )
            }
            else -> {
                if (currentActiveJob.cronSchedule != daemonJob.cronSchedule ||
                    currentActiveJob.maxScheduleDelaySeconds != daemonJob.maxScheduleDelaySeconds
                ) {
                    removeJob(daemonJob)
                    scheduleJob(
                        daemonJob.id,
                        requireNotNull(daemonJob.cronSchedule),
                        daemonJob.maxScheduleDelaySeconds,
                        port,
                    )
                }
            }
        }
    }

    fun resetJobs(
        jobs: List<DaemonJob>,
        port: Int,
    ) {
        jobs.forEach {
            removeJob(it)
        }
        scheduleJobs(jobs, port)
    }

    private fun removeJob(daemonJob: DaemonJob) {
        val activeJob = activeJobs.find { it.id == daemonJob.id }
        activeJob?.let {
            logger.info(
                "Periodic Job : [${daemonJob.id}] removed",
            )
            activeJob.job.cancel()
            activeJobs.remove(activeJob)
        }
    }

    private fun scheduleJob(
        id: String,
        cronSchedule: String,
        maxScheduleDelaySeconds: Int?,
        port: Int,
    ) {
        try {
            val cronExpression = CronExpression(cronSchedule)

            val job =
                scope.launch {
                    while (true) {
                        val now = Date()
                        val nextRunTime = cronExpression.getNextValidTimeAfter(now)

                        if (nextRunTime != null) {
                            val delayMillis =
                                nextRunTime.time - now.time +
                                    // Add random delay up to maxScheduleDelaySeconds
                                    (maxScheduleDelaySeconds?.let { Random.nextInt(it) * 1000L } ?: 0L)
                            if (delayMillis > 0) {
                                delay(delayMillis)
                            }

                            try {
                                postToEndpoint(id, port)
                                logger.info(
                                    "Executing periodic job [$id] with cron schedule $cronSchedule " +
                                        "and max delay $maxScheduleDelaySeconds seconds",
                                )
                                // Update last run time after successful execution
                                activeJobs.find { it.id == id }?.lastRunTime = now
                            } catch (e: Exception) {
                                logger.error("Failed to execute periodic job [$id]", e)
                            }
                        }
                    }
                }
            logger.info("Periodic Job : [$id] added with cron schedule $cronSchedule and max delay $maxScheduleDelaySeconds seconds")
            activeJobs.add(
                ActiveCronJob(id, cronSchedule, maxScheduleDelaySeconds, job),
            )
        } catch (e: Exception) {
            logger.error("Periodic Job : [$id] failed to schedule with cron schedule $cronSchedule", e)
        }
    }

    fun handleMissedJobs(port: Int) {
        activeJobs.forEach { activeJob ->
            try {
                val cronExpression = CronExpression(activeJob.cronSchedule)
                val now = Date()
                val lastRun = activeJob.lastRunTime

                // Find all missed execution times
                val missedExecutions = mutableListOf<Date>()
                var nextTime = cronExpression.getNextValidTimeAfter(lastRun)

                while (nextTime != null && nextTime.before(now)) {
                    missedExecutions.add(nextTime)
                    nextTime = cronExpression.getNextValidTimeAfter(nextTime)
                }

                if (missedExecutions.isNotEmpty()) {
                    logger.info("Found ${missedExecutions.size} missed executions for job [${activeJob.id}]")
                    val latestMissedExecution = missedExecutions.last()

                    try {
                        postToEndpoint(activeJob.id, port)
                        logger.info("Executed missed job [${activeJob.id}] for scheduled time $latestMissedExecution")
                        activeJob.lastRunTime = latestMissedExecution
                    } catch (e: Exception) {
                        logger.error("Failed to execute missed job [${activeJob.id}] for time $latestMissedExecution", e)
                    }
                }
            } catch (e: Exception) {
                logger.error("Error handling missed jobs for [${activeJob.id}]", e)
            }
        }
    }

    private fun isJobQualifiedToBeScheduled(daemonJob: DaemonJob): Boolean {
        val roles = rolesService.getRoles()
        return daemonJob.enabled &&
            daemonJob.cronSchedule?.isNotEmpty() ?: false &&
            isRoleValid(daemonJob.registryRoles, roles.map { it.slug })
    }

    private fun postToEndpoint(
        id: String,
        port: Int,
    ) {
        val url = URL("http://localhost:$port/execute/$id?source=OnCronSchedule")
        with(url.openConnection() as HttpURLConnection) {
            requestMethod = "POST"
            connectTimeout = 1000
            readTimeout = 1000

            try {
                val code = responseCode
                val message = responseMessage
                logger.info("Request to '$id' completed with code $code and message: $message")
            } catch (e: Exception) {
                logger.error("Error calling '$url'", e)
            } finally {
                disconnect()
            }
        }
    }
}

data class ActiveCronJob(
    val id: String,
    val cronSchedule: String,
    val maxScheduleDelaySeconds: Int?,
    val job: Job,
    var lastRunTime: Date = Date(),
)
