package com.phonepe.plugin.ui

import com.intellij.openapi.Disposable
import com.phonepe.plugin.data.GitLabApi
import com.phonepe.plugin.settings.DashboardSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * State holder for the Dashboard Agent tool window.
 *
 * Owns all business logic and exposes immutable [StateFlow]s to the UI.
 * Implements [Disposable] so IntelliJ cancels coroutines when the
 * tool window is closed.
 *
 * Fixes from code review:
 *  - SRP: UI composable no longer contains business logic
 *  - Thread safety: state written only via StateFlow (thread-safe)
 *  - Structured concurrency: scope tied to Disposable lifecycle
 *  - Cancellation: repeated clicks cancel the previous fetch
 */
class DashboardViewModel(
    private val api: GitLabApi,
    private val settings: DashboardSettings,
) : Disposable {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Idle)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null

    /**
     * Fetches MR changes from GitLab.
     * Cancels any in-flight request before starting a new one.
     */
    fun fetchMr(token: String, mrIid: Int) {
        fetchJob?.cancel()
        _uiState.value = DashboardUiState.Loading

        fetchJob = scope.launch {
            try {
                // Save token on background thread (slow PasswordSafe op)
                settings.saveToken(token)

                val projectPath = settings.state.gitlabProjectPath.ifBlank { return@launch }
                api.fetchMrChanges(token, projectPath, mrIid)
                    .onSuccess { _uiState.value = DashboardUiState.Success(it) }
                    .onFailure { _uiState.value = DashboardUiState.Error(it.message ?: "Unknown error") }
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error("${e::class.simpleName}: ${e.message ?: "Unknown error"}")
            }
        }
    }


    override fun dispose() {
        scope.cancel("ToolWindow disposed")
    }
}
