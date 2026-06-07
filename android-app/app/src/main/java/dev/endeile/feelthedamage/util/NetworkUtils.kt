package dev.endeile.feelthedamage.util

import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtils {
    fun getLanIpAddress(): String? {
        return NetworkInterface.getNetworkInterfaces()
            .asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.asSequence() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { address ->
                val host = address.hostAddress
                if (host.isNullOrBlank() || address.isLoopbackAddress || address.isLinkLocalAddress) {
                    null
                } else {
                    host
                }
            }
            .firstOrNull { !it.startsWith("169.254.") }
    }

    fun formatSource(sourceId: String): String {
        val id = sourceId.substringAfterLast(':')
        return id.replace('_', ' ')
    }
}
