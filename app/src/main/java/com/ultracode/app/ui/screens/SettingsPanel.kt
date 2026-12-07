package com.ultracode.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ultracode.app.GlassCard
import com.ultracode.app.ui.theme.UltraMint
import com.ultracode.app.viewmodel.HomeViewModel

@Composable
fun SettingsPanel(viewModel: HomeViewModel, onLogs: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(state.installProgress, tween(400), label = "install-progress")

    LaunchedEffect(Unit) { viewModel.refresh() }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (state.ubuntuInstalled) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                        null,
                        tint = UltraMint
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Ubuntu 24.04 LTS (proot)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    if (state.ubuntuInstalled) "Quraşdırılıb • ${state.usedSpaceMb} MB istifadə olunur"
                    else "Rəsmi Ubuntu Base ARM64 (~28 MB yükləmə, açılanda ~120 MB).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(
                    visible = state.installing || state.installProgress > 0f || state.installTitle != "Ready",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    androidx.compose.foundation.layout.Column {
                        Spacer(Modifier.height(8.dp))
                        Text(state.installTitle, fontWeight = FontWeight.SemiBold)
                        Text(state.installDetail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        if (state.installing) {
                            if (progress in 0.01f..0.999f) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = viewModel::installUbuntu, enabled = !state.installing) {
                        Icon(if (state.ubuntuInstalled) Icons.Rounded.Refresh else Icons.Rounded.Download, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.ubuntuInstalled) "Yenidən quraşdır" else "Ubuntu yüklə")
                    }
                    if (state.ubuntuInstalled) {
                        OutlinedButton(onClick = { confirmReset = true }, enabled = !state.installing) {
                            Icon(Icons.Rounded.DeleteForever, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sil")
                        }
                    }
                }
            }
        }
        if (!state.runtimeAvailable) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(10.dp))
                        Text("proot runtime tapılmadı", fontWeight = FontWeight.Bold)
                    }
                    Text(state.runtimeProblem, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            GlassCard {
                Text("Errors Log", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("Bütün xətalar burada toplanır və tam kopyalana bilər.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = onLogs) {
                    Icon(Icons.Rounded.BugReport, null); Spacer(Modifier.width(8.dp)); Text("Errors Log aç")
                }
            }
        }
        item {
            GlassCard {
                Text("Ümumi", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                SettingSwitch("Animasiyalar", "Fon və pəncərə animasiyaları", state.animationsEnabled, viewModel::setAnimations)
                SettingSwitch("Sessiyanı arxa planda saxla", "Bildirişlə Linux prosesi açıq qalır", state.keepAlive, viewModel::setKeepAlive)
                Text("Terminal şrifti: ${state.terminalFontSize}sp")
                Slider(
                    value = state.terminalFontSize.toFloat(),
                    onValueChange = { viewModel.setFontSize(it.toInt()) },
                    valueRange = 10f..22f,
                    steps = 11
                )
            }
        }
        item {
            GlassCard {
                Text("Haqqında", fontWeight = FontWeight.Bold)
                Text("Ultra Code 1.0.0 • Kotlin + Jetpack Compose • proot + Ubuntu Base", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Ubuntu silinsin?") },
            text = { Text("Bütün Linux faylları, quraşdırılmış agentlər və /root/projects silinəcək.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; viewModel.resetUbuntu() }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Ləğv et") } }
        )
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(title)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
