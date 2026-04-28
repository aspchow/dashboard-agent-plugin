package com.phonepe.plugin.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data models mapping to GitLab REST API JSON responses.
 * Uses kotlinx.serialization with @SerialName for snake_case mapping.
 */

@Serializable
data class MrDiff(
    @SerialName("old_path") val oldPath: String = "",
    @SerialName("new_path") val newPath: String = "",
    @SerialName("new_file") val isNewFile: Boolean = false,
    @SerialName("renamed_file") val isRenamed: Boolean = false,
    @SerialName("deleted_file") val isDeleted: Boolean = false,
    val diff: String = "",
) {
    val statusLabel: String
        get() = when {
            isNewFile -> "A"
            isDeleted -> "D"
            isRenamed -> "R"
            else -> "M"
        }

    val displayPath: String
        get() = if (isRenamed) "$oldPath → $newPath" else newPath
}

@Serializable
data class MrWithChanges(
    val iid: Int = 0,
    val title: String = "",
    val state: String = "",
    @SerialName("source_branch") val sourceBranch: String = "",
    @SerialName("target_branch") val targetBranch: String = "",
    val author: MrAuthor? = null,
    @SerialName("web_url") val webUrl: String = "",
    val changes: List<MrDiff> = emptyList(),
)

@Serializable
data class MrAuthor(
    val name: String = "",
    val username: String = "",
)
