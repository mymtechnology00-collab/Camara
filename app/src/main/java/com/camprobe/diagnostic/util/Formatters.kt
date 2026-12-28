package com.camprobe.diagnostic.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    fun timestamp(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(ms))

    fun shortTimestamp(ms: Long): String =
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(ms))

    fun fileTimestamp(ms: Long): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date(ms))

    fun sanitizeFilename(value: String): String {
        val cleaned = value.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_', '.')
        return cleaned.ifBlank { "CamProbe" }.take(48)
    }

    fun bytesHex(bytes: ByteArray, max: Int = 64): String {
        val limited = if (bytes.size > max) bytes.copyOfRange(0, max) else bytes
        return limited.joinToString(" ") { "%02X".format(it) }
    }

    fun printableOrHex(bytes: ByteArray, max: Int = 64): String {
        val limited = if (bytes.size > max) bytes.copyOfRange(0, max) else bytes
        val text = limited.toString(Charsets.UTF_8)
        val printable = text.all { it == '\n' || it == '\r' || it == '\t' || it in ' '..'~' }
        return if (printable) text.trim() else bytesHex(limited)
    }

    fun rssiLabel(rssi: Int?): String = when {
        rssi == null -> "RSSI —"
        rssi >= -55 -> "$rssi dBm (muy cerca)"
        rssi >= -70 -> "$rssi dBm (cerca)"
        rssi >= -85 -> "$rssi dBm (medio)"
        else -> "$rssi dBm (lejos)"
    }
}
