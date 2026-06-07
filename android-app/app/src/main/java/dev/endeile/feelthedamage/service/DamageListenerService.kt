package dev.endeile.feelthedamage.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import dev.endeile.feelthedamage.data.ServerState
import dev.endeile.feelthedamage.notification.ServiceNotificationHelper
import dev.endeile.feelthedamage.discovery.PhoneDiscoveryResponder
import dev.endeile.feelthedamage.server.DamageHttpServer
import dev.endeile.feelthedamage.util.NetworkUtils
import dev.endeile.feelthedamage.wearable.WatchDamageRelay
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DamageListenerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var discoveryResponder: PhoneDiscoveryResponder? = null

    private var httpServer: DamageHttpServer? = null
    private lateinit var serviceNotificationHelper: ServiceNotificationHelper
    private lateinit var watchDamageRelay: WatchDamageRelay

    override fun onCreate() {
        super.onCreate()
        serviceNotificationHelper = ServiceNotificationHelper(this)
        watchDamageRelay = WatchDamageRelay.getInstance(this)
        watchDamageRelay.acquireConnectionMonitoring()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startServer(intent.getIntExtra(EXTRA_PORT, ServerState.DEFAULT_PORT))
            ACTION_STOP -> stopServer()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        watchDamageRelay.releaseConnectionMonitoring()
        stopServer()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startServer(port: Int) {
        if (httpServer?.isAlive == true) {
            return
        }

        val lanIp = NetworkUtils.getLanIpAddress()
        val server = DamageHttpServer(
            port = port,
            onDamage = { event ->
                watchDamageRelay.sendDamage(event) { delivered ->
                    if (!delivered) {
                        ServerState.setError("Watch not connected — open the watch app once")
                    } else {
                        ServerState.clearError()
                    }
                }
                ServerState.recordDamage(event)
            },
            onError = { message ->
                ServerState.setError(message)
            },
        )

        try {
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            httpServer = server
            ServerState.setRunning(isRunning = true, lanIp = lanIp, port = port)

            val notification = serviceNotificationHelper.buildServiceNotification(port, lanIp)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    ServiceNotificationHelper.SERVICE_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(ServiceNotificationHelper.SERVICE_NOTIFICATION_ID, notification)
            }
            watchDamageRelay.warmConnection()
            watchDamageRelay.acquireKeepAlive()
            discoveryResponder = PhoneDiscoveryResponder(this, serviceScope).also { it.start(port) }
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to start HTTP server on port $port", exception)
            ServerState.setError(exception.message ?: "Failed to start server")
            ServerState.setRunning(isRunning = false, lanIp = lanIp, port = port)
            stopSelf()
        }
    }

    private fun stopServer() {
        discoveryResponder?.stop()
        discoveryResponder = null
        watchDamageRelay.releaseKeepAlive()
        httpServer?.stop()
        httpServer = null
        ServerState.setRunning(
            isRunning = false,
            lanIp = NetworkUtils.getLanIpAddress(),
            port = ServerState.uiState.value.port,
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val TAG = "DamageListenerService"

        const val ACTION_START = "dev.endeile.feelthedamage.action.START"
        const val ACTION_STOP = "dev.endeile.feelthedamage.action.STOP"
        const val EXTRA_PORT = "extra_port"

        fun start(context: Context, port: Int) {
            val intent = Intent(context, DamageListenerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, DamageListenerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
