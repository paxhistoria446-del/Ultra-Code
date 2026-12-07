package com.ultracode.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Persistent, bounded logs. No API keys or complete environment maps are recorded. */
class ErrorLogStore(context: Context) {
    private val logDir = File(context.filesDir, "logs").apply { mkdirs() }
    private val logFile = File(logDir, "ultracode.log")

    val entries: StateFlow<List<LogEntry>> get() = sharedEntries

    init { reload() }

    @Synchronized
    fun record(source: String, message: String, severity: Severity = Severity.ERROR) {
        val clean = redact(message).take(20_000)
        val line = "${System.currentTimeMillis()}\t${severity.name}\t${source.replace('\t', ' ')}\t${clean.replace("\n", "\\n")}\n"
        if (logFile.exists() && logFile.length() > MAX_BYTES) rotate()
        logFile.appendText(line)
        reload()
    }

    @Synchronized
    fun clear() {
        logFile.delete()
        sharedEntries.value = emptyList()
    }

    @Synchronized
    fun allAsText(): String = sharedEntries.value.joinToString("\n\n") { entry ->
        "[${entry.formattedTime}] ${entry.severity} • ${entry.source}\n${entry.message}"
    }

    private fun reload() {
        sharedEntries.value = if (!logFile.exists()) emptyList() else logFile.readLines()
            .takeLast(250)
            .mapNotNull(::parse)
            .reversed()
    }

    private fun parse(line: String): LogEntry? {
        val p = line.split('\t', limit = 4)
        if (p.size != 4) return null
        return LogEntry(
            timestamp = p[0].toLongOrNull() ?: return null,
            severity = runCatching { Severity.valueOf(p[1]) }.getOrDefault(Severity.ERROR),
            source = p[2],
            message = p[3].replace("\\n", "\n")
        )
    }

    private fun rotate() {
        val old = File(logDir, "ultracode.previous.log")
        old.delete()
        logFile.renameTo(old)
    }

    private fun redact(input: String): String = input
        .replace(Regex("(?i)(api[_-]?key|token|password|secret)\\s*[:=]\\s*[^\\s]+"), "$1=<redacted>")
        .replace(Regex("(?i)bearer\\s+[a-z0-9._-]+"), "Bearer <redacted>")

    companion object {
        private const val MAX_BYTES = 1_000_000L
        private val sharedEntries = MutableStateFlow<List<LogEntry>>(emptyList())
    }
}

data class LogEntry(
    val timestamp: Long,
    val severity: Severity,
    val source: String,
    val message: String
) {
    val formattedTime: String get() = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
}

enum class Severity { INFO, WARNING, ERROR }
