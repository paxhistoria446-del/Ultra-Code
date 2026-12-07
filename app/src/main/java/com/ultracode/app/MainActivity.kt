package com.ultracode.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ultracode.app.ui.screens.AgentPanel
import com.ultracode.app.ui.screens.DesktopPanel
import com.ultracode.app.ui.screens.LogsPanel
import com.ultracode.app.ui.screens.SettingsPanel
import com.ultracode.app.ui.theme.Ink
import com.ultracode.app.ui.theme.Surface1
import com.ultracode.app.ui.theme.UltraBlue
import com.ultracode.app.ui.theme.UltraCodeTheme
import com.ultracode.app.ui.theme.UltraMint
import com.ultracode.app.ui.theme.UltraPurple
import com.ultracode.app.viewmodel.AgentsViewModel
import com.ultracode.app.viewmodel.DesktopViewModel
import com.ultracode.app.viewmodel.HomeViewModel
import com.ultracode.app.viewmodel.LogsViewModel

enum class Panel(val title: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Agents("Agents", Icons.Rounded.AutoAwesome),
    Chat("Chat", Icons.Rounded.ChatBubble),
    Settings("Settings", Icons.Rounded.Settings),
    Logs("Logs", Icons.Rounded.BugReport)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { UltraCodeTheme { UltraCodeApp() } }
    }
}

@Composable
fun UltraCodeApp() {
    val homeVm: HomeViewModel = viewModel()
    val agentsVm: AgentsViewModel = viewModel()
    val desktopVm: DesktopViewModel = viewModel()
    val logsVm: LogsViewModel = viewModel()

    var panel by rememberSaveable { mutableStateOf(Panel.Home) }
    val home by homeVm.state.collectAsState()

    Box(Modifier.fillMaxSize().background(Ink)) {
        AnimatedBackground(enabled = home.animationsEnabled)
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = Surface1.copy(alpha = 0.96f)) {
                    Panel.entries.forEach { item ->
                        NavigationBarItem(
                            selected = panel == item,
                            onClick = { panel = item },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                indicatorColor = UltraPurple.copy(alpha = 0.55f)
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                TopHeader(panel.title, home.ubuntuInstalled, home.runtimeAvailable)
                AnimatedContent(
                    targetState = panel,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        (slideInHorizontally(tween(320)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(320))) togetherWith
                            (slideOutHorizontally(tween(260)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)))
                    },
                    label = "panel-switch",
                    modifier = Modifier.fillMaxSize()
                ) { target ->
                    when (target) {
                        Panel.Home -> HomePanel(
                            onInstall = { panel = Panel.Settings },
                            onAgents = { panel = Panel.Agents },
                            onTerminal = { desktopVm.open(null); panel = Panel.Chat },
                            onLogs = { panel = Panel.Logs }
                        )
                        Panel.Agents -> AgentPanel(
                            viewModel = agentsVm,
                            onOpen = { agent -> desktopVm.open(agent.id); panel = Panel.Chat }
                        )
                        Panel.Chat -> DesktopPanel(viewModel = desktopVm)
                        Panel.Settings -> SettingsPanel(viewModel = homeVm, onLogs = { panel = Panel.Logs })
                        Panel.Logs -> LogsPanel(viewModel = logsVm)
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedBackground(enabled: Boolean) {
    val t = rememberInfiniteTransition(label = "bg")
    val anim by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000), RepeatMode.Reverse),
        label = "p"
    )
    val p = if (enabled) anim else 0.5f
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            Brush.radialGradient(
                listOf(UltraPurple.copy(0.34f), Color.Transparent),
                center = Offset(size.width * (0.18f + p * 0.14f), size.height * 0.16f),
                radius = size.minDimension * 0.72f
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width * (0.18f + p * 0.14f), size.height * 0.16f)
        )
        drawCircle(
            Brush.radialGradient(
                listOf(UltraMint.copy(0.20f), Color.Transparent),
                center = Offset(size.width * (0.92f - p * 0.12f), size.height * 0.70f),
                radius = size.minDimension * 0.60f
            ),
            radius = size.minDimension * 0.60f,
            center = Offset(size.width * (0.92f - p * 0.12f), size.height * 0.70f)
        )
        drawCircle(
            Brush.radialGradient(
                listOf(UltraBlue.copy(0.15f), Color.Transparent),
                center = Offset(size.width * 0.48f, size.height * (0.96f - p * 0.12f)),
                radius = size.minDimension * 0.50f
            ),
            radius = size.minDimension * 0.50f,
            center = Offset(size.width * 0.48f, size.height * (0.96f - p * 0.12f))
        )
    }
}

@Composable
fun TopHeader(title: String, ubuntuInstalled: Boolean, runtimeAvailable: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(UltraPurple, UltraMint))),
            contentAlignment = Alignment.Center
        ) { Text("U", fontWeight = FontWeight.Black, color = Color.White) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Ubuntu: ${if (ubuntuInstalled) "quraşdırılıb" else "yoxdur"} • Runtime: ${if (runtimeAvailable) "hazır" else "yoxdur"}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun HomePanel(onInstall: () -> Unit, onAgents: () -> Unit, onTerminal: () -> Unit, onLogs: () -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        item {
            GlassCard {
                Text("Ultra Code", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
                Text(
                    "Telefonda Ubuntu proot, terminal, AI coding agentlər və desktop kimi açılan toxunmatik iş mühiti.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onInstall) {
                        Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("Ubuntu")
                    }
                    FilledTonalButton(onClick = onTerminal) {
                        Icon(Icons.Rounded.Terminal, null); Spacer(Modifier.width(8.dp)); Text("Terminal")
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile("AI Agents", "OpenCode, Kilo, Gemini", Icons.Rounded.AutoAwesome, Modifier.weight(1f), onAgents)
                QuickTile("Errors Log", "Xətanı kopyala", Icons.Rounded.BugReport, Modifier.weight(1f), onLogs)
            }
        }
        item {
            GlassCard {
                Text("Real işləyən Linux", fontWeight = FontWeight.Bold)
                Text(
                    "Ubuntu Base 24.04 ARM64 rəsmi serverdən yüklənir, SHA-256 yoxlanır və proot ilə app daxilində işə salınır. Root tələb olunmur.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            GlassCard {
                Text("Desktop App hissi", fontWeight = FontWeight.Bold)
                Text(
                    "Agent açanda Chat ekranında animasiyalı pəncərə, terminal, toxunmatik qısayollar və OpenCode üçün daxili web desktop görünür.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun QuickTile(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(128.dp),
        colors = CardDefaults.cardColors(containerColor = Surface1.copy(0.78f)),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color.White.copy(0.08f))
    ) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = UltraMint)
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface1.copy(alpha = 0.78f)),
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.dp, Color.White.copy(0.08f))
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}
