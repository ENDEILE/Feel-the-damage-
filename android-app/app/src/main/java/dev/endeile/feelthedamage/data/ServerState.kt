package dev.endeile.feelthedamage.data

import dev.endeile.feelthedamage.shared.DamageEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val DEFAULT_PORT = 8787

data class ServerUiState(
    val isRunning: Boolean = false,
    val port: Int = DEFAULT_PORT,
    val lanIp: String? = null,
    val watchConnected: Boolean = false,
    val requestCount: Int = 0,
    val lastDamage: DamageEvent? = null,
    val lastError: String? = null,
)

object ServerState {
    const val DEFAULT_PORT = 8787

    private val _uiState = MutableStateFlow(ServerUiState())
    val uiState: StateFlow<ServerUiState> = _uiState.asStateFlow()

    fun setRunning(isRunning: Boolean, lanIp: String?, port: Int) {
        _uiState.update {
            it.copy(
                isRunning = isRunning,
                lanIp = lanIp,
                port = port,
                lastError = if (isRunning) null else it.lastError,
            )
        }
    }

    fun setPort(port: Int) {
        _uiState.update { it.copy(port = port) }
    }

    fun setWatchConnected(connected: Boolean) {
        _uiState.update { it.copy(watchConnected = connected) }
    }

    fun recordDamage(event: DamageEvent) {
        _uiState.update {
            it.copy(
                requestCount = it.requestCount + 1,
                lastDamage = event,
                lastError = null,
            )
        }
    }

    fun setError(message: String) {
        _uiState.update { it.copy(lastError = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(lastError = null) }
    }
}
