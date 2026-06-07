package dev.endeile.feelthedamage.shared

import kotlinx.serialization.Serializable

@Serializable
data class HealthResponse(
    val status: String = "ok",
    val app: String = "feel-the-damage",
)
