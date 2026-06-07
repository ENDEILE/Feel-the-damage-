package dev.endeile.feelthedamage.wearable

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import dev.endeile.feelthedamage.data.ServerState
import dev.endeile.feelthedamage.shared.DamageBinaryCodec
import dev.endeile.feelthedamage.shared.DamageEvent
import dev.endeile.feelthedamage.shared.DamageProtocol
import dev.endeile.feelthedamage.shared.VibrationBinaryCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class WatchDamageRelay private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val messageClient get() = Wearable.getMessageClient(appContext)

    @Volatile
    private var cachedWatchNodeIds: List<String> = emptyList()

    private var monitoringJob: Job? = null
    private var keepAliveJob: Job? = null
    private var monitoringOwners = 0
    private var keepAliveOwners = 0

    fun sendDamage(event: DamageEvent, onResult: (delivered: Boolean) -> Unit = {}) {
        val nodeIds = cachedWatchNodeIds
        if (nodeIds.isNotEmpty()) {
            dispatchToNodes(nodeIds, event)
            onResult(true)
            return
        }

        scope.launch {
            refreshCachedNodes()
            val delivered = dispatchToNodes(cachedWatchNodeIds, event)
            withContext(Dispatchers.Main) {
                onResult(delivered)
            }
        }
    }

    fun sendTest(onResult: (delivered: Boolean) -> Unit = {}) {
        sendDamage(
            DamageEvent(
                player = "Steve",
                damage = 4f,
                baseDamage = 5f,
                blocked = false,
                sourceType = "mob",
                sourceId = "minecraft:zombie",
                durationMs = 120,
                amplitude = 180,
                timestamp = System.currentTimeMillis(),
            ),
            onResult,
        )
    }

    fun acquireConnectionMonitoring() {
        synchronized(this) {
            monitoringOwners++
            if (monitoringOwners == 1) {
                startConnectionMonitoringInternal()
            }
        }
    }

    fun releaseConnectionMonitoring() {
        synchronized(this) {
            monitoringOwners = maxOf(0, monitoringOwners - 1)
            if (monitoringOwners == 0) {
                stopConnectionMonitoringInternal()
            }
        }
    }

    fun acquireKeepAlive() {
        synchronized(this) {
            keepAliveOwners++
            if (keepAliveOwners == 1) {
                startKeepAliveInternal()
            }
        }
    }

    fun releaseKeepAlive() {
        synchronized(this) {
            keepAliveOwners = maxOf(0, keepAliveOwners - 1)
            if (keepAliveOwners == 0) {
                stopKeepAliveInternal()
            }
        }
    }

    fun warmConnection() {
        scope.launch {
            refreshCachedNodes()
            sendKeepAlive(cachedWatchNodeIds)
        }
    }

    private fun startConnectionMonitoringInternal() {
        monitoringJob?.cancel()
        warmConnection()
        monitoringJob = scope.launch {
            while (isActive) {
                refreshCachedNodes()
                withContext(Dispatchers.Main) {
                    ServerState.setWatchConnected(cachedWatchNodeIds.isNotEmpty())
                }
                delay(WATCH_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopConnectionMonitoringInternal() {
        monitoringJob?.cancel()
        monitoringJob = null
    }

    private fun startKeepAliveInternal() {
        keepAliveJob?.cancel()
        keepAliveJob = scope.launch {
            while (isActive) {
                if (cachedWatchNodeIds.isEmpty()) {
                    refreshCachedNodes()
                }
                sendKeepAlive(cachedWatchNodeIds)
                delay(KEEP_ALIVE_INTERVAL_MS)
            }
        }
    }

    private fun stopKeepAliveInternal() {
        keepAliveJob?.cancel()
        keepAliveJob = null
    }

    private suspend fun refreshCachedNodes() {
        cachedWatchNodeIds = getWatchNodes().map { it.id }
    }

    private fun sendKeepAlive(nodeIds: List<String>) {
        if (nodeIds.isEmpty()) {
            return
        }

        val payload = DamageBinaryCodec.encodeDurationMs(0)
        nodeIds.forEach { nodeId ->
            messageClient.sendMessage(nodeId, DamageProtocol.MESSAGE_PATH, payload)
        }
    }

    private fun dispatchToNodes(nodeIds: List<String>, event: DamageEvent): Boolean {
        if (nodeIds.isEmpty()) {
            Log.w(TAG, "No cached watch nodes")
            return false
        }

        val kind = when (event.vibrationKind) {
            "low_hp" -> VibrationBinaryCodec.KIND_LOW_HP
            "death" -> VibrationBinaryCodec.KIND_DEATH
            else -> VibrationBinaryCodec.KIND_DAMAGE
        }
        val payload = VibrationBinaryCodec.encode(kind, event.durationMs, event.amplitude)
        nodeIds.forEach { nodeId ->
            messageClient.sendMessage(nodeId, DamageProtocol.MESSAGE_PATH, payload)
                .addOnFailureListener { error ->
                    Log.w(TAG, "sendMessage failed for node $nodeId", error)
                }
        }
        Log.d(TAG, "Dispatched ${event.durationMs}ms vibration (${event.vibrationKind}) to ${nodeIds.size} node(s)")
        return true
    }

    private suspend fun getWatchNodes(): List<Node> {
        return try {
            val capabilityClient = Wearable.getCapabilityClient(appContext)
            val capability = capabilityClient
                .getCapability(DamageProtocol.CAPABILITY_WATCH, CapabilityClient.FILTER_REACHABLE)
                .await()
            capability.nodes.toList()
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to find watch nodes with FTD capability", exception)
            emptyList()
        }
    }

    companion object {
        private const val TAG = "WatchDamageRelay"
        private const val WATCH_POLL_INTERVAL_MS = 3_000L
        private const val KEEP_ALIVE_INTERVAL_MS = 750L

        @Volatile
        private var instance: WatchDamageRelay? = null

        fun getInstance(context: Context): WatchDamageRelay {
            val appContext = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: WatchDamageRelay(appContext).also { instance = it }
            }
        }
    }
}
