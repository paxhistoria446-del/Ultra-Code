package com.ultracode.app.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultracode.app.agents.AgentCatalog
import com.ultracode.app.agents.AgentSurface
import com.ultracode.app.agents.CodingAgent
import com.ultracode.app.data.ErrorLogStore
import com.ultracode.app.data.Severity
import com.ultracode.app.linux.InteractiveShell
import com.ultracode.app.linux.LinuxEngine
import com.ultracode.app.linux.LinuxSessionService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DesktopUiState(
    val activeAgentId: String = "terminal",
    val title: String = "Ubuntu Terminal",
    val terminal: String = "",
    val command: String = "",
    val webUrl: String? = null,
    val running: Boolean = false,
    val message: String = ""
)

class DesktopViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = LinuxEngine(app)
    private val logs = ErrorLogStore(app)
    private val _state = MutableStateFlow(DesktopUiState())
    val state: StateFlow<DesktopUiState> = _state

    private var shell: InteractiveShell? = null
    private var readerJob: Job? = null
    private var serverJob: Job? = null

    fun open(agentId: String?) {
        val agent = AgentCatalog.byId(agentId)
        val title = agent?.name ?: "Ubuntu Terminal"
        _state.value = DesktopUiState(activeAgentId = agent?.id ?: "terminal", title = title, message = "Starting $title...")
        keepForegroundSession()
        if (!engine.isUbuntuInstalled) {
            _state.value = _state.value.copy(message = "Ubuntu is not installed. Go to Settings and install Ubuntu first.")
            return
        }
        if (agent?.surface == AgentSurface.WEB && agent.webCommand != null && agent.webPort != null) {
            startWebAgent(agent)
        } else {
            startTerminal(agent)
        }
    }

    fun setCommand(command: String) { _state.value = _state.value.copy(command = command) }

    fun sendCommand() {
        val cmd = _state.value.command.trim()
        if (cmd.isBlank()) return
        shell?.send(cmd)
        _state.value = _state.value.copy(terminal = _state.value.terminal + "\n$ $cmd\n", command = "")
    }

    fun sendShortcut(text: String) {
        shell?.send(text)
        _state.value = _state.value.copy(terminal = _state.value.terminal + "\n$ $text\n")
    }

    fun stop() {
        shell?.close(); shell = null
        readerJob?.cancel(); serverJob?.cancel()
        stopForegroundSession()
        _state.value = _state.value.copy(running = false, message = "Session stopped")
    }

    private fun startTerminal(agent: CodingAgent?) {
        shell?.close()
        val created = engine.openShell()
        if (created == null) {
            _state.value = _state.value.copy(message = engine.runtimeProblem())
            return
        }
        shell = created
        _state.value = _state.value.copy(running = true, terminal = "", message = "${_state.value.title} opened")
        readerJob = viewModelScope.launch(Dispatchers.IO) {
            while (created.isAlive) {
                val line = runCatching { created.reader.readLine() }.getOrNull() ?: break
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(terminal = (_state.value.terminal + line + "\n").takeLast(30000))
                }
            }
        }
        agent?.let { created.send(it.launchCommand) }
    }

    private fun startWebAgent(agent: CodingAgent) {
        _state.value = _state.value.copy(
            running = true,
            webUrl = "http://127.0.0.1:${agent.webPort}",
            terminal = "Starting ${agent.name} web server...\n",
            message = "A desktop web window will load after the local server starts."
        )
        serverJob = viewModelScope.launch {
            val result = engine.run(agent.webCommand ?: agent.launchCommand, timeoutMinutes = 12) { line ->
                _state.value = _state.value.copy(terminal = (_state.value.terminal + line + "\n").takeLast(30000))
            }
            if (!result.isSuccess) {
                logs.record("desktop/${agent.id}", result.output)
                _state.value = _state.value.copy(message = "${agent.name} stopped. Check Error Logs.")
            }
        }
        viewModelScope.launch {
            delay(2800)
            _state.value = _state.value.copy(webUrl = "http://127.0.0.1:${agent.webPort}")
        }
    }

    private fun keepForegroundSession() {
        runCatching {
            val intent = Intent(getApplication(), LinuxSessionService::class.java)
            getApplication<Application>().startForegroundService(intent)
        }.onFailure { logs.record("service/start", it.stackTraceToString(), Severity.WARNING) }
    }

    private fun stopForegroundSession() {
        runCatching {
            val intent = Intent(getApplication(), LinuxSessionService::class.java).apply { action = LinuxSessionService.ACTION_STOP }
            getApplication<Application>().startService(intent)
        }
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}
