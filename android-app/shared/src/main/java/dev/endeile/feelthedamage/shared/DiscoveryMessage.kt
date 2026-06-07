package dev.endeile.feelthedamage.shared

import kotlinx.serialization.Serializable

@Serializable
data class DiscoveryMessage(
    val type: String,
    val app: String = "feel-the-damage",
    val port: Int = 8787,
    val host: String? = null,
)
