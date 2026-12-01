# Práctica 14 · GPS y OpenStreetMap con Room

Aplicación Android nativa en **Kotlin + Jetpack Compose** que muestra un mapa interactivo de **OpenStreetMap** mediante **OSMdroid**, solicita los permisos de ubicación en tiempo de ejecución, rastrea la posición del dispositivo con un **ícono rojo personalizado** y guarda marcadores de puntos de interés en una base de datos **Room**.

> Práctica 14 · Desarrollo Móvil Nativo · Universidad Autónoma de Sinaloa

---

## 🎥 Video del reto

La grabación completa del flujo solicitado está en:

**[`capturas/practica14_reto.mp4`](capturas/practica14_reto.mp4)**

El video muestra, en orden:

1. La solicitud del permiso de ubicación (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`).
2. El mapa de OpenStreetMap renderizado con el **ícono rojo** de ubicación en tiempo real.
3. El **toque prolongado** sobre el mapa guardando marcadores en Room.
4. La **persistencia** de los marcadores después de cerrar y volver a abrir la aplicación.

---

## ✨ Funcionalidades

- **Mapa interactivo** de OpenStreetMap con `MapView` de OSMdroid, zoom multitáctil y tiles de OpenTopoMap.
- **Permisos en tiempo de ejecución** con `rememberLauncherForActivityResult` y `RequestMultiplePermissions`.
- **Ubicación en tiempo real** con `MyLocationNewOverlay` + `GpsMyLocationProvider`.
- **Ícono de ubicación rojo personalizado** (reto visual): vector `ic_ubicacion_roja.xml` convertido a `Bitmap` y aplicado con `setPersonIcon()` / `setDirectionArrow()`.
- **Latitud, longitud y precisión** mostradas en pantalla y actualizadas cada segundo.
- **Marcadores persistentes con Room** (reto de persistencia):
  - `MarcadorEntity` con ID autogenerado, latitud, longitud y título.
  - `MarcadorDao` con `Flow<List<MarcadorEntity>>` reactivo e inserción `suspend`.
  - `AppDatabase` con patrón Singleton.
  - `MapaViewModel` expone los marcadores como `StateFlow`.
- **Toque prolongado (long press)** sobre el mapa: captura la coordenada, la guarda en Room y dibuja un `Marker` en esa posición.
- **Persistencia real**: los marcadores se conservan al cerrar la app o reiniciar el proceso.
- **Botones** para centrar el mapa en la ubicación actual y limpiar todos los marcadores.

---

## 🧱 Arquitectura

```text
practica14/
├── app/src/main/
│   ├── AndroidManifest.xml          # INTERNET, ACCESS_NETWORK_STATE, FINE/COARSE_LOCATION
│   ├── java/com/example/practica14/
│   │   ├── MainActivity.kt          # Configuration de OSMdroid + userAgent
│   │   ├── data/
│   │   │   ├── MarcadorEntity.kt    # @Entity(tableName = "marcadores")
│   │   │   ├── MarcadorDao.kt       # Flow reactivo + insert/delete
│   │   │   └── AppDatabase.kt       # Room Singleton
│   │   ├── presentation/
│   │   │   ├── MapaOSMScreen.kt     # Mapa, permisos, GPS, long press, UI
│   │   │   └── MapaViewModel.kt     # Room -> StateFlow
│   │   └── ui/theme/
│   └── res/drawable/
│       ├── ic_ubicacion_roja.xml    # Reto visual: ícono rojo
│       └── ic_marcador.xml          # Pin de los marcadores
├── capturas/                        # Evidencias + video MP4
├── gradle/libs.versions.toml
├── app/build.gradle.kts
└── Practica14_GPS_OSM_Evidencias.pdf
```

### Flujo de datos

```text
Long press en el mapa
        │
        ▼
MapEventsOverlay.longPressHelper(GeoPoint)
        │
        ▼
MapaViewModel.agregarMarcador(lat, lon)
        │
        ▼
MarcadorDao.insertar(MarcadorEntity)  ──►  SQLite (Room)
        │
        ▼
Flow<List<MarcadorEntity>>  ──►  StateFlow  ──►  Compose
        │
        ▼
Marker(position = GeoPoint(lat, lon)) dibujado en el MapView
```

---

## 🛠️ Tecnologías y versiones

| Componente | Versión |
|---|---|
| Android Gradle Plugin | 9.3.2 |
| Kotlin | 2.2.10 |
| Jetpack Compose BOM | 2026.02.01 |
| OSMdroid | 6.1.20 |
| Room | 2.8.5 |
| KSP | 2.2.10-2.0.2 |
| compileSdk / targetSdk | 37 |
| minSdk | 24 |

---

## ▶️ Cómo ejecutar

1. Abrir la carpeta `practica14` en Android Studio.
2. Sincronizar Gradle y ejecutar en un emulador o dispositivo con **Google Play Services** y conexión a Internet.
3. Aceptar el permiso de ubicación.
4. Para fijar una ubicación en el emulador:

```bash
adb shell cmd location set-location-enabled true
adb emu geo fix -99.1332 19.4326
```

5. Mantener presionado el mapa para agregar marcadores.
6. Cerrar y volver a abrir la app para comprobar la persistencia.

> **Nota:** el `userAgent` de OSMdroid se configura como `Practica14_UAS/1.0` para cumplir la política de uso de los servidores de mosaicos de OpenStreetMap.

---

## 📸 Evidencias

### 1. Permiso de ubicación

| Estado inicial | Diálogo del sistema |
|---|---|
| ![Inicio](capturas/01_inicio_permiso.png) | ![Permiso](capturas/02_dialogo_permiso.png) |

### 2. Mapa con ubicación e ícono rojo

![Mapa con GPS](capturas/03_mapa_ubicacion.png)

### 3. Marcador guardado en Room

![Primer marcador](capturas/04_marcador_room.png)

### 4. Varios marcadores

![Tres marcadores](capturas/05_marcadores_multiples.png)

### 5. Persistencia tras reiniciar la app

![Persistencia](capturas/06_persistencia.png)

---

## ✅ Resultados

| Prueba | Resultado |
|---|---|
| Solicitud de permiso | Diálogo de Android con opciones Preciso / Aproximado y «Mientras se usa la app». |
| Ubicación en tiempo real | Latitud `19.432600`, longitud `-99.133200`, precisión `±5 m`. |
| Ícono rojo | Visible sobre el mapa y dentro del círculo de precisión. |
| Long press | Guarda el marcador y muestra «Marcador N guardado en Room». |
| Múltiples marcadores | Tres pines azules dibujados en el mapa; contador `Room: 3`. |
| Persistencia | Tras `force-stop` y reapertura, los tres marcadores siguen visibles. |

---

## 👤 Autor

**Miguel · [@MickeySinE](https://github.com/MickeySinE)**

Repositorio: <https://github.com/MickeySinE/practica14-gps-osmdroid>
