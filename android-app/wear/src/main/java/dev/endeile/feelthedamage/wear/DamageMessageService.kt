package dev.endeile.feelthedamage.wear

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import dev.endeile.feelthedamage.shared.DamageEvent
import dev.endeile.feelthedamage.shared.DamageProtocol
import dev.endeile.feelthedamage.shared.VibrationBinaryCodec
import kotlinx.serialization.json.Json

class DamageMessageService : WearableListenerService() {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != DamageProtocol.MESSAGE_PATH) {
            return
        }

        try {
            val decoded = VibrationBinaryCodec.decode(messageEvent.data)
            if (decoded != null) {
                if (decoded.durationMs <= 0 || decoded.kind == VibrationBinaryCodec.KIND_PING) {
                    return
                }
                WatchVibrator.vibrate(this, decoded.durationMs, decoded.amplitude)
                Log.d(TAG, "Vibrated kind=${decoded.kind} ${decoded.durationMs}ms amp=${decoded.amplitude}")
                return
            }

            val event = json.decodeFromString<DamageEvent>(messageEvent.data.decodeToString())
            if (event.durationMs <= 0) {
                return
            }

            WatchVibrator.vibrate(this, event.durationMs, event.amplitude)
            Log.d(TAG, "Vibrated for ${event.durationMs}ms amp=${event.amplitude}")
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to handle damage message", exception)
        }
    }

    companion object {
        private const val TAG = "DamageMessageService"
    }
}
