package com.camprobe.diagnostic.scanner

import com.camprobe.diagnostic.domain.model.PortState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class PortOutcome(
    val port: Int,
    val state: PortState,
    val responseTimeMs: Long?,
    val detail: String
)

data class UdpOutcome(
    val port: Int,
    val state: PortState,
    val responseTimeMs: Long?,
    val detail: String,
    val responsePreview: String? = null
)

object PortScanner {
    private const val MAX_PREVIEW = 160

    suspend fun scanTcp(
        host: String,
        ports: List<Int>,
        timeoutMs: Int = 700,
        concurrency: Int = 32
    ): List<PortOutcome> = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(concurrency.coerceAtLeast(1))
        coroutineScope {
            ports.map { port ->
                async {
                    semaphore.withPermit { probeTcp(host, port, timeoutMs) }
                }
            }.awaitAll()
        }
    }

    fun probeTcp(host: String, port: Int, timeoutMs: Int = 700): PortOutcome {
        val start = System.nanoTime()
        return try {
            Socket().use { socket ->
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val elapsed = (System.nanoTime() - start) / 1_000_000
                PortOutcome(port, PortState.OPEN, elapsed, "Conexión TCP establecida en $elapsed ms")
            }
        } catch (e: SocketTimeoutException) {
            val elapsed = (System.nanoTime() - start) / 1_000_000
            PortOutcome(port, PortState.TIMEOUT, elapsed, "Sin respuesta TCP en ${timeoutMs} ms")
        } catch (e: ConnectException) {
            val elapsed = (System.nanoTime() - start) / 1_000_000
            val message = e.message.orEmpty()
            when {
                message.contains("refused", ignoreCase = true) || message.contains("ECONNREFUSED", ignoreCase = true) ->
                    PortOutcome(port, PortState.CLOSED, elapsed, "Conexión rechazada (RST): puerto cerrado")
                message.contains("unreachable", ignoreCase = true) || message.contains("ENETUNREACH", ignoreCase = true) ->
                    PortOutcome(port, PortState.FILTERED, elapsed, "Red o host inalcanzable")
                else ->
                    PortOutcome(port, PortState.UNKNOWN, elapsed, "Error de conexión: ${message.take(MAX_PREVIEW)}")
            }
        } catch (e: NoRouteToHostException) {
            val elapsed = (System.nanoTime() - start) / 1_000_000
            PortOutcome(port, PortState.FILTERED, elapsed, "Host inalcanzable (sin ruta)")
        } catch (e: UnknownHostException) {
            val elapsed = (System.nanoTime() - start) / 1_000_000
            PortOutcome(port, PortState.UNKNOWN, elapsed, "Host no resoluble")
        } catch (e: IOException) {
            val elapsed = (System.nanoTime() - start) / 1_000_000
            val message = e.message.orEmpty()
            when {
                message.contains("refused", ignoreCase = true) ->
                    PortOutcome(port, PortState.CLOSED, elapsed, "Conexión rechazada")
                message.contains("unreachable", ignoreCase = true) || message.contains("no route", ignoreCase = true) ->
                    PortOutcome(port, PortState.FILTERED, elapsed, "Host inalcanzable")
                else ->
                    PortOutcome(port, PortState.UNKNOWN, elapsed, "Error E/S: ${message.take(MAX_PREVIEW).ifBlank { e.javaClass.simpleName }}")
            }
        }
    }

    /**
     * Sonda UDP específica por protocolo. Si no hay respuesta se informa UNKNOWN, nunca CLOSED,
     * porque UDP no ofrece confirmación de que un puerto esté cerrado.
     */
    fun probeUdp(host: String, port: Int, timeoutMs: Int = 900): UdpOutcome {
        val payload = udpPayloadFor(port)
            ?: return UdpOutcome(port, PortState.UNKNOWN, null, "Sin sonda específica para este puerto UDP; no se puede concluir si está abierto o cerrado.")
        val start = System.nanoTime()
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val address = InetAddress.getByName(host)
                val packet = DatagramPacket(payload, payload.size, address, port)
                socket.send(packet)
                val buffer = ByteArray(4096)
                val response = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(response)
                    val elapsed = (System.nanoTime() - start) / 1_000_000
                    val text = String(response.data, 0, response.length, Charsets.UTF_8)
                    UdpOutcome(
                        port,
                        PortState.OPEN,
                        elapsed,
                        "Respuesta ${udpProtocolName(port)} recibida (${response.length} bytes, ${elapsed} ms)",
                        text.replace(Regex("\\s+"), " ").take(MAX_PREVIEW)
                    )
                } catch (e: SocketTimeoutException) {
                    val elapsed = (System.nanoTime() - start) / 1_000_000
                    UdpOutcome(
                        port,
                        PortState.UNKNOWN,
                        elapsed,
                        "Sin respuesta ${udpProtocolName(port)} en ${timeoutMs} ms; UDP no permite concluir que el puerto esté cerrado."
                    )
                }
            }
        } catch (e: Exception) {
            val elapsed = (System.nanoTime() - start) / 1_000_000
            UdpOutcome(port, PortState.UNKNOWN, elapsed, "Sonda UDP fallida: ${e.message?.take(MAX_PREVIEW) ?: e.javaClass.simpleName}")
        }
    }

    fun udpProtocolName(port: Int): String = when (port) {
        1900 -> "SSDP/UPnP"
        3702 -> "WS-Discovery (ONVIF)"
        5353 -> "mDNS"
        else -> "UDP"
    }

    fun udpPayloadFor(port: Int): ByteArray? = when (port) {
        1900 -> "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: ssdp:all\r\n\r\n"
            .toByteArray(Charsets.UTF_8)
        3702 -> OnvifProbe.discoveryProbeXml().toByteArray(Charsets.UTF_8)
        5353 -> buildMdnsQuery("_services._dns-sd._udp.local")
        else -> null
    }

    private fun buildMdnsQuery(name: String): ByteArray {
        val out = ArrayList<Byte>()
        // ID 0, flags 0, QDCOUNT 1, ANCOUNT 0, NSCOUNT 0, ARCOUNT 0
        byteArrayOf(0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0).forEach { out.add(it) }
        for (label in name.split(".")) {
            val bytes = label.toByteArray(Charsets.UTF_8)
            out.add(bytes.size.toByte())
            bytes.forEach { out.add(it) }
        }
        out.add(0)
        // QTYPE PTR (12), QCLASS IN (1)
        byteArrayOf(0, 12, 0, 1).forEach { out.add(it) }
        return out.toByteArray()
    }
}
