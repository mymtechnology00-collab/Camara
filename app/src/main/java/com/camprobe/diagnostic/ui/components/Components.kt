package com.camprobe.diagnostic.ui.components

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.camprobe.diagnostic.data.local.DeviceEntity
import com.camprobe.diagnostic.domain.model.CloudDependencyStatus
import com.camprobe.diagnostic.domain.model.ConfidenceLevel
import com.camprobe.diagnostic.domain.model.DeviceType
import com.camprobe.diagnostic.domain.model.FindingStatus
import com.camprobe.diagnostic.domain.model.OnvifCredentials
import com.camprobe.diagnostic.domain.model.PortState
import com.camprobe.diagnostic.util.PermissionUtils

enum class StatusTone { OK, INFO, WARN, BAD, NEUTRAL }

fun toneForFinding(status: String): StatusTone = when (status.uppercase()) {
    "CONFIRMED", "HIGH" -> StatusTone.OK
    "PROBABLE", "MEDIUM" -> StatusTone.INFO
    "INCONCLUSIVE", "LOW" -> StatusTone.WARN
    "NOT_DETECTED" -> StatusTone.NEUTRAL
    "NOT_TESTED" -> StatusTone.WARN
    else -> StatusTone.NEUTRAL
}

fun toneForPort(state: String): StatusTone = when (state.uppercase()) {
    "OPEN" -> StatusTone.OK
    "CLOSED" -> StatusTone.NEUTRAL
    "FILTERED", "TIMEOUT" -> StatusTone.WARN
    else -> StatusTone.NEUTRAL
}

fun toneForCloud(status: String): StatusTone = when (status.uppercase()) {
    "PROBABLE_LOCAL_PATH" -> StatusTone.INFO
    "INCONCLUSIVE_REQUIRES_CAPTURE" -> StatusTone.WARN
    else -> StatusTone.NEUTRAL
}

fun deviceTypeLabel(type: String): String =
    runCatching { DeviceType.valueOf(type) }.getOrNull()?.label ?: type

fun confidenceLabel(confidence: String): String =
    runCatching { ConfidenceLevel.valueOf(confidence) }.getOrNull()?.label ?: confidence

fun findingStatusLabel(status: String): String =
    runCatching { FindingStatus.valueOf(status) }.getOrNull()?.label ?: status

fun portStateLabel(state: String): String =
    runCatching { PortState.valueOf(state) }.getOrNull()?.label ?: state

@Composable
fun StatusPill(label: String, tone: StatusTone, modifier: Modifier = Modifier) {
    val (bg, fg) = when (tone) {
        StatusTone.OK -> Color(0xFFDCF7E8) to Color(0xFF075C35)
        StatusTone.INFO -> Color(0xFFE6F2FF) to Color(0xFF164B8A)
        StatusTone.WARN -> Color(0xFFFFF2D9) to Color(0xFF7A4300)
        StatusTone.BAD -> Color(0xFFFDE2E2) to Color(0xFF7D1D1D)
        StatusTone.NEUTRAL -> Color(0xFFEEF3F4) to Color(0xFF455E66)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.22f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                if (trailing != null) trailing()
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun InfoRow(label: String, value: String?, mono: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            modifier = Modifier.width(132.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value?.takeIf { it.isNotBlank() } ?: "—",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 26.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AnalyzeDialog(
    deviceName: String,
    onDismiss: () -> Unit,
    onConfirm: (OnvifCredentials?) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Analizar dispositivo") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Se analizarán los puertos configurados, RTSP, HTTP/HTTPS y ONVIF de \"$deviceName\". " +
                        "Las credenciales ONVIF son opcionales y solo se usan si el dispositivo las solicita.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Usuario ONVIF (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña ONVIF (opcional)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Mostrar u ocultar contraseña")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Las credenciales se mantienen solo en memoria durante este análisis. No se guardan en la base de datos, no se incluyen en informes y no se envían a servicios externos. No se prueban contraseñas por fuerza bruta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val creds = if (username.isNotBlank()) OnvifCredentials(username.trim(), password) else null
                onConfirm(creds)
            }) { Text("Iniciar análisis") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun DevicePickerDialog(
    devices: List<DeviceEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir dispositivo") },
        text = {
            if (devices.isEmpty()) {
                Text("Todavía no hay dispositivos en esta sesión. Ejecuta un escaneo BLE o de red local.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(devices, key = { it.id }) { device ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelect(device.id)
                                onDismiss()
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = device.id == selectedId, onClick = {
                                onSelect(device.id)
                                onDismiss()
                            })
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(device.friendlyName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(device.localIp, device.bluetoothId, deviceTypeLabel(device.deviceType)).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        dismissButton = {
            if (selectedId != null) {
                TextButton(onClick = {
                    onSelect(null)
                    onDismiss()
                }) { Text("Quitar selección") }
            }
        }
    )
}

@Composable
fun DropdownSelector(
    label: String,
    current: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(current, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = "Abrir lista")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, title) ->
                DropdownMenuItem(
                    text = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

/**
 * Lanza la solicitud de permisos BLE y, si Bluetooth está apagado, pide activarlo.
 * Al concederse todo ejecuta [onReady]. No concede permisos por sí mismo.
 */
@Composable
fun rememberBleReadyLauncher(
    onReady: () -> Unit,
    onDenied: (String) -> Unit = {}
): () -> Unit {
    val context = LocalContext.current
    val currentReady by rememberUpdatedState(onReady)
    val currentDenied by rememberUpdatedState(onDenied)

    val enableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter?.isEnabled == true) currentReady() else currentDenied("Bluetooth sigue desactivado. Actívalo para escanear o conectar.")
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.isNotEmpty() && result.values.all { it }) {
            val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            when {
                adapter == null -> currentDenied("Este dispositivo no tiene adaptador Bluetooth.")
                !adapter.isEnabled -> {
                    try {
                        enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    } catch (_: Exception) {
                        currentDenied("Activa Bluetooth manualmente en los ajustes del sistema.")
                    }
                }
                else -> currentReady()
            }
        } else {
            currentDenied("Se necesitan permisos de Bluetooth para escanear o conectar. Puedes revisarlos en Ajustes.")
        }
    }
    return remember(context) {
        {
            val missing = PermissionUtils.missing(context, PermissionUtils.blePermissions())
            if (missing.isNotEmpty()) {
                permissionLauncher.launch(missing.toTypedArray())
            } else {
                val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
                when {
                    adapter == null -> currentDenied("Este dispositivo no tiene adaptador Bluetooth.")
                    !adapter.isEnabled -> {
                        try {
                            enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        } catch (_: Exception) {
                            currentDenied("Activa Bluetooth manualmente en los ajustes del sistema.")
                        }
                    }
                    else -> currentReady()
                }
            }
        }
    }
}
