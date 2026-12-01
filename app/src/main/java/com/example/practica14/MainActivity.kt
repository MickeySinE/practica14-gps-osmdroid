package com.example.practica14

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.practica14.presentation.MapaOSMScreen
import com.example.practica14.ui.theme.Practica14Theme
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configuración obligatoria de OSMdroid antes de crear el MapView.
        // El userAgent identifica la app ante los servidores de mosaicos de OpenStreetMap.
        val ctx = applicationContext
        Configuration.getInstance().load(
            ctx,
            ctx.getSharedPreferences("osmdroid", MODE_PRIVATE)
        )
        // Firma única sin "com.example": OpenStreetMap bloquea user agents genéricos.
        Configuration.getInstance().userAgentValue = "Practica14_UAS/1.0"

        enableEdgeToEdge()

        setContent {
            Practica14Theme {
                MapaOSMScreen()
            }
        }
    }
}
