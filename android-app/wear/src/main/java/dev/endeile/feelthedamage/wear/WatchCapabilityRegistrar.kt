package dev.endeile.feelthedamage.wear

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Wearable
import dev.endeile.feelthedamage.shared.DamageProtocol

object WatchCapabilityRegistrar {
    private const val TAG = "WatchCapabilityRegistrar"

    fun register(context: Context) {
        Wearable.getCapabilityClient(context.applicationContext)
            .addLocalCapability(DamageProtocol.CAPABILITY_WATCH)
            .addOnSuccessListener {
                Log.d(TAG, "Watch capability registered")
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Failed to register watch capability", error)
            }
    }
}
