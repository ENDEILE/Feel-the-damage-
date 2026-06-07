package dev.endeile.feelthedamage.wear

import android.os.Bundle
import android.widget.Button
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        WatchCapabilityRegistrar.register(this)

        findViewById<Button>(R.id.testVibrationButton).setOnClickListener {
            WatchVibrator.vibrateTest(this)
        }
    }
}
