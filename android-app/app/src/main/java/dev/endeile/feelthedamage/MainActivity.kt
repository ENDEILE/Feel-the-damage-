package dev.endeile.feelthedamage

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.endeile.feelthedamage.data.ServerState
import dev.endeile.feelthedamage.ui.MainScreen
import dev.endeile.feelthedamage.ui.theme.FeelTheDamageTheme
import dev.endeile.feelthedamage.util.NetworkUtils
import dev.endeile.feelthedamage.wearable.WatchDamageRelay

class MainActivity : ComponentActivity() {

    private lateinit var watchDamageRelay: WatchDamageRelay

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        requestNotificationPermissionIfNeeded()

        if (packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)) {
            setContent {
                Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Wrong app on watch.\nInstall FTD Watch (wear module), not the phone app.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            return
        }

        watchDamageRelay = WatchDamageRelay.getInstance(this)
        watchDamageRelay.acquireConnectionMonitoring()

        val current = ServerState.uiState.value
        ServerState.setRunning(
            isRunning = current.isRunning,
            lanIp = NetworkUtils.getLanIpAddress(),
            port = current.port,
        )

        setContent {
            val uiState by ServerState.uiState.collectAsStateWithLifecycle()

            FeelTheDamageTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black,
                ) {
                    MainScreen(
                        uiState = uiState,
                        watchDamageRelay = watchDamageRelay,
                        onPortChange = ServerState::setPort,
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        if (::watchDamageRelay.isInitialized) {
            watchDamageRelay.releaseConnectionMonitoring()
        }
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
