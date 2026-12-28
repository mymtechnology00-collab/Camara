package com.camprobe.diagnostic.util

data class PortParseResult(val ports: List<Int>, val error: String?)

object PortListParser {
    val DEFAULT_TCP_PORTS = listOf(80, 443, 554, 8554, 8000, 8080, 8443, 8899, 34567, 37777, 5000, 5001)
    val UDP_PROBE_PORTS = listOf(1900, 3702, 5353)
    const val MAX_PORTS = 64
    const val DEFAULT_TIMEOUT_MS = 700

    fun parse(input: String, maxPorts: Int = MAX_PORTS): PortParseResult {
        val tokens = input.trim().split(Regex("[,\\s;]+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return PortParseResult(emptyList(), "Indica al menos un puerto TCP.")
        }
        val ports = LinkedHashSet<Int>()
        for (token in tokens) {
            val port = token.toIntOrNull()
                ?: return PortParseResult(emptyList(), "Valor no válido: '$token'. Usa números entre 1 y 65535.")
            if (port !in 1..65535) {
                return PortParseResult(emptyList(), "Puerto fuera de rango: $port. Debe estar entre 1 y 65535.")
            }
            ports.add(port)
            if (ports.size > maxPorts) {
                return PortParseResult(emptyList(), "Máximo $maxPorts puertos por análisis.")
            }
        }
        return PortParseResult(ports.toList(), null)
    }

    fun defaultCsv(): String = DEFAULT_TCP_PORTS.joinToString(", ")
}
