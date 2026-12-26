package com.nexora.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SessionControlsPanel(onStop: () -> Unit, onAudioEnabled: (Boolean) -> Unit, onVolumeChange: (Float) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var audioEnabled by remember { mutableStateOf(true) }
    var volume by remember { mutableFloatStateOf(0.8f) }
    val violet = Color(0xFF8B28FF)
    val panel = Color(0xF20A0D22)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(
            visible = expanded,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(260)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(220))
        ) {
            Column(
                Modifier.fillMaxHeight().widthIn(min = 280.dp, max = 340.dp)
                    .background(panel, RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp))
                    .border(1.dp, violet.copy(alpha = 0.55f), RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Controles", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { expanded = false }) {
                        Icon(Icons.Default.ChevronLeft, "Cerrar controles", tint = violet)
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101329)),
                    shape = RoundedCornerShape(22.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF292D55))
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, null, tint = violet, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Audio", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("Sonido del emisor (A)", color = Color(0xFFB9C2E5), fontSize = 13.sp)
                            }
                            Switch(checked = audioEnabled, onCheckedChange = { audioEnabled = it; onAudioEnabled(it) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VolumeUp, null, tint = Color.White)
                            Slider(
                                value = volume,
                                onValueChange = { volume = it; onVolumeChange(it) },
                                enabled = audioEnabled,
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = violet)
                            )
                            Text("${(volume * 100).toInt()}%", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFF373B68))
                Button(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().height(72.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD40020))
                ) {
                    Icon(Icons.Default.Stop, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Detener Grabación", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Finaliza la transmisión", color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101329)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        "El audio y la pantalla se transmiten en tiempo real cuando la captura de audio está disponible.",
                        color = Color(0xFFB9C2E5), fontSize = 13.sp, lineHeight = 18.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
        if (!expanded) {
            Surface(
                onClick = { expanded = true },
                color = Color(0xFF5120C9),
                shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, violet),
                modifier = Modifier.width(48.dp).height(104.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ChevronLeft, "Abrir controles", tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}
