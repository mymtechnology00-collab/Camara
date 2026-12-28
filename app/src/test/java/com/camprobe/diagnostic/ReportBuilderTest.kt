package com.camprobe.diagnostic

import com.camprobe.diagnostic.data.local.BleObservationEntity
import com.camprobe.diagnostic.data.local.CloudSnapshotEntity
import com.camprobe.diagnostic.data.local.DeviceEntity
import com.camprobe.diagnostic.data.local.FindingEntity
import com.camprobe.diagnostic.data.local.GattRecordEntity
import com.camprobe.diagnostic.data.local.ObservationEntity
import com.camprobe.diagnostic.data.local.PortResultEntity
import com.camprobe.diagnostic.data.local.SessionEntity
import com.camprobe.diagnostic.domain.model.CloudDependencyStatus
import com.camprobe.diagnostic.domain.model.CloudScenario
import com.camprobe.diagnostic.report.ReportBuilder
import com.camprobe.diagnostic.report.ReportHtml
import com.camprobe.diagnostic.scanner.CloudPortCheck
import com.camprobe.diagnostic.scanner.DnsObservation
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportBuilderTest {
    private val now = 1_800_000_000_000L
    private val session = SessionEntity(
        id = 1, name = "Sesión 1", startedAt = now - 60_000, phoneIp = "192.168.1.20",
        subnet = "192.168.1.0/24", wifiSsid = "MiWiFi", cloudStatus = "UNKNOWN"
    )
    private val device = DeviceEntity(
        id = 10, sessionId = 1, friendlyName = "CAM_4SFH05250526", deviceType = "IP_CAMERA",
        bluetoothId = "AA:BB:CC:DD:EE:FF", bluetoothName = "CAM_4SFH05250526", localIp = "192.168.1.50",
        macAddress = "11:22:33:44:55:66", manufacturer = "AcmeCam", model = "AC-100", firmware = "1.2.3",
        authStatus = "RTSP: requiere Basic", discoveryTimestamp = now - 50_000, lastSeen = now,
        confidence = "CONFIRMED", confidenceScore = 80, evidence = "RTSP confirmado\nONVIF confirmado",
        notes = "<script>alert(1)</script> nota manual", source = "NETWORK"
    )
    private val ble = BleObservationEntity(
        sessionId = 1, address = "AA:BB:CC:DD:EE:FF", name = "CAM_4SFH05250526", rssi = -62,
        manufacturerData = "004C: 01 02", serviceUuids = "0000180f-0000-1000-8000-00805f9b34fb", connectable = true
    )
    private val ports = listOf(
        PortResultEntity(sessionId = 1, deviceId = 10, host = "192.168.1.50", port = 554, transport = "TCP", state = "OPEN", responseTimeMs = 12, detail = "Conexión TCP establecida", timestamp = now),
        PortResultEntity(sessionId = 1, deviceId = 10, host = "192.168.1.50", port = 80, transport = "TCP", state = "OPEN", responseTimeMs = 18, detail = "Conexión TCP establecida", timestamp = now),
        PortResultEntity(sessionId = 1, deviceId = 10, host = "192.168.1.50", port = 23, transport = "TCP", state = "CLOSED", responseTimeMs = 4, detail = "Conexión rechazada", timestamp = now),
        PortResultEntity(sessionId = 1, deviceId = 10, host = "192.168.1.50", port = 3702, transport = "UDP", state = "UNKNOWN", detail = "Sin respuesta WS-Discovery", timestamp = now)
    )
    private val findings = listOf(
        FindingEntity(sessionId = 1, deviceId = 10, protocol = "RTSP", status = "CONFIRMED", endpoint = "rtsp://192.168.1.50:554/", detail = "OPTIONS respondió 200 OK", evidence = "RTSP/1.0 200 OK", authRequired = true, timestamp = now),
        FindingEntity(sessionId = 1, deviceId = 10, protocol = "ONVIF", status = "CONFIRMED", endpoint = "http://192.168.1.50/onvif/device_service", detail = "GetSystemDateAndTime OK", evidence = "SOAP ONVIF", authRequired = false, timestamp = now),
        FindingEntity(sessionId = 1, deviceId = 10, protocol = "HTTP", status = "CONFIRMED", endpoint = "http://192.168.1.50/", detail = "HTTP 200", evidence = "Server: AcmeCam", authRequired = false, timestamp = now),
        FindingEntity(sessionId = 1, deviceId = 10, protocol = "HTTPS", status = "NOT_DETECTED", detail = "Sin puertos HTTPS abiertos", evidence = "—", timestamp = now),
        FindingEntity(sessionId = 1, deviceId = 10, protocol = "PROPRIETARY", status = "INCONCLUSIVE", endpoint = "192.168.1.50:34567", detail = "Puerto abierto no identificado", evidence = "Puerto 34567 abierto", timestamp = now)
    )
    private val gatt = listOf(
        GattRecordEntity(sessionId = 1, deviceId = 10, address = "AA:BB:CC:DD:EE:FF", serviceUuid = "0000180f-0000-1000-8000-00805f9b34fb", characteristicUuid = "00002a19-0000-1000-8000-00805f9b34fb", properties = "READ, NOTIFY", readable = true, writable = false, notifiable = true, cccdPresent = true, value = "64", timestamp = now)
    )

    private fun snapshot(): CloudSnapshotEntity {
        val json = Json { encodeDefaults = true }
        return CloudSnapshotEntity(
            sessionId = 1, deviceId = 10, scenario = CloudScenario.NO_INTERNET_LOCAL_ONLY.name, capturedAt = now,
            wifiSsid = "MiWiFi", phoneIp = "192.168.1.20", gateway = "192.168.1.1", internetAvailable = false,
            dnsResultsJson = json.encodeToString(listOf(DnsObservation("example.com", listOf("93.184.216.34"), null, 12))),
            localServicesJson = json.encodeToString(listOf(CloudPortCheck(554, "OPEN", 8), CloudPortCheck(80, "CLOSED", 3))),
            localServicesSummary = "Internet validado por el sistema: no · Servicios locales del dispositivo (192.168.1.50) abiertos: 554 · RTSP local respondió: sí",
            rtspResponded = true, note = "Escenario declarado sin internet"
        )
    }

    private val observations = listOf(
        ObservationEntity(sessionId = 1, deviceId = 10, timestamp = now - 1000, category = "RTSP", message = "RTSP confirmado", confidence = "CONFIRMED"),
        ObservationEntity(sessionId = 1, deviceId = 99, timestamp = now - 900, category = "BLE", message = "Observación de OTRO dispositivo", confidence = "CONFIRMED")
    )

    @Test fun buildsCompleteEvidenceBasedReport() {
        val report = ReportBuilder.build(session, device, ble, ports, findings, gatt, listOf(snapshot()), observations, now, "1.0.0-test")
        assertEquals("CamProbe", report.application)
        assertEquals("1.0.0-test", report.application_version)
        assertNotNull(report.device)
        assertEquals("192.168.1.50", report.device!!.ipAddress)
        assertEquals("confirmed", report.protocols.rtsp)
        assertEquals("confirmed", report.protocols.onvif)
        assertEquals("not_detected", report.protocols.https)
        assertEquals("inconclusive", report.protocols.proprietary)
        assertEquals("probable_local_path", report.cloud_dependency.status)
        assertEquals(CloudDependencyStatus.PROBABLE_LOCAL_PATH, ReportBuilder.evaluateCloudStatus(listOf(snapshot()), "confirmed"))
        assertTrue(report.bluetooth.discovered)
        assertEquals(1, report.bluetooth.services.size)
        assertTrue(report.network.open_ports.contains(554))
        assertTrue(report.network.open_ports.contains(80))
        assertFalse(report.network.open_ports.contains(23))
        assertEquals("192.168.1.1", report.network.gateway)
        assertTrue(report.assessment.local_video_direct_possible.startsWith("Sí"))
        assertTrue(report.assessment.additional_analysis_required.any { it.contains("Wireshark") })
        assertEquals("high", report.confidence)
        assertTrue(report.limitations.any { it.contains("Android no permite") })
        assertEquals(1, report.observations.size)
        assertFalse(report.observations.any { it.message.contains("OTRO dispositivo") })
    }

    @Test fun jsonContainsRequestedStructureAndHtmlEscapesInput() {
        val report = ReportBuilder.build(session, device, ble, ports, findings, gatt, listOf(snapshot()), observations, now, "1.0.0-test")
        val json = Json { prettyPrint = true; encodeDefaults = true }.encodeToString(report)
        assertTrue(json.contains("\"application\": \"CamProbe\""))
        assertTrue(json.contains("\"device\""))
        assertTrue(json.contains("\"ip_address\": \"192.168.1.50\""))
        assertTrue(json.contains("\"rtsp\": \"confirmed\""))
        assertTrue(json.contains("\"cloud_dependency\""))
        assertTrue(json.contains("\"observations\""))
        assertTrue(json.contains("\"confidence\": \"high\""))
        val html = ReportHtml.render(report)
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("CAM_4SFH05250526"))
        assertTrue(html.contains("RTSP"))
        assertFalse(html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
    }

    @Test fun absentFindingsAreNotTestedNotFabricated() {
        val report = ReportBuilder.build(session, null, null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), now, "1.0.0-test")
        assertNull(report.device)
        assertEquals("not_tested", report.protocols.rtsp)
        assertEquals("not_tested", report.protocols.onvif)
        assertEquals("not_tested", report.protocols.http)
        assertEquals("unknown", report.cloud_dependency.status)
        assertEquals("low", report.confidence)
        assertFalse(report.bluetooth.discovered)
        assertFalse(report.network.discovered)
        assertEquals(CloudDependencyStatus.INCONCLUSIVE_REQUIRES_CAPTURE, ReportBuilder.evaluateCloudStatus(listOf(snapshot().copy(rtspResponded = false)), "confirmed"))
    }
}
