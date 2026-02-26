package com.squareup.dev.daemon.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.slf4j.Logger
import java.awt.Desktop
import java.awt.desktop.SystemSleepEvent
import java.awt.desktop.SystemSleepListener
import java.util.concurrent.TimeUnit

interface SystemSleepService {
    fun registerSystemSleepListener(onAwake: () -> Unit)

    companion object {
        fun create(
            vpnCheck: VpnCheckService,
            logger: Logger,
            desktop: Desktop,
        ): SystemSleepService =
            DefaultSystemSleepService(
                scope = CoroutineScope(Dispatchers.IO),
                vpnCheck = vpnCheck,
                logger = logger,
                desktop = desktop,
            )
    }
}

class DefaultSystemSleepService(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val vpnCheck: VpnCheckService,
    private val logger: Logger,
    private val desktop: Desktop,
) : SystemSleepService {
    private var keepAliveJob: Job? = null

    override fun registerSystemSleepListener(onAwake: () -> Unit) {
        desktop.addAppEventListener(
            object : SystemSleepListener {
                override fun systemAwoke(e: SystemSleepEvent?) {
                    handleSystemAwoke(onAwake)
                }

                override fun systemAboutToSleep(e: SystemSleepEvent?) {
                    handleSystemAboutToSleep()
                }
            },
        )
    }

    private fun handleSystemAwoke(onAwake: () -> Unit) {
        // cancel any previous job just in case
        keepAliveJob?.cancel()

        logger.info("SystemSleepListener - System awake")
        keepAliveJob =
            scope.launch {
                // wait few minutes to give machine some time to connect to internet
                delay(TimeUnit.MINUTES.toMillis(3))
                while (!vpnCheck.isConnected()) {
                    delay(TimeUnit.MINUTES.toMillis(1)) // wait 1 minute
                }
                onAwake()
            }
    }

    private fun handleSystemAboutToSleep() {
        logger.info("SystemSleepListener - System about to sleep")
        keepAliveJob?.cancel()
        keepAliveJob = null
    }
}
