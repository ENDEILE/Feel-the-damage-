package dev.endeile.feelthedamage.wear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WatchBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }
        WatchCapabilityRegistrar.register(context)
    }
}
