package com.nexora.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Midnight = Color(0xFF061426)
private data class Accent(val name: String, val color: Color)
private val accents = listOf(
    Accent("Azul eléctrico", Color(0xFF168BFF)),
    Accent("Morado neón", Color(0xFF9B5CFF)),
    Accent("Verde tecnológico", Color(0xFF20C997)),
    Accent("Rojo energía", Color(0xFFFF5263)),
    Accent("Cian futurista", Color(0xFF20CFE5)),
    Accent("Dorado premium", Color(0xFFE7B84B))
)
private enum class Page { HOME, DEVICES, HISTORY, SETTINGS, SHARE, RECEIVE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode == RESULT_OK && data != null) {
                val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                    putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
                }
                ContextCompat.startForegroundService(this, serviceIntent)
            }
        }
        val launchCapture = {
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureLauncher.launch(manager.createScreenCaptureIntent())
        }
        val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCapture()
        }
        val audioPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else launchCapture()
            }
        }
        setContent {
            NexoraApp(onStartCapture = {
                if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                else if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else launchCapture()
            })
        }
    }
}

@Composable
private fun NexoraApp(onStartCapture: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("nexora_settings", android.content.Context.MODE_PRIVATE) }
    var accentIndex by remember { mutableIntStateOf(preferences.getInt("accent_index", 0).coerceIn(0, accents.lastIndex)) }
    val accent = accents[accentIndex].color
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent, secondary = Color(0xFF8BD2FF),
            background = Midnight, surface = Color(0xFF0B2038),
            onPrimary = Color.White, onBackground = Color.White, onSurface = Color.White
        )
    ) {
        NexoraShell(accent, accentIndex, { selected -> accentIndex = selected; preferences.edit().putInt("accent_index", selected).apply() }, onStartCapture)
    }
}

@Composable
private fun NexoraShell(accent: Color, accentIndex: Int, onAccentChange: (Int) -> Unit, onStartCapture: () -> Unit) {
    var page by remember { mutableStateOf(Page.HOME) }
    var menuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val pairing = remember { LocalPairingManager(context) }
    DisposableEffect(pairing) { onDispose { pairing.close() } }

    Surface(Modifier.fillMaxSize(), color = Midnight) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF102B4A), Midnight, Color(0xFF030B16)))
        )) {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { menuOpen = !menuOpen }) {
                        Icon(Icons.Default.Menu, contentDescription = "Abrir menú", tint = accent)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("CONEXIÓN LOCAL", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(48.dp))
                }
                when (page) {
                    Page.HOME -> HomePage(accent, { page = Page.SHARE }, { page = Page.RECEIVE })
                    Page.DEVICES -> InfoPage("Dispositivos", "Para encontrar teléfonos cercanos, abre “Ver otra pantalla” y pulsa “Buscar teléfonos cercanos”. Ambos equipos deben estar en la misma Wi-Fi.", Icons.Default.Devices)
                    Page.HISTORY -> InfoPage("Historial", "Todavía no hay sesiones guardadas. En esta sección se mostrarán fecha, dispositivo y duración; nunca grabaciones automáticas.", Icons.Default.History)
                    Page.SETTINGS -> SettingsPage(accentIndex, onAccentChange)
                    Page.SHARE -> ShareSetupPage(accent, pairing, onStartCapture) { pairing.stopHosting(); page = Page.HOME }
                    Page.RECEIVE -> ReceiveSetupPage(accent, pairing) { page = Page.HOME }
                }
                Spacer(Modifier.weight(1f))
                Text("SESIÓN SIEMPRE VISIBLE Y AUTORIZADA", color = Color(0xFF6F91B2), fontSize = 9.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }
            if (page == Page.SHARE) {
                SessionControlsPanel(
                    onStop = {
                        context.startService(Intent(context, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_STOP))
                        page = Page.HOME
                    },
                    onAudioEnabled = { enabled ->
                        context.startService(Intent(context, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_AUDIO_ENABLED)
                            .putExtra(ScreenCaptureService.EXTRA_AUDIO_ENABLED, enabled))
                    },
                    onVolumeChange = { volume ->
                        context.startService(Intent(context, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_AUDIO_VOLUME)
                            .putExtra(ScreenCaptureService.EXTRA_AUDIO_VOLUME, volume))
                    }
                )
            }
            if (menuOpen) {
                Column(
                    Modifier.align(Alignment.TopStart).padding(top = 58.dp, start = 12.dp)
                        .width(230.dp).background(Color(0xF20A1D33), RoundedCornerShape(18.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("NEXORA", color = accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    DrawerEntry("Inicio") { page = Page.HOME; menuOpen = false }
                    DrawerEntry("Dispositivos") { page = Page.DEVICES; menuOpen = false }
                    DrawerEntry("Historial") { page = Page.HISTORY; menuOpen = false }
                    DrawerEntry("Ajustes") { page = Page.SETTINGS; menuOpen = false }
                    TextButton(onClick = { menuOpen = false }) { Text("Cerrar menú", color = accent) }
                }
            }
        }
    }
}

