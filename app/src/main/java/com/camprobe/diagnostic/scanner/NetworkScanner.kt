package com.camprobe.diagnostic.scanner

import com.camprobe.diagnostic.domain.model.NetworkScanProgress
import com.camprobe.diagnostic.domain.model.PortState
import com.camprobe.diagnostic.util.Ipv4Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

data class DiscoveredHost(
    val ip: String,
    val mac: String?,
    val openPorts: List<Int>,
    val seenInArp: Boolean,
    val onvifDiscovered: Boolean,
    val advertisedScopes: String? = null
)

data class NetworkDiscoveryResult(
    val snapshot: LocalNetworkSnapshot,
    val hosts: List<DiscoveredHost>,
    val arpEntries: Int
)

object NetworkScanner {
    val DISCOVERY_PORTS = listOf(80, 443, 554, 8554, 8000, 8080, 8443, 8899, 34567, 37777, 5000, 5001)
    private const val DISCOVERY_TIMEOUT_MS = 320
    private const val HOST_CONCURRENCY = 24

    suspend fun discover(
        snapshot: LocalNetworkSnapshot,
        onProgress: (NetworkScanProgress) -> Unit = {}
    ): NetworkDiscoveryResult = withContext(Dispatchers.IO) {
        val phoneIp = snapshot.phoneIp ?: return@withContext NetworkDiscoveryResult(snapshot, emptyList(), 0)
        val allHosts = Ipv4Utils.hostsInRange(phoneIp, snapshot.prefixLength).filter { it != phoneIp }
        if (allHosts.isEmpty()) return@withContext NetworkDiscoveryResult(snapshot, emptyList(), 0)
        val arp = LocalNetworkProvider.readArpTable()
        val arpInRange = allHosts.filter { arp.containsKey(it) }
        val total = allHosts.size
        val done = AtomicInteger(0)
        val live = AtomicInteger(0)
        onProgress(NetworkScanProgress(0, total, live.get(), "Explorando ${snapshot.subnetCidr ?: "red local"} (máx. /24)…"))

        val semaphore = Semaphore(HOST_CONCURRENCY)
        val onvifDeferred = async { OnvifProbe.discover(phoneIp, timeoutMs = 3000) }
        val hostResults = coroutineScope {
            allHosts.map { host ->
                async {
                    val outcomes = semaphore.withPermit {
                        PortScanner.scanTcp(host, DISCOVERY_PORTS, DISCOVERY_TIMEOUT_MS, concurrency = 4)
                    }
                    val open = outcomes.filter { it.state == PortState.OPEN }.map { it.port }.sorted()
                    val inArp = arp.containsKey(host)
                    val hostLive = open.isNotEmpty() || inArp
                    if (hostLive) live.incrementAndGet()
                    val completed = done.incrementAndGet()
                    if (completed % 8 == 0 || completed == total || hostLive) {
                        onProgress(
                            NetworkScanProgress(
                                completed, total, live.get(),
                                "Explorando hosts: $completed/$total · dispositivos vistos: ${live.get()}"
                            )
                        )
                    }
                    host to open
                }
            }.awaitAll()
        }
        val onvifDevices = try {
            onvifDeferred.await()
        } catch (_: Exception) {
            emptyList()
        }
        val onvifByIp = onvifDevices.groupBy { it.sourceIp }
        val allIps = hostResults
            .filter { (ip, openPorts) -> openPorts.isNotEmpty() || arp.containsKey(ip) }
            .map { it.first }
            .toMutableSet()
        onvifDevices.forEach { device ->
            if (device.sourceIp in allHosts) allIps.add(device.sourceIp)
            device.xaddrs.forEach { url ->
                val host = runCatching { java.net.URL(url).host }.getOrNull()
                if (host != null && host in allHosts) allIps.add(host)
            }
        }
        val openByHost = hostResults.toMap()
        val hosts = allIps.map { ip ->
            val matches = onvifByIp[ip].orEmpty()
            DiscoveredHost(
                ip = ip,
                mac = arp[ip],
                openPorts = openByHost[ip].orEmpty(),
                seenInArp = arp.containsKey(ip),
                onvifDiscovered = matches.isNotEmpty(),
                advertisedScopes = matches.mapNotNull { it.scopes }.joinToString(" | ").takeIf { it.isNotBlank() }
            )
        }.sortedWith(compareBy({ Ipv4Utils.parse(it.ip) ?: Long.MAX_VALUE }))
        onProgress(
            NetworkScanProgress(
                total, total, hosts.size,
                "Descubrimiento completado: ${hosts.size} dispositivo(s) local(es)."
            )
        )
        NetworkDiscoveryResult(snapshot, hosts, arp.size)
    }
}
