package com.phonepe.plugin.data

/**
 * Abstraction over the GitLab REST API.
 * Domain/UI depend on this interface, never on HTTP details (DIP).
 */
interface GitLabApi {
    fun fetchMrChanges(token: String, projectPath: String, mrIid: Int): Result<MrWithChanges>
}

