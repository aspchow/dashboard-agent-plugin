package com.phonepe.plugin.settings

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.Credentials
import com.intellij.credentialStore.generateServiceName
import com.intellij.ide.passwordSafe.PasswordSafe
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service

/**
 * Application-level persistent settings for the Dashboard Agent plugin.
 *
 * - Base URL and project path are stored in XML (non-sensitive).
 * - Private token is stored in the OS keychain via [PasswordSafe] (secure).
 */
@Service(Service.Level.APP)
@State(name = "DashboardAgentSettings", storages = [Storage("DashboardAgentSettings.xml")])
class DashboardSettings : PersistentStateComponent<DashboardSettings.State> {

    data class State(
        var gitlabBaseUrl: String = "https://gitlab.phonepe.com",
        var gitlabProjectPath: String = "android/phonepe-app-united",
    )

    private var myState = State()

    override fun getState(): State = myState
    override fun loadState(state: State) {
        myState = state.copy(
            gitlabBaseUrl = state.gitlabBaseUrl.lines().first().trim().trimEnd('/'),
            gitlabProjectPath = state.gitlabProjectPath.lines().first().trim(),
        )
    }

    // ── Secure token via PasswordSafe ───────────────────────────────────

    private val credentialAttributes = CredentialAttributes(
        generateServiceName("DashboardAgent", "GitLabToken")
    )

    fun getToken(): String =
        PasswordSafe.instance.getPassword(credentialAttributes).orEmpty()

    fun saveToken(token: String) {
        PasswordSafe.instance.set(credentialAttributes, Credentials("gitlab-token", token))
    }

    companion object {
        fun getInstance(): DashboardSettings = service()
    }
}
