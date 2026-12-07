package com.ultracode.app.linux

import android.content.Context
import com.ultracode.app.data.ErrorLogStore
import com.ultracode.app.data.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

/** One finished command. */
data class CommandResult(val exitCode: Int, val output: String) {
    val isSuccess: Boolean get() = exitCode == 0
}

/**
 * Runs commands inside the Ubuntu guest and streams their output line by line.
 * Every non-zero exit is written to the error log so the Logs screen can show it.
 */
class LinuxEngine(
    private val context: Context,
    val rootfs: Rootfs = Rootfs(context),
    private val logs: ErrorLogStore = ErrorLogStore(context)
) {
    private val proot = Proot(context, rootfs)

    val isRuntimeAvailable: Boolean get() = proot.isAvailable
    fun runtimeProblem(): String = proot.unavailableReason()
    val isUbuntuInstalled: Boolean get() = rootfs.isInstalled

    suspend fun run(
        command: String,
        workDir: String = "/root",
        timeoutMinutes: Long = 30,
        onLine: (String) -> Unit = {}
    ): CommandResult = withContext(Dispatchers.IO) {
        if (!proot.isAvailable) {
            val reason = proot.unavailableReason()
            logs.record("linux/runtime", reason)
            onLine(reason)
            return@withContext CommandResult(127, reason)
        }
        proot.prepare()

        val builder = ProcessBuilder(proot.argv(command, workDir)).redirectErrorStream(true)
        builder.directory(rootfs.base)
        proot.applyHostEnv(builder)

        val collected = StringBuilder()
        val process = try {
            builder.start()
        } catch (t: Throwable) {
            val message = "Failed to start proot: ${t.message}\ncommand: $command"
            logs.record("linux/spawn", message)
            onLine(message)
            return@withContext CommandResult(126, message)
        }

        try {
            process.outputStream.close()
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    collected.appendLine(line)
                    onLine(line)
                }
            }
            val finished = process.waitFor(timeoutMinutes, TimeUnit.MINUTES)
            val code = if (finished) process.exitValue() else { process.destroyForcibly(); 124 }
            if (code != 0) {
                logs.record(
                    source = "linux/exit=$code",
                    message = "command: $command\n\n${collected.toString().takeLast(8000)}",
                    severity = if (code == 124) Severity.WARNING else Severity.ERROR
                )
            }
            CommandResult(code, collected.toString())
        } catch (t: Throwable) {
            process.destroyForcibly()
            val message = "${t::class.java.simpleName}: ${t.message}\ncommand: $command"
            logs.record("linux/run", message)
            CommandResult(125, message)
        }
    }

    /** Long-lived interactive shell used by the terminal window. */
    fun openShell(workDir: String = "/root"): InteractiveShell? {
        if (!proot.isAvailable) return null
        proot.prepare()
        val builder = ProcessBuilder(proot.argv("exec /bin/bash --login -i", workDir))
            .redirectErrorStream(true)
        builder.directory(rootfs.base)
        proot.applyHostEnv(builder)
        return runCatching { InteractiveShell(builder.start()) }
            .onFailure { logs.record("linux/shell", it.stackTraceToString()) }
            .getOrNull()
    }
}

class InteractiveShell(private val process: Process) {
    private val writer = OutputStreamWriter(process.outputStream)
    val reader: BufferedReader = BufferedReader(InputStreamReader(process.inputStream))

    val isAlive: Boolean get() = process.isAlive

    fun send(line: String) {
        runCatching {
            writer.write(line)
            writer.write("\n")
            writer.flush()
        }
    }

    fun close() {
        runCatching { writer.close() }
        process.destroyForcibly()
    }
}
