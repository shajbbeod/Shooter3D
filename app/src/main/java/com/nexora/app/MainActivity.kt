package com.nexora.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Midnight = Color(0xFF061426)
private val ElectricBlue = Color(0xFF168BFF)
private val IceBlue = Color(0xFF8BD2FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexoraTheme { NexoraHome() } }
    }
}

@Composable
private fun NexoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = ElectricBlue, secondary = IceBlue, background = Midnight,
            surface = Color(0xFF0B2038), onPrimary = Color.White,
            onBackground = Color.White, onSurface = Color.White
        ), content = content
    )
}

@Composable
private fun NexoraHome() {
    var message by remember { mutableStateOf("Listo para conectar tus dispositivos") }
    var menuOpen by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = Midnight) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF102B4A), Midnight, Color(0xFF030B16)))
        )) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { menuOpen = !menuOpen }) {
                        Icon(Icons.Default.Menu, contentDescription = "Abrir menú", tint = IceBlue)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("CONEXIÓN LOCAL", color = IceBlue, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(48.dp))
                }
                Spacer(Modifier.height(48.dp))
                Box(
                    Modifier.size(112.dp).background(
                        Brush.radialGradient(listOf(Color(0x663BAAFF), Color(0x11168BFF), Color.Transparent)),
                        RoundedCornerShape(32.dp)
                    ), contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Cast, "Símbolo inalámbrico", tint = IceBlue, modifier = Modifier.size(66.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text("NEXORA", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
                Spacer(Modifier.height(8.dp))
                Text("Conexiones inteligentes,\nen tiempo real.", color = IceBlue, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 23.sp)
                Spacer(Modifier.height(58.dp))
                MainAction("Compartir mi pantalla", { Icon(Icons.Default.ScreenShare, null) }) {
                    message = "La captura requerirá tu autorización mediante Android."
                }
                Spacer(Modifier.height(16.dp))
                MainAction("Ver otra pantalla", { Icon(Icons.Default.Cast, null) }) {
                    message = "La búsqueda de dispositivos se incorporará en la siguiente etapa."
                }
                Spacer(Modifier.weight(1f))
                Text(message, color = Color(0xFFB7CDE2), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp))
                Text("SESIÓN SIEMPRE VISIBLE Y AUTORIZADA", color = Color(0xFF6F91B2), fontSize = 9.sp, letterSpacing = 1.sp)
            }
            if (menuOpen) {
                Column(
                    Modifier.align(Alignment.TopStart).padding(top = 62.dp, start = 14.dp)
                        .background(Color(0xF20A1D33), RoundedCornerShape(18.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("NEXORA", color = IceBlue, fontWeight = FontWeight.Bold)
                    listOf("Inicio", "Dispositivos", "Historial", "Ajustes").forEach { Text(it, color = Color.White) }
                    Text("Cerrar menú", color = IceBlue)
                }
            }
        }
    }
}

@Composable
private fun MainAction(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = Modifier.fillMaxWidth().height(62.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White)
    ) {
        icon()
        Spacer(Modifier.size(12.dp))
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}
