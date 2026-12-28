package com.camprobe.diagnostic.data.prefs

import android.content.Context
import com.camprobe.diagnostic.util.PortListParser
import com.camprobe.diagnostic.util.PortParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("camprobe_settings", Context.MODE_PRIVATE)

    private val _authorizedUse = MutableStateFlow(prefs.getBoolean(KEY_AUTHORIZED, false))
    val authorizedUse: StateFlow<Boolean> = _authorizedUse.asStateFlow()

    private val _tcpPortsCsv = MutableStateFlow(prefs.getString(KEY_TCP_PORTS, PortListParser.defaultCsv()) ?: PortListParser.defaultCsv())
    val tcpPortsCsv: StateFlow<String> = _tcpPortsCsv.asStateFlow()

    private val _tcpTimeoutMs = MutableStateFlow(prefs.getInt(KEY_TIMEOUT, PortListParser.DEFAULT_TIMEOUT_MS))
    val tcpTimeoutMs: StateFlow<Int> = _tcpTimeoutMs.asStateFlow()

    var activeSessionId: Long
        get() = prefs.getLong(KEY_ACTIVE_SESSION, 0L)
        set(value) = prefs.edit().putLong(KEY_ACTIVE_SESSION, value).apply()

    var lastSelectedDeviceId: Long?
        get() = prefs.getLong(KEY_SELECTED_DEVICE, 0L).takeIf { it > 0L }
        set(value) = prefs.edit().putLong(KEY_SELECTED_DEVICE, value ?: 0L).apply()

    fun setAuthorizedUse(value: Boolean) {
        prefs.edit().putBoolean(KEY_AUTHORIZED, value).apply()
        _authorizedUse.value = value
    }

    fun saveTcpPorts(csv: String): PortParseResult {
        val parsed = PortListParser.parse(csv)
        if (parsed.error == null) {
            val normalized = parsed.ports.joinToString(", ")
            prefs.edit().putString(KEY_TCP_PORTS, normalized).apply()
            _tcpPortsCsv.value = normalized
        }
        return parsed
    }

    fun resetTcpPorts() {
        saveTcpPorts(PortListParser.defaultCsv())
    }

    fun saveTcpTimeout(ms: Int) {
        val clamped = ms.coerceIn(200, 3000)
        prefs.edit().putInt(KEY_TIMEOUT, clamped).apply()
        _tcpTimeoutMs.value = clamped
    }

    fun currentPorts(): List<Int> = PortListParser.parse(_tcpPortsCsv.value).ports

    private companion object {
        const val KEY_AUTHORIZED = "authorized_use"
        const val KEY_ACTIVE_SESSION = "active_session_id"
        const val KEY_SELECTED_DEVICE = "selected_device_id"
        const val KEY_TCP_PORTS = "tcp_ports_csv"
        const val KEY_TIMEOUT = "tcp_timeout_ms"
    }
}
