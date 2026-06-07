package dev.endeile.feelthedamage.wear

import android.app.Application

class FeelTheDamageWearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        WatchCapabilityRegistrar.register(this)
        WatchVibrator.prepare(this)
    }
}
