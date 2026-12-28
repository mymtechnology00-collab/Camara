package com.camprobe.diagnostic.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.camprobe.diagnostic.ui.CamProbeViewModel
import com.camprobe.diagnostic.ui.components.SectionCard
import com.camprobe.diagnostic.ui.components.StatusPill
import com.camprobe.diagnostic.ui.components.StatusTone
import com.camprobe.diagnostic.util.PermissionUtils
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: CamProbeViewModel) {
    val context = LocalContext.current
    val authorized by vm.authorizedUse.collectAsStateWithLifecycle()
    val portsCsv by vm.tcpPortsCsv.collectAsStateWithLifecycle()
    val timeoutMs by vm.tcpTimeoutMs.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var refreshKey by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var portsText by remember { mutableStateOf(portsCsv) }
    var portsError by remember { mutableStateOf<String?>(null) }
    var timeoutValue by remember { mutableFloatStateOf(timeoutMs.toFloat()) }

    LaunchedEffect(portsCsv) { portsText = portsCsv }
    LaunchedEffect(timeoutMs) { timeoutValue = timeoutMs.toFloat() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshKey++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionStates = remember(refreshKey) {
        PermissionUtils.permissionCatalog().map { info ->
            info to (ContextCompat.checkSelfPermission(context, info.permission) == PackageManager.PERMISSION_GRANTED)
        }
    }
    val missingPermissions = remember(refreshKey) {
        PermissionUtils.missing(context, PermissionUtils.allRuntimePermissions())
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshKey++
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Autorización de uso", icon = Icons.Default.Security) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Solo dispositivos y redes propios o autorizados", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Confirmo que la red y los dispositivos que voy a analizar son de mi propiedad o cuento con autorización explícita para diagnosticarlos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = authorized, onCheckedChange = { vm.setAuthorizedUse(it) })
                }
                if (!authorized) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Escaneos bloqueados", StatusTone.WARN)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "CamProbe no usa credenciales de Yi IoT, no modifica firmware, no reinicia cámaras, no intenta emparejar sin permiso ni envía datos a servicios externos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard(title = "Permisos y privacidad", icon = Icons.Default.Security) {
                Text(
                    "Solo se solicitan permisos necesarios para BLE y para leer la red Wi-Fi activa. La app no obtiene tu ubicación ni la transmite; el permiso de ubicación se usa porque Android lo exige para BLE en versiones antiguas y para el SSID de Wi-Fi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                permissionStates.forEach { (info, granted) ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(info.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(if (granted) "Concedido" else "No concedido", if (granted) StatusTone.OK else StatusTone.WARN)
                        }
                        Text(info.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (missingPermissions.isEmpty()) {
                    StatusPill("Todos los permisos concedidos", StatusTone.OK)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { permissionLauncher.launch(missingPermissions.toTypedArray()) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Solicitar permisos") }
                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    vm.postMessage("No se pudo abrir los ajustes de Android.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Ajustes Android") }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Puertos TCP a analizar", icon = Icons.Default.Settings) {
                OutlinedTextField(
                    value = portsText,
                    onValueChange = {
                        portsText = it
                        portsError = null
                    },
                    label = { Text("Lista de puertos TCP") },
                    isError = portsError != null,
                    supportingText = {
                        Text(portsError ?: "Separados por coma o espacios. Máximo 64 puertos, rango 1-65535.")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val result = vm.saveTcpPorts(portsText)
                            if (result.error != null) portsError = result.error else portsText = result.ports.joinToString(", ")
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Guardar puertos") }
                    OutlinedButton(
                        onClick = {
                            vm.resetTcpPorts()
                            portsError = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restaurar") }
                }
                Spacer(Modifier.height(12.dp))
                Text("Tiempo de espera por conexión TCP: ${timeoutValue.roundToInt()} ms", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = timeoutValue,
                    onValueChange = { timeoutValue = it },
                    onValueChangeFinished = { vm.saveTcpTimeout(timeoutValue.roundToInt()) },
                    valueRange = 200f..3000f,
                    steps = 13,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "La lista también se usa en las instantáneas de nube. Las sondas UDP son específicas para SSDP/UPnP (1900), WS-Discovery/ONVIF (3702) y mDNS (5353); una falta de respuesta UDP se registra como desconocida, nunca como puerto cerrado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard(title = "Sesiones y datos locales", icon = Icons.Default.Analytics) {
                Text(
                    "Las sesiones, perfiles, puertos, hallazgos, registros GATT e instantáneas se guardan solo en la base de datos privada de la app. No hay respaldo en la nube ni envío automático.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { vm.startNewSession() },
                        enabled = !scan.isBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Nueva sesión") }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !scan.isBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Borrar datos") }
                }
            }
        }

        item {
            SectionCard(title = "Alcance y limitaciones", icon = Icons.Default.Settings) {
                Text(
                    "• Solo análisis local autorizado; no se realizan ataques, fuerza bruta ni modificaciones en la cámara.\n" +
                        "• Android no permite capturar el tráfico de otros dispositivos ni leer de forma fiable toda la tabla ARP; para DNS/TCP externos se necesita Wireshark o captura en el router.\n" +
                        "• Un puerto abierto no demuestra un protocolo. «No detectado» no equivale a «no soportado».\n" +
                        "• El BLE se usa para descubrimiento/configuración, no para vídeo. La dirección BLE puede ser aleatoria.\n" +
                        "• HTTPS con certificados autofirmados puede fallar; no se desactiva la verificación TLS.\n" +
                        "• CamProbe v1.0.0 no controla la cámara ni se integra con Yi IoT; solo recopila evidencia para decidir una integración futura.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Borrar todos los datos locales?") },
            text = { Text("Se eliminarán todas las sesiones, perfiles, puertos, hallazgos, GATT e instantáneas. Esta acción no se puede deshacer. No afecta a la cámara.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    vm.clearAllData()
                }) { Text("Borrar todo", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") } }
        )
    }
}
