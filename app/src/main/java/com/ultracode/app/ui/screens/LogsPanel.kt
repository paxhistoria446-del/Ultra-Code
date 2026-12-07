package com.ultracode.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.data.LogEntry
import com.ultracode.app.data.Severity
import com.ultracode.app.ui.theme.Surface1
import com.ultracode.app.viewmodel.LogsViewModel

@Composable
fun LogsPanel(viewModel: LogsViewModel) {
    val entries by viewModel.entries.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(viewModel.allText().ifBlank { "No errors." }))
                    Toast.makeText(context, "Bütün loglar kopyalandı", Toast.LENGTH_SHORT).show()
                },
                enabled = entries.isNotEmpty()
            ) { Icon(Icons.Rounded.ContentCopy, null); Spacer(Modifier.width(8.dp)); Text("Hamısını kopyala") }
            OutlinedButton(onClick = viewModel::clear, enabled = entries.isNotEmpty()) {
                Icon(Icons.Rounded.DeleteSweep, null); Spacer(Modifier.width(6.dp)); Text("Təmizlə")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Xəta yoxdur. Hər şey qaydasındadır.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                items(entries, key = { "${it.timestamp}-${it.source}-${it.message.hashCode()}" }) { entry ->
                    LogCard(entry) {
                        clipboard.setText(AnnotatedString("[${entry.formattedTime}] ${entry.severity} • ${entry.source}\n${entry.message}"))
                        Toast.makeText(context, "Xəta kopyalandı", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

@Composable
private fun LogCard(entry: LogEntry, onCopy: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val color = when (entry.severity) {
        Severity.ERROR -> Color(0xFFFF647C)
        Severity.WARNING -> Color(0xFFFFC857)
        Severity.INFO -> Color(0xFF24E2B1)
    }
    Card(
        onClick = { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = Surface1.copy(0.85f)),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, color.copy(0.35f)),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${entry.severity} • ${entry.source}", color = color, fontWeight = FontWeight.Bold)
                    Text(entry.formattedTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onCopy) { Icon(Icons.Rounded.ContentCopy, "Kopyala") }
            }
            SelectionContainer {
                Text(
                    if (expanded) entry.message else entry.message.lines().take(4).joinToString("\n"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!expanded && entry.message.lines().size > 4) {
                Text("Tam görmək üçün toxun", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
