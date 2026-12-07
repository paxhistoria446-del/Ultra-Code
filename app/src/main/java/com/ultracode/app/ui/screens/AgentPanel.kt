package com.ultracode.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.agents.CodingAgent
import com.ultracode.app.ui.theme.Surface1
import com.ultracode.app.viewmodel.AgentsViewModel

@Composable
fun AgentPanel(viewModel: AgentsViewModel, onOpen: (CodingAgent) -> Unit) {
    val state by viewModel.state.collectAsState()

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                "AI Coding Agents Ubuntu daxilində quraşdırılır və Chat bölməsində Desktop App kimi açılır.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(viewModel.agents, key = { it.id }) { agent ->
            AgentCard(
                agent = agent,
                installed = agent.id in state.installedAgentIds,
                installing = state.installingAgentId == agent.id,
                busy = state.installingAgentId != null,
                onInstall = { viewModel.install(agent) },
                onOpen = { onOpen(agent) }
            )
        }
        item {
            AnimatedVisibility(
                visible = state.output.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF05060A)),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, Color.White.copy(0.08f))
                ) {
                    Text(
                        state.output.takeLast(5000),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState(Int.MAX_VALUE))
                            .padding(14.dp),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color(0xFFB7F7DE)
                    )
                }
            }
        }
    }
}

@Composable
private fun AgentCard(
    agent: CodingAgent,
    installed: Boolean,
    installing: Boolean,
    busy: Boolean,
    onInstall: () -> Unit,
    onOpen: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(1f, 1.08f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "scale")

    Card(
        colors = CardDefaults.cardColors(containerColor = Surface1.copy(0.82f)),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, agent.accent.copy(if (installed) 0.55f else 0.18f)),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .scale(if (installing) scale else 1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(agent.accent, agent.accent.copy(0.45f)))),
                    contentAlignment = Alignment.Center
                ) { Text(agent.name.take(1), fontWeight = FontWeight.Black, color = Color(0xFF07080C)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(agent.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        if (installed) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.CheckCircle, "Installed", tint = agent.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(agent.tagline, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.padding(top = 10.dp))
            Text(agent.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.padding(top = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (installed) {
                    Button(onClick = onOpen, colors = ButtonDefaults.buttonColors(containerColor = agent.accent, contentColor = Color(0xFF07080C))) {
                        Icon(Icons.Rounded.OpenInNew, null); Spacer(Modifier.width(8.dp)); Text("Aç")
                    }
                    OutlinedButton(onClick = onInstall, enabled = !busy) { Text("Yenilə") }
                } else {
                    Button(onClick = onInstall, enabled = !busy) {
                        if (installing) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp)); Text("Quraşdırılır...")
                        } else {
                            Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("Desktop App kimi yüklə")
                        }
                    }
                }
            }
        }
    }
}
