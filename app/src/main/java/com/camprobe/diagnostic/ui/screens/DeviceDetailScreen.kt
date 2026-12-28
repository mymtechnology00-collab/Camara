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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.camprobe.diagnostic.data.local.DeviceEntity
import com.camprobe.diagnostic.data.local.FindingEntity
import com.camprobe.diagnostic.data.local.GattRecordEntity
import com.camprobe.diagnostic.data.local.PortResultEntity
import com.camprobe.diagnostic.ui.CamProbeViewModel
import com.camprobe.diagnostic.ui.components.AnalyzeDialog
import com.camprobe.diagnostic.ui.components.InfoRow
import com.camprobe.diagnostic.ui.components.SectionCard
import com.camprobe.diagnostic.ui.components.StatusPill
import com.camprobe.diagnostic.ui.components.StatusTone
import com.camprobe.diagnostic.ui.components.confidenceLabel
import com.camprobe.diagnostic.ui.components.deviceTypeLabel
import com.camprobe.diagnostic.ui.components.findingStatusLabel
import com.camprobe.diagnostic.ui.components.portStateLabel
import com.camprobe.diagnostic.ui.components.rememberBleReadyLauncher
import com.camprobe.diagnostic.ui.components.toneForFinding
import com.camprobe.diagnostic.ui.components.toneForPort
import com.camprobe.diagnostic.util.Formatters
import com.camprobe.diagnostic.util.Ipv4Utils

