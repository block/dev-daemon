@file:JvmName("SampleDevDaemon")

package com.block.devdaemon.sample

import com.squareup.dev.daemon.startDevDaemon

fun main(vararg args: String) {
    startDevDaemon(*args)
}
