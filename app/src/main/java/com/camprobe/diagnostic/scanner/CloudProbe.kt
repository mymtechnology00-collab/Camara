package com.camprobe.diagnostic.scanner

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.camprobe.diagnostic.domain.model.PortState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.net.InetAddress
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

@Serializable
data class DnsObservation(
    val domain: String,
    val addresses: List<String> = emptyList(),
    val error: String? = null,
    val elapsedMs: Long? = null
)

@Serializable
data class CloudPortCheck(
    val port: Int,
    val state: String,
    val responseTimeMs: Long? = null
)

data class CloudCapture(
    val internetAvailable: Boolean,
    val dnsResults: List<DnsObservation>,
    val localServices: List<CloudPortCheck>,
    val rtspResponded: Boolean,
    val summary: String
)

object CloudProbe {
    suspend fun capture(
        context: Context,
        snapshot: LocalNetworkSnapshot,
        targetHost: String,
        domainsRaw: String,
        tcpPorts: List<Int>,
        timeoutMs: Int
    ): CloudCapture = withContext(Dispatchers.IO) {
        val internet = isInternetValidated(context)
        val domains = domainsRaw.split(Regex("[,\\s;]+"))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .filter { Regex("^[a-z0-9]([a-z0-9.-]{0,251}[a-z0-9])?$").matches(it) && it.contains('.') }
            .take(8)
        val dns = resolveDomainsBounded(domains)
        val host = targetHost
        val localServices: List<CloudPortCheck>
        var rtspResponded = false
        if (host != null && tcpPorts.isNotEmpty()) {
            val outcomes = PortScanner.scanTcp(
                host = host,
                ports = tcpPorts,
                timeoutMs = timeoutMs.coerceAtMost(800),
                concurrency = 16
            )
            localServices = outcomes.map { CloudPortCheck(it.port, it.state.name, it.responseTimeMs) }
            val rtspCandidates = outcomes.filter {
                it.state == PortState.OPEN && it.port in listOf(554, 8554, 10554, 15554)
            }
            for (candidate in rtspCandidates) {
                val rtsp = RtspProbe.probe(host, candidate.port, method = "OPTIONS", timeoutMs = 1300)
                if (rtsp.responded) {
                    rtspResponded = true
                    break
                }
            }
        } else {
            localServices = emptyList()
        }
        val open = localServices.filter { it.state == PortState.OPEN.name }.map { it.port }
        val summary = buildString {
            append("Internet validado por el sistema: ").append(if (internet) "sí" else "no")
            append(" · Servicios locales del dispositivo ($host) abiertos: ").append(if (open.isEmpty()) "ninguno" else open.joinToString(", "))
            append(" · RTSP local respondió: ").append(if (rtspResponded) "sí" else "no")
        }
        CloudCapture(internet, dns, localServices, rtspResponded, summary)
    }

    private fun resolveDomainsBounded(domains: List<String>): List<DnsObservation> {
        if (domains.isEmpty()) return emptyList()
        val started = System.currentTimeMillis()
        val futures = domains.map { domain ->
            domain to DNS_EXECUTOR.submit(Callable { resolveBlocking(domain) })
        }
        return futures.map { (domain, future) ->
            val elapsed = System.currentTimeMillis() - started
            val remaining = (3000L - elapsed).coerceAtLeast(150L)
            try {
                future.get(remaining, TimeUnit.MILLISECONDS)
            } catch (_: TimeoutException) {
                future.cancel(true)
                DnsObservation(domain, emptyList(), "Tiempo de espera DNS agotado (3 s en total)", System.currentTimeMillis() - started)
            } catch (e: Exception) {
                DnsObservation(domain, emptyList(), e.message?.take(120) ?: "Error DNS", System.currentTimeMillis() - started)
            }
        }
    }

    private fun resolveBlocking(domain: String): DnsObservation {
        val start = System.currentTimeMillis()
        return try {
            val addresses = InetAddress.getAllByName(domain).mapNotNull { it.hostAddress }.distinct()
            DnsObservation(domain, addresses, null, System.currentTimeMillis() - start)
        } catch (e: Exception) {
            DnsObservation(domain, emptyList(), e.message?.take(120) ?: "Error DNS", System.currentTimeMillis() - start)
        }
    }

    fun isInternetValidated(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    private val DNS_EXECUTOR = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "camprobe-dns").apply { isDaemon = true }
    }
}
