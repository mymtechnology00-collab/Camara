package com.camprobe.diagnostic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camprobe.diagnostic.data.local.CloudSnapshotEntity
import com.camprobe.diagnostic.domain.model.CloudScenario
import com.camprobe.diagnostic.report.ReportBuilder
import com.camprobe.diagnostic.ui.CamProbeViewModel
import com.camprobe.diagnostic.ui.components.DropdownSelector
import com.camprobe.diagnostic.ui.components.SectionCard
import com.camprobe.diagnostic.ui.components.StatusPill
import com.camprobe.diagnostic.ui.components.StatusTone
import com.camprobe.diagnostic.ui.components.toneForCloud
import com.camprobe.diagnostic.util.Formatters

@Composable
fun CloudScreen(vm: CamProbeViewModel) {
    val devices by vm.devices.collectAsStateWithLifecycle()
    val selected by vm.selectedDevice.collectAsStateWithLifecycle()
    val snapshots by vm.cloudSnapshots.collectAsStateWithLifecycle()
    val findings by vm.sessionFindings.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val authorized by vm.authorizedUse.collectAsStateWithLifecycle()

    val eligible = devices.filter { !it.localIp.isNullOrBlank() }
    var cloudDeviceId by remember { mutableStateOf<Long?>(null) }
    var scenarioName by rememberSaveable { mutableStateOf(CloudScenario.CONFIGURED_IN_YI_IOT.name) }
    var domains by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(eligible, selected?.id) {
        if (cloudDeviceId == null || eligible.none { it.id == cloudDeviceId }) {
            cloudDeviceId = selected?.id?.takeIf { id -> eligible.any { it.id == id } } ?: eligible.firstOrNull()?.id
        }
    }
    val cloudDevice = eligible.firstOrNull { it.id == cloudDeviceId }
    val scenario = CloudScenario.entries.firstOrNull { it.name == scenarioName } ?: CloudScenario.CONFIGURED_IN_YI_IOT
    val deviceSnapshots = snapshots.filter { it.deviceId == cloudDeviceId }.sortedByDescending { it.capturedAt }
    val rtspStatus = findings.firstOrNull { it.deviceId == cloudDeviceId && it.protocol == "RTSP" }?.status?.let { ReportBuilder.statusKey(it) } ?: "not_tested"
    val cloudStatus = ReportBuilder.evaluateCloudStatus(deviceSnapshots, rtspStatus)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Comparar dependencia de la nube", icon = Icons.Default.Cloud) {
                Text(
                    "Captura una instantánea en cada escenario. CamProbe registra la red del teléfono, la resolución DNS que tú indiques y los servicios locales del dispositivo en ese momento. No captura el tráfico de la cámara.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                if (eligible.isEmpty()) {
                    Text(
                        "No hay dispositivos con IP local en esta sesión. Escanea la red y analiza un dispositivo primero.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    DropdownSelector(
                        label = "Dispositivo",
                        current = cloudDevice?.let { "${it.friendlyName} · ${it.localIp}" } ?: "Selecciona…",
                        options = eligible.map { it.id.toString() to "${it.friendlyName} · ${it.localIp}" },
                        onSelect = { cloudDeviceId = it.toLongOrNull() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    DropdownSelector(
                        label = "Escenario declarado por el usuario",
                        current = scenario.label,
                        options = CloudScenario.entries.map { it.name to it.label },
                        onSelect = { scenarioName = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = domains,
                        onValueChange = { domains = it },
                        label = { Text("Dominios a resolver desde el teléfono (opcional)") },
                        placeholder = { Text("ejemplo: example.com, example.net") },
                        supportingText = { Text("Solo se resuelven los dominios que escribas. No son consultas DNS de la cámara; máximo 8.") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Nota del escenario (opcional)") },
                        placeholder = { Text("Qué estabas haciendo, si la cámara tenía vídeo activo, etc.") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val id = cloudDeviceId
                            if (id == null) vm.postMessage("Selecciona un dispositivo con IP local.")
                            else vm.captureCloudSnapshot(id, scenario, domains, note)
                        },
                        enabled = authorized && !scan.isBusy && cloudDeviceId != null,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (scan.capturingCloud) "Capturando…" else "Capturar instantánea") }
                    if (scan.capturingCloud) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (!authorized) {
                        Spacer(Modifier.height(6.dp))
                        Text("Confirma la autorización de uso en Ajustes para habilitar las capturas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            SectionCard(title = "Estado de dependencia de nube", icon = Icons.Default.Info) {
                StatusPill(cloudStatus.label, toneForCloud(cloudStatus.name))
                Spacer(Modifier.height(8.dp))
                Text(cloudStatus.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Criterio: se marca ruta local probable solo si RTSP está confirmado y en el escenario «sin internet» el servicio RTSP local respondió. Sigue siendo una inferencia basada en el escenario que declara el usuario.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text("Qué se puede y qué no se puede observar", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• Se observa: red Wi-Fi del teléfono, IP/subred, conectividad validada por Android, DNS resuelto desde el teléfono y servicios TCP/RTSP locales del dispositivo.\n" +
                            "• No se observa: tráfico de la cámara, sus consultas DNS ni sus conexiones TCP externas. Android no permite captura pasiva de otro dispositivo.\n" +
                            "• Para demostrarlo: captura con Wireshark en un espejo de puerto del router o en un punto de acceso con captura, o revisa los logs DNS/DHCP del router. No se hace interceptación TLS ni extracción de credenciales.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        item {
            Text("Instantáneas del dispositivo (${deviceSnapshots.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
        }

        if (deviceSnapshots.isEmpty()) {
            item {
                SectionCard(title = "Sin instantáneas", icon = Icons.Default.Cloud) {
                    Text(
                        "Elige un escenario y pulsa Capturar instantánea. Repite el procedimiento en los cinco escenarios: sin configurar, configurada en Yi IoT, inactiva, vídeo activo y sin internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(deviceSnapshots, key = { it.id }) { snapshot -> CloudSnapshotCard(snapshot) }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun CloudSnapshotCard(snapshot: CloudSnapshotEntity) {
    val scenario = CloudScenario.entries.firstOrNull { it.name == snapshot.scenario }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(scenario?.label ?: snapshot.scenario, style = MaterialTheme.typography.titleSmall)
                    Text(Formatters.timestamp(snapshot.capturedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(if (snapshot.internetAvailable) "Internet validado" else "Sin internet validado", if (snapshot.internetAvailable) StatusTone.INFO else StatusTone.WARN)
            }
            Spacer(Modifier.height(8.dp))
            Text(snapshot.localServicesSummary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Wi-Fi: ${snapshot.wifiSsid ?: "no disponible"} · IP teléfono: ${snapshot.phoneIp ?: "—"} · Gateway: ${snapshot.gateway ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (snapshot.rtspResponded) {
                Spacer(Modifier.height(6.dp))
                StatusPill("RTSP local respondió", StatusTone.OK)
            }
            if (snapshot.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("Nota: ${snapshot.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
