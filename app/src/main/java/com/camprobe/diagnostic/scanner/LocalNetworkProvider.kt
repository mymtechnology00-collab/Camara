package com.camprobe.diagnostic.scanner

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import com.camprobe.diagnostic.util.Ipv4Utils
import java.io.File
import java.net.Inet4Address

data class LocalNetworkSnapshot(
    val ssid: String? = null,
    val phoneIp: String? = null,
    val prefixLength: Int = 24,
    val subnetCidr: String? = null,
    val gateway: String? = null,
    val interfaceName: String? = null,
    val wifiConnected: Boolean = false,
    val error: String? = null
) {
    val isValid: Boolean get() = error == null && phoneIp != null
}

object LocalNetworkProvider {
    fun snapshot(context: Context): LocalNetworkSnapshot {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val network = cm?.activeNetwork
            ?: return LocalNetworkSnapshot(error = "No hay una red activa. Conéctate a la Wi-Fi local de la cámara.")
        val caps = cm.getNetworkCapabilities(network)
        val lp = cm.getLinkProperties(network)
        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        if (!hasWifi && !hasEthernet) {
            return LocalNetworkSnapshot(
                wifiConnected = false,
                error = "La conexión activa no es Wi-Fi ni Ethernet local. Conéctate a la red local de la cámara."
            )
        }
        val link = lp?.linkAddresses?.firstOrNull {
            it.address is Inet4Address && !it.address.isLoopbackAddress && Ipv4Utils.isUsableUnicast(it.address.hostAddress ?: "")
        } ?: return LocalNetworkSnapshot(
            wifiConnected = hasWifi,
            error = "No se pudo obtener una dirección IPv4 local. Revisa la conexión Wi-Fi."
        )
        val ip = link.address.hostAddress ?: return LocalNetworkSnapshot(error = "Dirección IPv4 local no disponible.")
        // El ámbito de trabajo nunca supera una /24, aunque la red real sea mayor (p. ej. /16).
        val prefix = Ipv4Utils.effectiveScanPrefix(link.prefixLength)
        val gateway = lp.routes.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
        val subnet = Ipv4Utils.networkAddress(ip, prefix)?.let { "$it/$prefix" }
        val ssid = if (hasWifi) readSsid(context) else null
        return LocalNetworkSnapshot(
            ssid = ssid,
            phoneIp = ip,
            prefixLength = prefix,
            subnetCidr = subnet,
            gateway = gateway,
            interfaceName = lp.interfaceName,
            wifiConnected = hasWifi,
            error = null
        )
    }

    private fun readSsid(context: Context): String? {
        return try {
            @Suppress("DEPRECATION")
            val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
            @Suppress("DEPRECATION")
            val raw = wifiManager?.connectionInfo?.ssid
            raw?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" && it != "0x" }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    /** La tabla ARP del kernel suele ser legible; si Android la restringe se devuelve un mapa vacío. */
    fun readArpTable(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        try {
            val file = File("/proc/net/arp")
            if (!file.canRead()) return result
            file.readLines().drop(1).forEach { line ->
                val cols = line.trim().split(Regex("\\s+"))
                if (cols.size >= 4) {
                    val ip = cols[0]
                    val flags = cols[2]
                    val mac = cols[3].uppercase()
                    if (flags != "0x0" && mac != "00:00:00:00:00:00" && Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$").matches(mac)) {
                        result[ip] = mac
                    }
                }
            }
        } catch (_: Exception) {
            // Limitación de Android: no se dispone de MAC para todos los vecinos.
        }
        return result
    }

    fun localGatewayMismatch(targetIp: String, snapshot: LocalNetworkSnapshot): String? {
        val phoneIp = snapshot.phoneIp ?: return "No hay IP local."
        if (!Ipv4Utils.isSameSubnet(phoneIp, targetIp, snapshot.prefixLength)) {
            return "La IP $targetIp no está en la subred local del teléfono (${snapshot.subnetCidr ?: "?"}). Por seguridad solo se analizan dispositivos locales autorizados."
        }
        return null
    }
}