@Composable
private fun DrawerEntry(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color.White, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun HomePage(accent: Color, onShare: () -> Unit, onReceive: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(30.dp))
        Box(
            Modifier.size(112.dp).background(
                Brush.radialGradient(listOf(accent.copy(alpha = 0.42f), accent.copy(alpha = 0.08f), Color.Transparent)),
                RoundedCornerShape(32.dp)
            ), contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Cast, "Símbolo inalámbrico", tint = accent, modifier = Modifier.size(66.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("NEXORA", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
        Spacer(Modifier.height(8.dp))
        Text("Conexiones inteligentes,\nen tiempo real.", color = Color(0xFFB8DFFF), fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 23.sp)
        Spacer(Modifier.height(48.dp))
        MainAction("Compartir mi pantalla", accent, { Icon(Icons.Default.ScreenShare, null) }, onShare)
        Spacer(Modifier.height(14.dp))
        MainAction("Ver otra pantalla", accent, { Icon(Icons.Default.Cast, null) }, onReceive)
        Spacer(Modifier.height(24.dp))
        Text("Conexión cercana • Solo visualización • Con consentimiento", color = Color(0xFFB7CDE2), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun InfoPage(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(Modifier.fillMaxWidth().padding(top = 42.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = Color(0xFF8BD2FF), modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(18.dp))
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(description, color = Color(0xFFB7CDE2), fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
    }
}

@Composable
private fun SetupPage(title: String, description: String, subtitle: String, accent: Color, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B2038)), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Cast, contentDescription = null, tint = accent, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(12.dp))
                Text(subtitle, color = accent, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(description, color = Color(0xFFB7CDE2), textAlign = TextAlign.Center, lineHeight = 21.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Esta pantalla es una preparación visual. La conexión, el QR y el PIN reales todavía no están implementados.", color = Color(0xFFFFD27A), fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        OutlinedButton(onClick = onBack) { Text("Volver al inicio", color = accent) }
    }
}

@Composable
private fun ShareSetupPage(accent: Color, onStartCapture: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Compartir mi pantalla", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B2038)), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.ScreenShare, contentDescription = null, tint = accent, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(12.dp))
                Text("Permiso oficial de Android", color = accent, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text("Al continuar, Android te preguntará si autorizas la captura de pantalla. NEXORA mostrará una notificación permanente con la opción Detener.", color = Color(0xFFB7CDE2), textAlign = TextAlign.Center, lineHeight = 21.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Esta etapa comprueba la captura local autorizada. Todavía no envía la imagen a otro teléfono.", color = Color(0xFFFFD27A), fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onStartCapture, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(16.dp)) {
            Text("Autorizar captura", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onBack) { Text("Volver al inicio", color = accent) }
    }
}


@Composable
private fun ShareSetupPage(accent: Color, pairing: LocalPairingManager, onStartCapture: () -> Unit, onBack: () -> Unit) {
    var pin by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Activa la disponibilidad para que otro teléfono pueda encontrarte.") }
    var pendingPeer by remember { mutableStateOf<LocalPairingManager.Peer?>(null) }
    val listener = remember(pairing) {
        object : LocalPairingManager.Listener {
            override fun onPeerFound(peer: LocalPairingManager.Peer) {}
            override fun onPeerLost(serviceName: String) {}
            override fun onPairRequest(peer: LocalPairingManager.Peer) { pendingPeer = peer }
            override fun onPairResult(success: Boolean, message: String) {
                pendingPeer = null
                status = if (success) {
                    "Teléfono enlazado. Autoriza ahora la ventana de Android para comenzar a compartir."
                } else message
                if (success) onStartCapture()
            }
            override fun onError(message: String) { status = message }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Compartir mi pantalla", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B2038)), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.ScreenShare, contentDescription = null, tint = accent, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(10.dp))
                Text("Tu teléfono será visible en la misma Wi-Fi", color = accent, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("Comparte el PIN únicamente con la persona que quieres conectar. Tendrás que aceptar cada solicitud.", color = Color(0xFFB7CDE2), textAlign = TextAlign.Center, lineHeight = 20.sp)
                Spacer(Modifier.height(16.dp))
                if (pin != null) {
                    Text("PIN DE ESTA SESIÓN", color = Color(0xFF91AFCB), fontSize = 11.sp)
                    Text(pin!!, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 7.sp)
                }
                Button(onClick = {
                    pin = pairing.startHosting("NEXORA-" + android.os.Build.MODEL, listener)
                    status = "NEXORA está anunciándose en la red Wi-Fi. Esperando solicitud."
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                    Text(if (pin == null) "Activar disponibilidad" else "Generar nuevo PIN", color = Color.White)
                }
                if (pin != null) {
                    OutlinedButton(onClick = { pairing.stopHosting(); pin = null; status = "Disponibilidad detenida." }, modifier = Modifier.fillMaxWidth()) {
                        Text("Dejar de estar visible", color = accent)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(status, color = Color(0xFFB7CDE2), fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Text("Primero acepta la solicitud del otro teléfono. Después Android mostrará el permiso de captura; al autorizarlo comenzará la transmisión.", color = Color(0xFFFFD27A), fontSize = 12.sp, textAlign = TextAlign.Center)
        TextButton(onClick = onBack) { Text("Volver", color = accent) }
    }
    pendingPeer?.let { peer ->
        AlertDialog(
            onDismissRequest = { pairing.approvePendingPair(false, listener); pendingPeer = null },
            title = { Text("Solicitud de conexión") },
            text = { Text("Un teléfono de la red (" + peer.host + ") quiere enlazarse. ¿Aceptas esta conexión?") },
            confirmButton = {
                TextButton(onClick = { pairing.approvePendingPair(true, listener); pendingPeer = null }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { pairing.approvePendingPair(false, listener); pendingPeer = null }) { Text("Rechazar") }
            }
        )
    }
}

@Composable
private fun ReceiveSetupPage(accent: Color, pairing: LocalPairingManager, onBack: () -> Unit) {
    val context = LocalContext.current
    val peers = remember { mutableStateListOf<LocalPairingManager.Peer>() }
    var selected by remember { mutableStateOf<LocalPairingManager.Peer?>(null) }
    var pin by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Busca teléfonos NEXORA conectados a tu misma Wi-Fi.") }
    val listener = remember(pairing) {
        object : LocalPairingManager.Listener {
            override fun onPeerFound(peer: LocalPairingManager.Peer) {
                if (peers.none { it.host == peer.host && it.port == peer.port }) peers.add(peer)
            }
            override fun onPeerLost(serviceName: String) {
                removeDiscoveredPeer(peers, serviceName)
                if (selected?.name == serviceName) selected = null
            }
            override fun onPairRequest(peer: LocalPairingManager.Peer) {}
            override fun onPairResult(success: Boolean, message: String) {
                status = if (success) "Emparejamiento confirmado. En el teléfono emisor, autoriza la captura para iniciar el vídeo." else message
                if (success) {
                    pairing.stopDiscovery()
                    context.startActivity(Intent(context, ScreenViewerActivity::class.java))
                }
            }
            override fun onError(message: String) { status = message }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 22.dp)) {
        Text("Ver otra pantalla", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Ambos teléfonos deben estar conectados a la misma red Wi-Fi.", color = Color(0xFFB7CDE2), fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Button(onClick = { peers.clear(); status = "Buscando dispositivos…"; pairing.discover(listener) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
            Text("Buscar teléfonos cercanos", color = Color.White)
        }
        Spacer(Modifier.height(10.dp))
        if (peers.isEmpty()) {
            Text("Aún no hay dispositivos encontrados.", color = Color(0xFF91AFCB), modifier = Modifier.padding(vertical = 14.dp))
        } else {
            LazyColumn(Modifier.heightIn(max = 170.dp)) {
                items(peers.size) { index ->
                    val peer = peers[index]
                    Card(onClick = { selected = peer }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = if (selected == peer) Color(0xFF173B5C) else Color(0xFF0B2038))) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Devices, contentDescription = null, tint = accent)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(peer.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(peer.host, color = Color(0xFF91AFCB), fontSize = 11.sp)
                            }
                            if (selected == peer) Text("Elegido", color = accent, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(6) },
            label = { Text("PIN de 6 dígitos") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            val peer = selected
            if (peer == null || pin.length != 6) status = "Selecciona un teléfono e introduce su PIN de seis dígitos."
            else { status = "Enviando solicitud…"; pairing.requestPair(peer, pin, listener) }
        }, enabled = selected != null && pin.length == 6, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
            Text("Solicitar conexión", color = Color.White)
        }
        Spacer(Modifier.height(12.dp))
        Text(status, color = Color(0xFFB7CDE2), fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Al emparejarse, se abre el visor. El emisor debe autorizar la captura para comenzar la transmisión.", color = Color(0xFFFFD27A), fontSize = 12.sp)
        TextButton(onClick = { pairing.stopDiscovery(); onBack() }) { Text("Volver", color = accent) }
    }
}

@Composable
private fun SettingsPage(selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 28.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Palette, contentDescription = null, tint = Color(0xFF8BD2FF))
            Spacer(Modifier.width(12.dp))
            Text("Personalización", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Text("Elige el color principal de NEXORA.", color = Color(0xFFB7CDE2), fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))
        accents.forEachIndexed { index, item ->
            Card(
                onClick = { onSelect(index) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B2038)),
                border = if (selected == index) androidx.compose.foundation.BorderStroke(1.dp, item.color) else null
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).background(item.color, RoundedCornerShape(50)))
                    Spacer(Modifier.width(14.dp))
                    Text(item.name, color = Color.White, modifier = Modifier.weight(1f))
                    if (selected == index) Text("✓", color = item.color, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("El cambio se aplica al instante y se conserva al volver a abrir la app.", color = Color(0xFF7897B5), fontSize = 11.sp)
    }
}

@Composable
private fun MainAction(label: String, accent: Color, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = Modifier.fillMaxWidth().height(62.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
    ) {
        icon()
        Spacer(Modifier.size(12.dp))
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}
