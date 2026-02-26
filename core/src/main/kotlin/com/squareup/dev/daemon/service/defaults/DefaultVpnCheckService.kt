package com.squareup.dev.daemon.service.defaults

import com.squareup.dev.daemon.service.VpnCheckService

/**
 * A default [VpnCheckService] that always reports VPN as connected.
 */
class DefaultVpnCheckService : VpnCheckService {
    override fun isConnected(): Boolean = true
}
