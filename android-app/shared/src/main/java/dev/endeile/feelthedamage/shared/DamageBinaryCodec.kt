package dev.endeile.feelthedamage.shared

object DamageBinaryCodec {
    private const val VERSION: Byte = 1

    fun encodeDurationMs(durationMs: Int): ByteArray {
        val clamped = durationMs.coerceIn(0, 2000)
        return byteArrayOf(
            VERSION,
            ((clamped shr 24) and 0xFF).toByte(),
            ((clamped shr 16) and 0xFF).toByte(),
            ((clamped shr 8) and 0xFF).toByte(),
            (clamped and 0xFF).toByte(),
        )
    }

    fun decodeDurationMs(payload: ByteArray): Int? {
        if (payload.size != 5 || payload[0] != VERSION) {
            return null
        }
        return ((payload[1].toInt() and 0xFF) shl 24) or
            ((payload[2].toInt() and 0xFF) shl 16) or
            ((payload[3].toInt() and 0xFF) shl 8) or
            (payload[4].toInt() and 0xFF)
    }
}
