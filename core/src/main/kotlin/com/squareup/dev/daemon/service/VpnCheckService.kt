package com.squareup.dev.daemon.service

/**
 * Checks whether the user's VPN connection is active.
 * Jobs are skipped if the VPN is not connected.
 *
 * Concrete implementations should be provided via [com.squareup.dev.daemon.DaemonPlugin].
 */
interface VpnCheckService {
    fun isConnected(): Boolean
}
