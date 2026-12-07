package com.ultracode.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.HttpAuthHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ultracode.app.agents.AgentCatalog
import com.ultracode.app.ui.theme.UltraMint
import com.ultracode.app.ui.theme.UltraPurple
import com.ultracode.app.viewmodel.DesktopViewModel
import kotlinx.coroutines.delay

@Composable
fun DesktopPanel(viewModel: DesktopViewModel) {
    val state by viewModel.state.collectAsState()
    val agent = AgentCatalog.byId(state.activeAgentId)
    val accent = agent?.accent ?: UltraMint
    var showWeb by remember(state.webUrl) { mutableStateOf(state.webUrl != null) }

    AnimatedContent(
        targetState = state.activeAgentId + state.running,
        transitionSpec = {
            (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), initialScale = 0.82f) + fadeIn(tween(260))) togetherWith
                (scaleOut(tween(180), targetScale = 0.92f) + fadeOut(tween(180)))
        },
        label = "desktop-window"
    ) { _ ->
        Card(
            modifier = Modifier.fillMaxSize().padding(bottom = 8.dp).imePadding(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0D13).copy(alpha = 0.96f)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accent.copy(0.35f))
        ) {
            Column(Modifier.fillMaxSize()) {
                // Desktop window title bar
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF151822)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WindowDot(Color(0xFFFF5F57)) { viewModel.stop() }
                    Spacer(Modifier.width(7.dp))
                    WindowDot(Color(0xFFFEBC2E)) {}
                    Spacer(Modifier.width(7.dp))
                    WindowDot(Color(0xFF28C840)) { if (!state.running) viewModel.open(agent?.id) }
                    Spacer(Modifier.width(12.dp))
                    Text(state.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (state.webUrl != null) {
                        IconButton(onClick = { showWeb = !showWeb }) {
                            Icon(if (showWeb) Icons.Rounded.Terminal else Icons.Rounded.Web, "Toggle view")
                        }
                    }
                    IconButton(onClick = viewModel::stop, enabled = state.running) { Icon(Icons.Rounded.Stop, "Stop") }
                }
                if (state.message.isNotBlank()) {
                    Text(
                        state.message,
                        modifier = Modifier.fillMaxWidth().background(accent.copy(0.12f)).padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = accent
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (showWeb && state.webUrl != null) {
                        AgentWebView(state.webUrl!!)
                    } else {
                        TerminalOutput(state.terminal)
                    }
                }
                if (!(showWeb && state.webUrl != null)) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ls -la", "pwd", "clear", "apt update", "git status", "cd /root/projects").forEach { cmd ->
                            AssistChip(onClick = { viewModel.sendShortcut(cmd) }, label = { Text(cmd, fontFamily = FontFamily.Monospace) })
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.command,
                            onValueChange = viewModel::setCommand,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(if (agent != null) "${agent.name} üçün yazın..." else "bash əmri yazın...") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { viewModel.sendCommand() }),
                            shape = RoundedCornerShape(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(onClick = viewModel::sendCommand, enabled = state.running) {
                            Icon(Icons.AutoMirrored.Rounded.Send, "Send")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowDot(color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(14.dp).clip(CircleShape).background(color)
            .then(Modifier.padding(0.dp))
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(14.dp)) {}
    }
}

@Composable
private fun TerminalOutput(text: String) {
    val scroll = rememberScrollState()
    LaunchedEffect(text.length) { scroll.animateScrollTo(scroll.maxValue) }
    SelectionContainer {
        Text(
            text.ifBlank { "ultra:~$ " },
            modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(14.dp),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Color(0xFFC9FCE8)
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AgentWebView(url: String) {
    var loadKey by remember(url) { mutableStateOf(0) }
    var lastError by remember(url) { mutableStateOf<String?>(null) }

    // Retry while the local server is still starting.
    LaunchedEffect(lastError, loadKey) {
        if (lastError != null) {
            delay(2500)
            lastError = null
            loadKey++
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedHttpAuthRequest(view: WebView?, handler: HttpAuthHandler?, host: String?, realm: String?) {
                            handler?.proceed("opencode", "ultracode")
                        }
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (request?.isForMainFrame == true) lastError = error?.description?.toString() ?: "Server is starting"
                        }
                    }
                    loadUrl(url)
                }
            },
            update = { view -> if (loadKey > 0 && view.tag != loadKey) { view.tag = loadKey; view.loadUrl(url) } }
        )
        if (lastError != null) {
            Column(
                Modifier.fillMaxSize().background(Color(0xFF0B0D13)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                androidx.compose.material3.CircularProgressIndicator(color = UltraPurple)
                Spacer(Modifier.height(14.dp))
                Text("Desktop App açılır...", fontWeight = FontWeight.Bold)
                Text("Lokal server gözlənilir", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
