package com.example.practica14.presentation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.practica14.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.util.Locale

/**
 * Pantalla principal de la Práctica 14.
 *
 * - Mapa interactivo de OpenStreetMap con OSMdroid.
 * - Permiso de ubicación en tiempo de ejecución (FINE + COARSE).
 * - MyLocationNewOverlay con ícono rojo personalizado (reto visual).
 * - Long press sobre el mapa: guarda latitud/longitud en Room y dibuja un Marker (reto Room).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaOSMScreen(viewModel: MapaViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val marcadores by viewModel.marcadores.collectAsStateWithLifecycle()

    var permisoConcedido by remember { mutableStateOf(tienePermisoUbicacion(context)) }
    var coordenadas by remember { mutableStateOf<GeoPoint?>(null) }
    var precision by remember { mutableStateOf<Float?>(null) }

    val lanzadorPermisos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        val concedido =
            resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                resultado[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        permisoConcedido = concedido
        scope.launch {
            snackbarHostState.showSnackbar(
                if (concedido) {
                    "Permiso de ubicación concedido"
                } else {
                    "Sin permiso de ubicación no se puede mostrar el GPS"
                }
            )
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.OpenTopo)
            tileProvider.clearTileCache()
            setMultiTouchControls(true)
            setUseDataConnection(true)
            @Suppress("DEPRECATION")
            setBuiltInZoomControls(false)
            controller.setZoom(16.0)
            // Centro inicial: Ciudad de México (el emulador se ubica aquí).
            controller.setCenter(GeoPoint(19.4326, -99.1332))
        }
    }

    // Reto visual: vector rojo -> Bitmap, porque MyLocationNewOverlay recibe Bitmaps.
    val iconoRojo = remember { vectorABitmap(context, R.drawable.ic_ubicacion_roja) }

    val overlayUbicacion = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            setDrawAccuracyEnabled(true)
            setPersonIcon(iconoRojo)
            @Suppress("DEPRECATION")
            setDirectionArrow(iconoRojo, iconoRojo)
            @Suppress("DEPRECATION")
            setPersonHotspot(iconoRojo.width * 0.5f, iconoRojo.height.toFloat())
        }
    }

    val overlayEventos = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean = false

            override fun longPressHelper(p: GeoPoint): Boolean {
                // Reto Room: long press -> persistir coordenada y renderizar marcador.
                viewModel.agregarMarcador(p.latitude, p.longitude)
                return true
            }
        })
    }

    val marcadoresEnMapa = remember { mutableMapOf<Long, Marker>() }

    DisposableEffect(Unit) {
        mapView.overlays.add(overlayUbicacion)
        mapView.overlays.add(overlayEventos)
        mapView.onResume()

        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    permisoConcedido = tienePermisoUbicacion(context)
                }

                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observador)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observador)
            overlayUbicacion.disableMyLocation()
            mapView.onDetach()
        }
    }

    LaunchedEffect(permisoConcedido) {
        if (permisoConcedido) {
            try {
                overlayUbicacion.enableMyLocation()
                overlayUbicacion.enableFollowLocation()
            } catch (e: SecurityException) {
                snackbarHostState.showSnackbar("El sistema no permitió iniciar el GPS")
            }
        } else {
            overlayUbicacion.disableMyLocation()
        }
    }

    LaunchedEffect(permisoConcedido) {
        while (permisoConcedido) {
            val punto = overlayUbicacion.myLocation
            if (punto != null) {
                coordenadas = punto
                precision = overlayUbicacion.lastFix?.accuracy
            }
            delay(1_000)
        }
    }

    LaunchedEffect(Unit) {
        // Cuando llegue el primer fix, centra el mapa en la ubicación real.
        overlayUbicacion.runOnFirstFix {
            mapView.post {
                overlayUbicacion.myLocation?.let { punto ->
                    mapView.controller.setZoom(17.0)
                    mapView.controller.animateTo(punto)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
        }
    }

    // Sincroniza la lista reactiva de Room con los marcadores dibujados en el mapa.
    LaunchedEffect(marcadores) {
        val idsActuales = marcadores.map { it.id }.toSet()

        val iterador = marcadoresEnMapa.entries.iterator()
        while (iterador.hasNext()) {
            val entrada = iterador.next()
            if (entrada.key !in idsActuales) {
                mapView.overlays.remove(entrada.value)
                iterador.remove()
            }
        }

        marcadores.forEach { marcador ->
            if (!marcadoresEnMapa.containsKey(marcador.id)) {
                val pin = Marker(mapView).apply {
                    position = GeoPoint(marcador.latitud, marcador.longitud)
                    title = marcador.titulo
                    snippet = String.format(
                        Locale.US,
                        "Lat %.6f, Lon %.6f",
                        marcador.latitud,
                        marcador.longitud
                    )
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_marcador)
                }
                mapView.overlays.add(pin)
                marcadoresEnMapa[marcador.id] = pin
            }
        }
        mapView.invalidate()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Práctica 14 · GPS", fontWeight = FontWeight.Bold)
                        Text("OpenStreetMap + Room", fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TarjetaUbicacion(
                    permisoConcedido = permisoConcedido,
                    coordenadas = coordenadas,
                    precision = precision,
                    totalMarcadores = marcadores.size,
                    onSolicitarPermiso = {
                        lanzadorPermisos.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onCentrar = {
                        val punto = overlayUbicacion.myLocation
                        if (punto != null) {
                            mapView.controller.setZoom(17.0)
                            mapView.controller.animateTo(punto)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Esperando la primera señal GPS…")
                            }
                        }
                    },
                    onLimpiar = { viewModel.limpiarMarcadores() }
                )
            }
        }
    }
}

@Composable
private fun TarjetaUbicacion(
    permisoConcedido: Boolean,
    coordenadas: GeoPoint?,
    precision: Float?,
    totalMarcadores: Int,
    onSolicitarPermiso: () -> Unit,
    onCentrar: () -> Unit,
    onLimpiar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color(0xFFFFEBEE), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = Color(0xFFE53935),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ubicación en tiempo real",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (permisoConcedido) "GPS activo" else "Permiso pendiente",
                        fontSize = 12.sp,
                        color = if (permisoConcedido) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
                AssistChip(
                    onClick = {},
                    label = {
                        Text("OSM", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!permisoConcedido) {
                Text(
                    text = "Concede ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION para proyectar tu posición sobre OpenStreetMap.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSolicitarPermiso,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Permitir ubicación")
                }
            } else {
                Text(
                    text = if (coordenadas != null) {
                        String.format(
                            Locale.US,
                            "Latitud:  %.6f\nLongitud: %.6f",
                            coordenadas.latitude,
                            coordenadas.longitude
                        )
                    } else {
                        "Esperando la primera señal GPS…"
                    },
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (precision != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "Precisión: ±%.0f m", precision),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Marcadores guardados en Room: $totalMarcadores",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mantén presionado el mapa para guardar un marcador. Se conserva al cerrar la app.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCentrar,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.GpsFixed, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Centrar")
                }
                OutlinedButton(
                    onClick = onLimpiar,
                    modifier = Modifier.weight(1f),
                    enabled = totalMarcadores > 0
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Limpiar")
                }
            }
        }
    }
}

private fun tienePermisoUbicacion(context: Context): Boolean {
    val fina = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val gruesa = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fina || gruesa
}

/** Convierte un VectorDrawable en Bitmap para setPersonIcon/setDirectionArrow de OSMdroid. */
private fun vectorABitmap(context: Context, recurso: Int): Bitmap {
    val drawable = ContextCompat.getDrawable(context, recurso)
    val ancho = drawable?.intrinsicWidth?.takeIf { it > 0 } ?: 96
    val alto = drawable?.intrinsicHeight?.takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
    if (drawable != null) {
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, ancho, alto)
        drawable.draw(canvas)
    }
    return bitmap
}
