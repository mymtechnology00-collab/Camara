package com.camprobe.diagnostic.util

/** Utilidades IPv4 puras (sin dependencias de Android) para delimitar el ámbito local. */
object Ipv4Utils {
    fun parse(ip: String): Long? {
        val parts = ip.trim().split(".")
        if (parts.size != 4) return null
        var value = 0L
        for (part in parts) {
            if (part.isEmpty() || part.length > 3) return null
            if (!part.all { it in '0'..'9' }) return null
            if (part.length > 1 && part.startsWith("0")) return null
            val n = part.toIntOrNull() ?: return null
            if (n !in 0..255) return null
            value = (value shl 8) or n.toLong()
        }
        return value and 0xFFFFFFFFL
    }

    fun format(value: Long): String {
        val v = value and 0xFFFFFFFFL
        return "${(v shr 24) and 0xFF}.${(v shr 16) and 0xFF}.${(v shr 8) and 0xFF}.${v and 0xFF}"
    }

    fun prefixToMask(prefix: Int): Long {
        if (prefix <= 0) return 0L
        if (prefix >= 32) return 0xFFFFFFFFL
        return (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
    }

    fun networkAddress(ip: String, prefix: Int): String? {
        val value = parse(ip) ?: return null
        return format(value and prefixToMask(prefix))
    }

    fun broadcastAddress(ip: String, prefix: Int): String? {
        val value = parse(ip) ?: return null
        return format((value and prefixToMask(prefix)) or (prefixToMask(prefix).inv() and 0xFFFFFFFFL))
    }

    /** Nunca se explora más de una /24 para mantener el escaneo seguro y acotado. */
    fun effectiveScanPrefix(prefix: Int): Int = prefix.coerceIn(24, 32)

    /**
     * Rango de hosts explorable. Si la red real es mayor que /24 se limita a la /24 del teléfono.
     * Devuelve null si no hay hosts utilizables (por ejemplo /31 o /32).
     */
    fun hostRange(ip: String, prefix: Int): Pair<String, String>? {
        val value = parse(ip) ?: return null
        val effective = effectiveScanPrefix(prefix)
        val network = value and prefixToMask(effective)
        val broadcast = network or (prefixToMask(effective).inv() and 0xFFFFFFFFL)
        if (effective >= 31) return null
        val first = network + 1
        val last = broadcast - 1
        if (first > last) return null
        return format(first) to format(last)
    }

    fun hostsInRange(ip: String, prefix: Int, limit: Int = 254): List<String> {
        val value = parse(ip) ?: return emptyList()
        val effective = effectiveScanPrefix(prefix)
        val network = value and prefixToMask(effective)
        val broadcast = network or (prefixToMask(effective).inv() and 0xFFFFFFFFL)
        if (effective >= 31) return emptyList()
        val result = ArrayList<String>()
        var current = network + 1
        while (current < broadcast && result.size < limit) {
            result.add(format(current))
            current++
        }
        return result
    }

    fun isSameSubnet(ipA: String, ipB: String, prefix: Int): Boolean {
        val a = parse(ipA) ?: return false
        val b = parse(ipB) ?: return false
        return (a and prefixToMask(prefix)) == (b and prefixToMask(prefix))
    }

    fun isPrivate(ip: String): Boolean {
        val v = parse(ip) ?: return false
        val a = ((v shr 24) and 0xFF).toInt()
        val b = ((v shr 16) and 0xFF).toInt()
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    fun isUsableUnicast(ip: String): Boolean {
        val v = parse(ip) ?: return false
        val a = ((v shr 24) and 0xFF).toInt()
        val b = ((v shr 16) and 0xFF).toInt()
        if (a == 0 || a == 127 || a >= 224) return false
        if (a == 169 && b == 254) return false
        return true
    }
}
