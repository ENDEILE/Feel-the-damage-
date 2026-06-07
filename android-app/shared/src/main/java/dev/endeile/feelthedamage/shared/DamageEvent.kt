package dev.endeile.feelthedamage.shared

import kotlinx.serialization.Serializable

@Serializable
data class DamageEvent(
    val player: String,
    val damage: Float,
    val baseDamage: Float,
    val blocked: Boolean,
    val sourceType: String,
    val sourceId: String,
    val durationMs: Int,
    val amplitude: Int = 128,
    val vibrationKind: String = "damage",
    val timestamp: Long,
)
