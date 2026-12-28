# CamProbe — Diagnóstico de cámaras IP y IoT

**CamProbe** es una aplicación Android de **diagnóstico y recopilación de evidencia** para investigar cámaras IP desconocidas, incluidas cámaras E27 con Wi-Fi 2,4 GHz que se configuran con Yi IoT. No controla la cámara, no transmite vídeo, no usa credenciales de Yi IoT y no modifica firmware.

Repositorio: <https://github.com/mymtechnology00-collab/Camara>

## Descarga del APK

- **APK instalable (Android 10 o superior, 2,8 MB):** [CamProbe-1.0.0.apk](https://github.com/mymtechnology00-collab/Camara/raw/main/dist/CamProbe-1.0.0.apk)
- **Suma SHA-256:** `a9c9bccd2c0a7d444b9ec6bcd5c6c0f79ca5f674afe59ff4e4911b2a5a54f22a` ([SHA256SUMS.txt](https://github.com/mymtechnology00-collab/Camara/blob/main/dist/SHA256SUMS.txt))
- **Código fuente completo:** [repositorio Camara](https://github.com/mymtechnology00-collab/Camara)

El APK es una compilación **release optimizada con R8**, firmada con la **clave de depuración de Android** para permitir la instalación directa (sideload). Es instalable y verificable con `apksigner`, pero no está firmado con una clave de publicación propia ni preparado para Google Play. Para distribuir de forma amplia, genera tu propia clave y vuelve a firmar (ver [Compilación y firma](#compilación-y-firma)).

**Estado de verificación:** el proyecto compila en el Sandbox con JDK 17, Android SDK 35 y Gradle 8.9; pasan 23 pruebas unitarias; el APK release se generó, se verificó con `apksigner` y se comprobó que conserva las clases de Room y los serializadores de los informes. **No se dispone de un dispositivo Android físico en el Sandbox**, por lo que las pruebas en hardware real (BLE, Wi-Fi, cámara E27) están pendientes y se documentan en [TESTING.md](TESTING.md).

## Qué hace

| Módulo | Implementación |
|---|---|
| A. Bluetooth LE | Escaneo BLE de 15 s, nombre, dirección, RSSI, manufacturer data, UUIDs, connectable, conexión GATT, enumeración de servicios/características y lectura de características READ. Sin escrituras ni emparejamiento forzado. Compara dispositivos BLE ausentes respecto a la sesión anterior. |
| B. Red local | Detecta Wi-Fi activa, IP del teléfono, subred, gateway y tabla ARP si Android la expone. Descubre hosts con sondas TCP acotadas a la subred local (máximo /24) y WS-Discovery ONVIF. |
| C. Puertos | Escáner TCP configurable (lista por defecto: 80, 443, 554, 8554, 8000, 8080, 8443, 8899, 34567, 37777, 5000, 5001) con estados Abierto, Cerrado, Filtrado, Timeout y Desconocido. Sondas UDP específicas para SSDP (1900), WS-Discovery (3702) y mDNS (5353); sin respuesta se informa Desconocido, nunca Cerrado. |
| D. Protocolos | RTSP (OPTIONS y DESCRIBE a la raíz solo si hay respuesta), ONVIF (WS-Discovery, GetSystemDateAndTime, GetDeviceInformation y GetCapabilities con credenciales opcionales), HTTP/HTTPS (código, Server, título, reto de autenticación) y puertos propietarios convencionales sin inventar protocolos. |
| E. Identificación | Perfil editable con nombre, IP, MAC, fabricante, modelo, firmware, chipset, identificador BLE, autenticación, timestamps, evidencia y puntuación de confianza. |
| F. Análisis de nube | Procedimiento guiado de 5 escenarios con instantáneas de red, DNS desde el teléfono y servicios locales del dispositivo. Explica qué necesita Wireshark o captura en el router. |
| G. Interfaz | Jetpack Compose + Material 3: Inicio, Dispositivos, Bluetooth LE, detalle de dispositivo, Nube, Informes y Ajustes. Estados Confirmado, Probable, No detectado, No probado e Inconcluso. |
| H. Informes | JSON completo y HTML legible para imprimir o guardar como PDF. Exportación con Storage Access Framework y uso compartido con FileProvider. Nunca se suben automáticamente. |

## Inicio rápido

1. Instala `dist/CamProbe-1.0.0.apk` en un Android 10+ (activa «Instalar apps desconocidas» para el navegador o gestor de archivos).
2. Abre **Ajustes**, activa la confirmación de uso autorizado y concedes los permisos. La app explica cada permiso.
3. Conecta el teléfono a la misma red Wi-Fi local que la cámara.
4. En **Inicio**, pulsa **Escanear red local** y espera al descubrimiento.
5. Elige un dispositivo con IP y pulsa **Analizar dispositivo seleccionado**. Opcionalmente introduce credenciales ONVIF autorizadas; se usan solo en memoria.
6. Para BLE, pon la cámara en modo configuración, pulsa **Escanear Bluetooth LE** y revisa nombre, RSSI y datos anunciados. Con **Enumerar GATT** se leen los servicios y características anunciados.
7. En **Nube**, captura una instantánea por cada escenario y sigue la guía de [docs/INVESTIGATION_GUIDE.md](docs/INVESTIGATION_GUIDE.md).
8. En **Informes**, elige sesión y dispositivo, exporta JSON/HTML o comparte el informe.

## Permisos y privacidad

| Permiso | Uso |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Conexiones TCP/UDP y comprobaciones dentro de la red local. La app no sube informes ni telemetría. |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE` | Leer la red Wi-Fi activa y recibir respuestas multicast de WS-Discovery. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` (Android 10-11) | Escaneo BLE en versiones antiguas. |
| `BLUETOOTH_SCAN` (Android 12+, `neverForLocation`) y `BLUETOOTH_CONNECT` | Descubrir y conectar a dispositivos BLE para enumerar GATT. |
| `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` | Android 10-11 lo exige para BLE; en Android 12+ se usa para leer el SSID de la Wi-Fi. La app no obtiene ni envía tu ubicación. |
| `NEARBY_WIFI_DEVICES` (Android 13+, `neverForLocation`) | Consultar la red Wi-Fi activa. |

Privacidad y seguridad:

- No se solicitan credenciales de Yi IoT. Las credenciales ONVIF opcionales se mantienen solo en memoria, no se guardan en Room, no se registran en observaciones y no aparecen en los informes.
- No hay telemetría, analítica ni carga automática de informes. La base de datos Room es privada de la app y `allowBackup=false`.
- No se desactiva la verificación TLS. Un certificado autofirmado hace fallar HTTPS y se registra como Inconcluso.
- Solo se analizan IPs dentro de la subred local activa; las pruebas se bloquean si el usuario no confirmó la autorización de uso.
- No se escriben características GATT, no se intenta emparejar sin permiso, no se prueban contraseñas, no se modifica firmware y no se reinicia la cámara.

## Arquitectura

Arquitectura MVVM con separación por capas y dependencias manuales en `AppContainer`.

```
app/src/main/java/com/camprobe/diagnostic/
├── CamProbeApp.kt, MainActivity.kt
├── data/
│   ├── local/          Room: entidades, DAOs, base de datos (sesiones, dispositivos, BLE, puertos, hallazgos, GATT, nube, observaciones)
│   ├── prefs/          SettingsStore (autorización, sesión activa, puertos, timeout, selección)
│   └── repository/     CamProbeRepository: orquesta escaneos, análisis, nube, informes y persistencia
├── domain/model/       Enums de estado, confianza, escenarios, escenarios de nube y modelos de escaneo
├── scanner/
│   ├── BleScanner.kt          Escaneo BLE y cliente GATT (solo lectura)
│   ├── LocalNetworkProvider.kt Wi-Fi, IP, subred, gateway, ARP
│   ├── NetworkScanner.kt      Descubrimiento TCP/ARP/ONVIF acotado a /24
│   ├── PortScanner.kt         TCP connect y sondas UDP específicas
│   ├── RtspProbe.kt           OPTIONS/DESCRIBE y parser
│   ├── HttpProbe.kt           HTTP/HTTPS con TLS validado y parser
│   ├── OnvifProbe.kt          WS-Discovery, SOAP, Digest/Basic, parsers
│   └── CloudProbe.kt          DNS acotado, servicios locales, conectividad
├── report/             ReportModels, ReportBuilder, ReportHtml, ReportExporter
├── ui/
│   ├── CamProbeViewModel.kt   Estado y acciones
│   ├── components/            Componentes reutilizables, diálogos, permisos BLE
│   ├── navigation/            NavHost, barra superior e inferior
│   ├── screens/               Dashboard, Devices, Ble, DeviceDetail, Cloud, Reports, Settings
│   └── theme/                 Material 3, claro/oscuro
└── util/               Ipv4Utils, PortListParser, Formatters, PermissionUtils
```

Los escáneres y parsers están separados de Android cuando es posible, para poder probarlos con JUnit. Los detalles de cada etapa y archivo están en [docs/STAGE_REPORT.md](docs/STAGE_REPORT.md).

## Compilación y firma

Requisitos:

- JDK 17
- Android SDK Platform 35, Build-Tools 35.0.0 y Platform-Tools
- Gradle se descarga automáticamente mediante el wrapper 8.9 incluido

```bash
# 1. Configurar SDK (local.properties no se versiona)
echo "sdk.dir=/ruta/a/Android/Sdk" > local.properties

# 2. Pruebas unitarias
./gradlew testDebugUnitTest

# 3. APK de depuración
./gradlew assembleDebug
# Salida: app/build/outputs/apk/debug/app-debug.apk

# 4. APK release optimizado (R8 + recursos reducidos)
./gradlew assembleRelease
# Salida: app/build/outputs/apk/release/app-release.apk
```

También se puede abrir la carpeta del proyecto en Android Studio (Ladybug o posterior), sincronizar Gradle y ejecutar en un dispositivo físico.

**Firma:** la configuración release usa actualmente la clave de depuración para que el APK publicado se pueda instalar directamente. Para una distribución propia:

1. Genera un keystore: `keytool -genkeypair -v -keystore camprobe-release.jks -alias camprobe -keyalg RSA -keysize 2048 -validity 10000`.
2. Añade un `signingConfigs` de release en `app/build.gradle.kts` leyendo las contraseñas de variables de entorno o de un archivo no versionado.
3. Cambia `signingConfig = signingConfigs.getByName("debug")` por tu configuración y vuelve a ejecutar `./gradlew assembleRelease`.

El keystore de depuración usado aquí es el estándar de Android (`~/.android/debug.keystore`); cualquiera con esa clave podría firmar una actualización. No lo uses para publicar en tiendas.

## Instalación

```bash
adb install -r dist/CamProbe-1.0.0.apk
```

O copia el APK al teléfono y ábrelo desde el gestor de archivos. La app pide Android 10 (API 29) como mínimo y tiene como objetivo API 35.

## Metodología de análisis de nube

La app **no puede capturar el tráfico de la cámara** porque Android no permite captura pasiva de otro dispositivo. Lo que sí registra por escenario es:

- Red Wi-Fi del teléfono, IP/subred y gateway.
- Conectividad a internet validada por Android (`NetworkCapabilities.NET_CAPABILITY_VALIDATED`).
- Resolución DNS de los dominios que el usuario escriba, hecha **desde el teléfono** (no son las consultas de la cámara).
- Servicios TCP del dispositivo local y si RTSP local responde en ese momento.

El estado de dependencia de nube solo pasa a **Ruta local probable** si RTSP está confirmado y en el escenario «sin internet» RTSP local respondió. En cualquier otro caso queda **Inconcluso: requiere captura externa**. Para demostrar dependencia real de la nube hay que capturar DNS/TCP de la cámara con Wireshark o en un espejo de puerto del router. No se hace interceptación TLS, extracción de credenciales ni descifrado. El procedimiento completo está en [docs/INVESTIGATION_GUIDE.md](docs/INVESTIGATION_GUIDE.md).

## Limitaciones conocidas

- Sin dispositivo físico en el Sandbox: BLE, Wi-Fi real y una cámara E27 no se pudieron probar en hardware. Las pruebas unitarias cubren parsers, red, puertos e informes.
- La tabla ARP y las MAC suelen estar restringidas para apps sin privilegios; si no aparecen, se muestra «no disponible».
- El escaneo de red se limita a /24 aunque la red real sea mayor, para evitar exploraciones masivas.
- WS-Discovery y mDNS pueden fallar con aislamiento de clientes en el router; se indica en la interfaz y en el informe.
- El escaneo BLE en primer plano dura 15 s; en algunos fabricantes se detiene al apagar la pantalla. La dirección BLE puede ser aleatoria.
- ONVIF varía entre fabricantes: algunos dispositivos no responden a WS-Discovery o requieren HTTP Digest, HTTPS con certificado propio o autenticación WS-Security. La app prueba HTTP Basic/Digest y no hace WS-Security.
- RTSP no reproduce vídeo ni valida códecs; solo comprueba OPTIONS/DESCRIBE y retos de autenticación. No prueba credenciales RTSP.
- Los puertos propietarios abiertos (37777, 34567, 8899) se registran como indicios inconclusos; no se identifica un protocolo P2P concreto.
- HTTPS con certificados autofirmados se marca Inconcluso porque no se desactiva la validación TLS.
- El estado de nube se basa en el escenario declarado por el usuario; no es una medición independiente del tráfico de la cámara.
- La app no controla la cámara, no graba vídeo, no reproduce audio y no se integra con Yi IoT. Es una herramienta de diagnóstico.

## Pruebas

- **Unitarias:** 23 pruebas en 6 suites: red IPv4, puertos, RTSP, HTTP, ONVIF e informes. Ejecutar con `./gradlew testDebugUnitTest`.
- **Verificación del APK:** `apksigner verify`, `aapt2 dump badging` y revisión de clases Room/serializadores en el DEX.
- **Guía física paso a paso:** [TESTING.md](TESTING.md).

## Documentación

- [TESTING.md](TESTING.md): pruebas automatizadas, checklist en dispositivo físico y criterios de aceptación.
- [docs/INVESTIGATION_GUIDE.md](docs/INVESTIGATION_GUIDE.md): procedimiento para las cámaras E27 con Yi IoT, cinco escenarios y captura con Wireshark.
- [docs/STAGE_REPORT.md](docs/STAGE_REPORT.md): archivos y responsabilidades por etapa, compilación y limitaciones.

## Licencia

No se ha definido una licencia para este repositorio. Si el proyecto se va a compartir o distribuir, añade la licencia que corresponda.
