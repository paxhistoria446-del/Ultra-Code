package com.ultracode.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ultracode.app.agents.CodingAgent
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

    var panel by remember { mutableStateOf(Panel.Home) }
    val home by homeVm.state.collectAsState()

    Box(Modifier.fillMaxSize().background(Ink)) {
        AnimatedBackground(enabled = home.animationsEnabled)
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(
                    containerColor = Surface1.copy(alpha = 0.94f),
                    modifier = Modifier.border(1.dp, Color.White.copy(0.06f))
                ) {
                    Panel.entries.forEach { item ->
                        NavigationBarItem(
                            selected = panel == item,
                            onClick = { panel = item },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(WindowInsets.statusBars.asPaddingValues())
                    .padding(horizontal = 16.dp)
            ) {
                TopHeader(panel.title, home.ubuntuInstalled, home.runtimeAvailable)
                AnimatedContent(
                    targetState = panel,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut()) using SizeTransform(clip = false)
                    },
                    label = "panel-switch"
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
                        Panel.Settings -> SettingsPanel(
                            viewModel = homeVm,
                            onLogs = { panel = Panel.Logs }
                        )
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
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(if (enabled) 9000 else 1), RepeatMode.Reverse), label = "p")
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            Brush.radialGradient(listOf(UltraPurple.copy(0.34f), Color.Transparent)),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width * (0.18f + p * 0.14f), size.height * 0.16f)
        )
        drawCircle(
            Brush.radialGradient(listOf(UltraMint.copy(0.22f), Color.Transparent)),
            radius = size.minDimension * 0.60f,
            center = Offset(size.width * (0.92f - p * 0.12f), size.height * 0.70f)
        )
        drawCircle(
            Brush.radialGradient(listOf(UltraBlue.copy(0.16f), Color.Transparent)),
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
            Text("Ubuntu ${if (ubuntuInstalled) "installed" else "not installed"} • Runtime ${if (runtimeAvailable) "ready" else "missing"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun HomePanel(
    onInstall: () -> Unit,
    onAgents: () -> Unit,
    onTerminal: () -> Unit,
    onLogs: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
    ) {
        item {
            GlassCard {
                Text("Ultra Code", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
                Text(
                    "Phone-da Ubuntu proot, terminal, AI coding agents və desktop kimi açılan toxunmatik iş mühiti.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onInstall) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("Ubuntu") }
                    FilledTonalButton(onClick = onTerminal) { Icon(Icons.Rounded.Terminal, null); Spacer(Modifier.width(8.dp)); Text("Terminal") }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile("AI Agents", "OpenCode, Kilo, Gemini", Icons.Rounded.AutoAwesome, Modifier.weight(1f), onAgents)
                QuickTile("Errors Log", "xətanı kopyala", Icons.Rounded.BugReport, Modifier.weight(1f), onLogs)
            }
        }
        item {
            GlassCard {
                Text("Real işləyən Linux", fontWeight = FontWeight.Bold)
                Text("Ubuntu Base ARM64 rəsmi arxivdən yüklənir, SHA-256 yoxlanır, sonra proot ilə app daxilində işə salınır. Root tələb olunmur.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            GlassCard {
                Text("Desktop App hissi", fontWeight = FontWeight.Bold)
                Text("Agent açanda Chat ekranında animasiyalı pəncərə, terminal paneli, stop düyməsi və OpenCode üçün WebView desktop pəncərəsi görünür.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(0.08f))
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = UltraMint)
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable Column.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface1.copy(alpha = 0.78f)),
        shape = RoundedCornerShape(30.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(0.08f))
    ) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}