@Composable
fun DeviceDetailScreen(vm: CamProbeViewModel, deviceId: Long, navController: NavController) {
    val deviceFlow = remember(deviceId) { vm.deviceForId(deviceId) }
    val deviceState by deviceFlow.collectAsStateWithLifecycle(initialValue = null)
    val allDevices by vm.devices.collectAsStateWithLifecycle()
    val device = deviceState ?: allDevices.firstOrNull { it.id == deviceId }
    val portsFlow = remember(deviceId) { vm.portsForDevice(deviceId) }
    val ports by portsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val findingsFlow = remember(deviceId) { vm.findingsForDevice(deviceId) }
    val findings by findingsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val gattFlow = remember(deviceId) { vm.gattForDevice(deviceId) }
    val gatt by gattFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val scan by vm.scan.collectAsStateWithLifecycle()
    val authorized by vm.authorizedUse.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }
    var showAnalyze by remember { mutableStateOf(false) }
    var pendingGatt by remember { mutableStateOf(false) }

    LaunchedEffect(deviceId) { vm.selectDevice(deviceId) }

    val gattLauncher = rememberBleReadyLauncher(
        onReady = {
            if (pendingGatt) {
                pendingGatt = false
                if (vm.authorizedUse.value) vm.connectGattForDevice(deviceId) else vm.postMessage("Confirma primero la autorización de uso en Ajustes.")
            }
        },
        onDenied = {
            pendingGatt = false
            vm.postMessage(it)
        }
    )

    if (device == null) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Dispositivo no encontrado", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Puede pertenecer a otra sesión o haberse eliminado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { navController.popBackStack() }) { Text("Volver") }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(
                title = device.friendlyName,
                icon = Icons.Default.NetworkCheck,
                trailing = {
                    StatusPill(confidenceLabel(device.confidence), toneForFinding(device.confidence))
                }
            ) {
                Text(
                    "${deviceTypeLabel(device.deviceType)} · confianza ${device.confidenceScore}/100 · origen ${device.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (device.localIp.isNullOrBlank()) vm.postMessage("Este perfil no tiene IP local. Edítalo para asignarle una IP.")
                            else showAnalyze = true
                        },
                        enabled = !scan.isBusy && !device.localIp.isNullOrBlank(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        androidx.compose.material3.Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Analizar")
                    }
                    OutlinedButton(onClick = { showEdit = true }, enabled = !scan.isBusy, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                        androidx.compose.material3.Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Editar")
                    }
                }
                if (device.bluetoothId != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            pendingGatt = true
                            gattLauncher()
                        },
                        enabled = !scan.isBusy && authorized,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.Icon(Icons.Default.Bluetooth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (gatt.isEmpty()) "Enumerar servicios GATT" else "Volver a enumerar GATT")
                    }
                }
                if (!authorized) {
                    Spacer(Modifier.height(6.dp))
                    Text("Los escaneos y el análisis están bloqueados hasta confirmar la autorización de uso en Ajustes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (scan.analyzingDeviceId == deviceId) {
                    Spacer(Modifier.height(10.dp))
                    Text("Analizando: ${scan.analysisProgress?.step ?: "en curso"}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    val fraction = scan.analysisProgress?.fraction
                    if (fraction != null) LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (scan.gattAddress != null && scan.gattAddress == device.bluetoothId) {
                    Spacer(Modifier.height(10.dp))
                    Text("GATT: ${scan.gattStatus ?: "Conectando…"}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            SectionCard(title = "Identificación", icon = Icons.Default.Description) {
                InfoRow("Nombre", device.friendlyName)
                InfoRow("Tipo", deviceTypeLabel(device.deviceType))
                InfoRow("IP local", device.localIp, mono = true)
                InfoRow("MAC", device.macAddress, mono = true)
                InfoRow("Fabricante", device.manufacturer)
                InfoRow("Modelo", device.model)
                InfoRow("Firmware", device.firmware)
                InfoRow("Chipset", device.chipset)
                InfoRow("Bluetooth ID", device.bluetoothId, mono = true)
                InfoRow("Bluetooth nombre", device.bluetoothName)
                InfoRow("Autenticación observada", device.authStatus)
                InfoRow("Primera observación", Formatters.timestamp(device.discoveryTimestamp))
                InfoRow("Última observación", Formatters.timestamp(device.lastSeen))
                if (device.notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("NOTAS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text(device.notes, style = MaterialTheme.typography.bodyMedium)
                }
                if (device.evidence.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("EVIDENCIA Y CONFIANZA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    device.evidence.lines().filter { it.isNotBlank() }.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
        }

        item {
            SectionCard(title = "Puertos (${ports.size})", icon = Icons.Default.NetworkCheck) {
                if (ports.isEmpty()) {
                    Text(
                        "Sin análisis de puertos para este dispositivo. Pulsa Analizar para comprobar los puertos configurados; los puertos abiertos no confirman por sí solos un protocolo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (ports.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ports.forEach { port -> PortRow(port) }
                }
            }
        }

        item {
            SectionCard(title = "Protocolos", icon = Icons.Default.Security) {
                if (findings.isEmpty()) {
                    Text(
                        "Sin pruebas de protocolos todavía. El análisis comprueba RTSP (OPTIONS y DESCRIBE), HTTP/HTTPS, ONVIF (WS-Discovery y SOAP) y puertos propietarios convencionales.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "Un protocolo solo se marca Confirmado si hubo una respuesta real del servicio. «No detectado» no significa «no soportado».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(findings, key = { it.id }) { finding -> FindingCard(finding) }

        item {
            SectionCard(title = "Bluetooth y GATT", icon = Icons.Default.Bluetooth) {
                if (device.bluetoothId == null && gatt.isEmpty()) {
                    Text(
                        "Sin identificador Bluetooth en este perfil. Puedes añadirlo manualmente en Editar o descubrirlo en la pantalla de Bluetooth LE.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (gatt.isEmpty()) {
                    Text(
                        "Perfil BLE: ${device.bluetoothName ?: "(sin nombre)"} · ${device.bluetoothId}. Aún no se enumeraron servicios GATT. Pulsa «Enumerar servicios GATT»; solo se leen características legibles y no se escriben comandos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "${gatt.size} característica(s) en ${gatt.map { it.serviceUuid }.distinct().size} servicio(s). Solo lectura de características READ; las capacidades WRITE/NOTIFY se registran como propiedad anunciada, sin escribir en el dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (gatt.isNotEmpty()) {
            item { GattGroup(gatt) }
        }

        item {
            OutlinedButton(
                onClick = {
                    vm.selectDevice(deviceId)
                    navController.navigate("reports")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                androidx.compose.material3.Icon(Icons.Default.Description, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ver informe y exportar")
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showAnalyze) {
        AnalyzeDialog(
            deviceName = device.friendlyName,
            onDismiss = { showAnalyze = false },
            onConfirm = { creds ->
                showAnalyze = false
                vm.analyzeDevice(deviceId, creds)
            }
        )
    }
    if (showEdit) {
        EditDeviceDialog(
            device = device,
            onDismiss = { showEdit = false },
            onSave = {
                showEdit = false
                vm.updateDevice(it)
            }
        )
    }
}

@Composable
private fun PortRow(port: PortResultEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("${port.port}/${port.transport}", style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                port.responseTimeMs?.let {
                    Text("$it ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                }
                StatusPill(portStateLabel(port.state), toneForPort(port.state))
            }
            port.detail?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(3.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FindingCard(finding: FindingEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(finding.protocol, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusPill(findingStatusLabel(finding.status), toneForFinding(finding.status))
            }
            finding.endpoint?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
            }
            finding.detail?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            finding.authRequired?.let {
                Spacer(Modifier.height(4.dp))
                Text("Autenticación: ${if (it) "reto observado" else "sin reto observado"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            finding.evidence?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                Text("Evidencia: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GattGroup(records: List<GattRecordEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        records.groupBy { it.serviceUuid }.forEach { (service, chars) ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Servicio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text(service, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(8.dp))
                    chars.forEach { c ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(c.characteristicUuid, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                Text(
                                    listOf(
                                        c.properties,
                                        if (c.cccdPresent) "CCCD presente" else "sin CCCD"
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                c.value?.let {
                                    Spacer(Modifier.height(3.dp))
                                    Text("Valor: $it", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditDeviceDialog(device: DeviceEntity, onDismiss: () -> Unit, onSave: (DeviceEntity) -> Unit) {
    var name by remember(device.id) { mutableStateOf(device.friendlyName) }
    var ip by remember(device.id) { mutableStateOf(device.localIp.orEmpty()) }
    var mac by remember(device.id) { mutableStateOf(device.macAddress.orEmpty()) }
    var btId by remember(device.id) { mutableStateOf(device.bluetoothId.orEmpty()) }
    var btName by remember(device.id) { mutableStateOf(device.bluetoothName.orEmpty()) }
    var manufacturer by remember(device.id) { mutableStateOf(device.manufacturer.orEmpty()) }
    var model by remember(device.id) { mutableStateOf(device.model.orEmpty()) }
    var firmware by remember(device.id) { mutableStateOf(device.firmware.orEmpty()) }
    var chipset by remember(device.id) { mutableStateOf(device.chipset.orEmpty()) }
    var notes by remember(device.id) { mutableStateOf(device.notes) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar dispositivo") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("IP local") }, singleLine = true, isError = error != null, supportingText = { error?.let { Text(it) } }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text("MAC (opcional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = btId, onValueChange = { btId = it }, label = { Text("Identificador Bluetooth (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = btName, onValueChange = { btName = it }, label = { Text("Nombre Bluetooth (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("Fabricante (solo si hay evidencia)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = firmware, onValueChange = { firmware = it }, label = { Text("Firmware") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = chipset, onValueChange = { chipset = it }, label = { Text("Chipset (solo si se identificó con fiabilidad)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(Modifier.height(8.dp))
                Text(
                    "No inventes datos: si un campo no se observó, déjalo vacío. Si cambias la IP, vuelve a analizar el dispositivo para actualizar puertos y protocolos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmedIp = ip.trim()
                if (trimmedIp.isNotEmpty() && Ipv4Utils.parse(trimmedIp) == null) {
                    error = "Dirección IPv4 no válida"
                } else {
                    error = null
                    onSave(
                        device.copy(
                            friendlyName = name,
                            localIp = trimmedIp.ifBlank { null },
                            macAddress = mac,
                            bluetoothId = btId,
                            bluetoothName = btName,
                            manufacturer = manufacturer,
                            model = model,
                            firmware = firmware,
                            chipset = chipset,
                            notes = notes
                        )
                    )
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
