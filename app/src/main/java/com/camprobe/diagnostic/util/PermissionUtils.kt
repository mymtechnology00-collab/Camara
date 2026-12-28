package com.camprobe.diagnostic.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object PermissionUtils {
    data class PermissionInfo(val permission: String, val title: String, val reason: String)

    fun blePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun allRuntimePermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(Manifest.permission.BLUETOOTH_SCAN)
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        return list.distinct().toTypedArray()
    }

    fun permissionCatalog(): List<PermissionInfo> {
        val list = mutableListOf(
            PermissionInfo(
                Manifest.permission.ACCESS_FINE_LOCATION,
                "Ubicación precisa",
                "Android 10-11 la exige para escanear BLE. En Android 12+ se usa solo para leer el SSID de la Wi-Fi; la app no obtiene ni envía tu ubicación."
            ),
            PermissionInfo(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                "Ubicación aproximada",
                "Se solicita junto con la ubicación precisa porque Android 12+ lo exige para ese grupo de permisos."
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(
                PermissionInfo(
                    Manifest.permission.BLUETOOTH_SCAN,
                    "Buscar dispositivos Bluetooth",
                    "Necesario para descubrir el identificador BLE de la cámara en modo configuración. Se declara sin acceso a ubicación (neverForLocation)."
                )
            )
            list.add(
                PermissionInfo(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    "Conectar a dispositivos Bluetooth",
                    "Necesario para leer el nombre, la dirección y enumerar los servicios GATT anunciados."
                )
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(
                PermissionInfo(
                    Manifest.permission.NEARBY_WIFI_DEVICES,
                    "Dispositivos Wi-Fi cercanos",
                    "Necesario en Android 13+ para consultar la red Wi-Fi activa. Se declara sin acceso a ubicación (neverForLocation)."
                )
            )
        }
        return list
    }

    fun missing(context: Context, permissions: Array<String>): List<String> =
        permissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }

    fun hasBlePermissions(context: Context): Boolean = missing(context, blePermissions()).isEmpty()

    fun hasAllPermissions(context: Context): Boolean = missing(context, allRuntimePermissions()).isEmpty()
}
