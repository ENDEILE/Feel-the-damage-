package dev.endeile.feelthedamage.shared

object VibrationBinaryCodec {
    const val VERSION: Byte = 2

    const val KIND_PING: Int = 0
    const val KIND_DAMAGE: Int = 1
    const val KIND_LOW_HP: Int = 2
    const val KIND_DEATH: Int = 3

    fun encode(kind: Int, durationMs: Int, amplitude: Int): ByteArray {
        val clampedDuration = durationMs.coerceIn(0, 2000)
        val clampedAmplitude = amplitude.coerceIn(1, 255)
        return byteArrayOf(
            VERSION,
            kind.coerceIn(0, 255).toByte(),
            clampedAmplitude.toByte(),
            ((clampedDuration shr 24) and 0xFF).toByte(),
            ((clampedDuration shr 16) and 0xFF).toByte(),
            ((clampedDuration shr 8) and 0xFF).toByte(),
            (clampedDuration and 0xFF).toByte(),
        )
    }

    data class DecodedVibration(
        val kind: Int,
        val durationMs: Int,
        val amplitude: Int,
    )

    fun decode(payload: ByteArray): DecodedVibration? {
        if (payload.isEmpty()) {
            return null
        }

        if (payload[0].toInt() == 1 && payload.size == 5) {
            val durationMs = DamageBinaryCodec.decodeDurationMs(payload) ?: return null
            val kind = if (durationMs <= 0) KIND_PING else KIND_DAMAGE
            return DecodedVibration(kind, durationMs, 128)
        }

        if (payload[0] != VERSION || payload.size != 7) {
            return null
        }

        val durationMs = ((payload[3].toInt() and 0xFF) shl 24) or
            ((payload[4].toInt() and 0xFF) shl 16) or
            ((payload[5].toInt() and 0xFF) shl 8) or
            (payload[6].toInt() and 0xFF)

        return DecodedVibration(
            kind = payload[1].toInt() and 0xFF,
            durationMs = durationMs,
            amplitude = payload[2].toInt() and 0xFF,
        )
    }
}
