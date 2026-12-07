package com.ultracode.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultracode.app.agents.AgentCatalog
import com.ultracode.app.agents.CodingAgent
import com.ultracode.app.data.ErrorLogStore
import com.ultracode.app.data.Severity
import com.ultracode.app.linux.LinuxEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AgentInstallState(
    val installingAgentId: String? = null,
    val installedAgentIds: Set<String> = emptySet(),
    val output: String = "",
    val selectedAgentId: String? = AgentCatalog.agents.firstOrNull()?.id
)

class AgentsViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = LinuxEngine(app)
    private val logs = ErrorLogStore(app)
    private val _state = MutableStateFlow(AgentInstallState())
    val state: StateFlow<AgentInstallState> = _state

    val agents: List<CodingAgent> = AgentCatalog.agents

    init { refreshInstalled() }

    fun select(id: String) { _state.value = _state.value.copy(selectedAgentId = id) }

    fun install(agent: CodingAgent) {
        if (_state.value.installingAgentId != null) return
        if (!engine.isUbuntuInstalled) {
            logs.record("agents/${agent.id}", "Ubuntu is not installed yet")
            _state.value = _state.value.copy(output = "Install Ubuntu first from Settings.\n")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(installingAgentId = agent.id, output = "Installing ${agent.name}...\n")
            val result = engine.run(agent.installCommand, timeoutMinutes = 45) { line ->
                _state.value = _state.value.copy(output = (_state.value.output + line + "\n").takeLast(16000))
            }
            if (result.isSuccess) {
                val verify = engine.run(agent.verifyCommand, timeoutMinutes = 2)
                if (verify.isSuccess) {
                    markInstalled(agent.id)
                    logs.record("agents/${agent.id}", "Installed ${agent.name}", Severity.INFO)
                    _state.value = _state.value.copy(output = _state.value.output + "\n${agent.name} is ready.\n")
                } else {
                    logs.record("agents/${agent.id}", "Install completed but verification failed: ${verify.output}")
                    _state.value = _state.value.copy(output = _state.value.output + "\nInstall finished, but verification failed. Check Error Logs.\n")
                }
            }
            _state.value = _state.value.copy(installingAgentId = null)
            refreshInstalled()
        }
    }

    fun refreshInstalled() {
        if (!engine.isUbuntuInstalled) return
        viewModelScope.launch {
            val installed = AgentCatalog.agents.filter { engine.run(it.verifyCommand, timeoutMinutes = 1).isSuccess }.map { it.id }.toSet()
            _state.value = _state.value.copy(installedAgentIds = installed)
        }
    }

    private fun markInstalled(id: String) {
        _state.value = _state.value.copy(installedAgentIds = _state.value.installedAgentIds + id)
    }
}
