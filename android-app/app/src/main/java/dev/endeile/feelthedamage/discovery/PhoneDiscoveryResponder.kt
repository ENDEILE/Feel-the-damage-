package dev.endeile.feelthedamage.discovery

import android.content.Context
import android.util.Log
import dev.endeile.feelthedamage.shared.DiscoveryMessage
import dev.endeile.feelthedamage.shared.DiscoveryProtocol
import dev.endeile.feelthedamage.util.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class PhoneDiscoveryResponder(
    private val appContext: Context,
    private val scope: CoroutineScope,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var job: Job? = null
    private var serverPort: Int = 0

    fun start(port: Int) {
        if (job?.isActive == true && serverPort == port) {
            return
        }
        stop()
        serverPort = port
        job = scope.launch(Dispatchers.IO) {
            runResponder(port)
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        serverPort = 0
    }

    private fun runResponder(port: Int) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket(DiscoveryProtocol.UDP_PORT)
            socket.broadcast = true
            socket.reuseAddress = true
            Log.d(TAG, "Discovery responder listening on UDP ${DiscoveryProtocol.UDP_PORT}")

            val buffer = ByteArray(512)
            while (scope.isActive) {
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val message = packet.data.decodeToString(0, packet.length)
                val request = runCatching { json.decodeFromString<DiscoveryMessage>(message) }.getOrNull()
                    ?: continue

                if (request.type != DiscoveryProtocol.TYPE_DISCOVER ||
                    request.app != "feel-the-damage"
                ) {
                    continue
                }

                val lanIp = NetworkUtils.getLanIpAddress()
                val response = json.encodeToString(
                    DiscoveryMessage(
                        type = DiscoveryProtocol.TYPE_ANNOUNCE,
                        app = "feel-the-damage",
                        port = port,
                        host = lanIp,
                    ),
                )
                val responseBytes = response.toByteArray(Charsets.UTF_8)
                val responsePacket = DatagramPacket(
                    responseBytes,
                    responseBytes.size,
                    packet.address,
                    packet.port,
                )
                socket.send(responsePacket)
                Log.d(TAG, "Discovery announce sent to ${packet.address.hostAddress}:${packet.port}")
            }
        } catch (exception: Exception) {
            if (scope.isActive) {
                Log.w(TAG, "Discovery responder stopped", exception)
            }
        } finally {
            socket?.close()
        }
    }

    companion object {
        private const val TAG = "PhoneDiscoveryResponder"
    }
}
