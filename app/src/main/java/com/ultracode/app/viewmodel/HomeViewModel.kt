package com.ultracode.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultracode.app.data.AppPreferences
import com.ultracode.app.data.ErrorLogStore
import com.ultracode.app.linux.InstallEvent
import com.ultracode.app.linux.LinuxEngine
import com.ultracode.app.linux.UbuntuInstaller
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val ubuntuInstalled: Boolean = false,
    val runtimeAvailable: Boolean = false,
    val runtimeProblem: String = "",
    val installing: Boolean = false,
    val installTitle: String = "Ready",
    val installDetail: String = "Install Ubuntu from Settings to start.",
    val installProgress: Float = 0f,
    val usedSpaceMb: Long = 0,
    val animationsEnabled: Boolean = true,
    val keepAlive: Boolean = true,
    val terminalFontSize: Int = 13
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = LinuxEngine(app)
    private val installer = UbuntuInstaller(app)
    private val prefs = AppPreferences(app)
    val logs = ErrorLogStore(app)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<HomeUiState> = _state

    fun refresh() { _state.value = load(_state.value) }

    fun installUbuntu() {
        if (_state.value.installing) return
        viewModelScope.launch {
            _state.value = _state.value.copy(installing = true, installProgress = 0f)
            installer.install { event ->
                when (event) {
                    is InstallEvent.Stage -> _state.value = _state.value.copy(
                        installTitle = event.title,
                        installDetail = event.detail
                    )
                    is InstallEvent.Progress -> _state.value = _state.value.copy(
                        installProgress = if (event.total > 0) event.downloaded.toFloat() / event.total else 0f,
                        installDetail = "${event.downloaded / 1024 / 1024} MB / ${if (event.total > 0) event.total / 1024 / 1024 else "?"} MB"
                    )
                }
            }.onFailure { e ->
                _state.value = load().copy(
                    installTitle = "Ubuntu install failed",
                    installDetail = e.message ?: "Unknown error",
                    installing = false
                )
                return@launch
            }
            _state.value = load().copy(
                installTitle = "Ubuntu is ready",
                installDetail = "Terminal, AI agents and Desktop sessions are now available.",
                installProgress = 1f,
                installing = false
            )
        }
    }

    fun resetUbuntu() {
        viewModelScope.launch {
            engine.rootfs.wipe()
            logs.record("settings/reset", "Ubuntu rootfs removed by user", com.ultracode.app.data.Severity.INFO)
            refresh()
        }
    }

    fun setAnimations(enabled: Boolean) {
        prefs.animationsEnabled = enabled
        refresh()
    }

    fun setKeepAlive(enabled: Boolean) {
        prefs.keepSessionsAlive = enabled
        refresh()
    }

    fun setFontSize(size: Int) {
        prefs.terminalFontSize = size
        refresh()
    }

    private fun load(previous: HomeUiState = HomeUiState()): HomeUiState = previous.copy(
        ubuntuInstalled = engine.isUbuntuInstalled,
        runtimeAvailable = engine.isRuntimeAvailable,
        runtimeProblem = engine.runtimeProblem(),
        usedSpaceMb = engine.rootfs.installedSizeBytes() / 1024 / 1024,
        animationsEnabled = prefs.animationsEnabled,
        keepAlive = prefs.keepSessionsAlive,
        terminalFontSize = prefs.terminalFontSize,
        installing = false
    )
}
