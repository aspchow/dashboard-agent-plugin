package com.phonepe.plugin.ui

import com.phonepe.plugin.data.MrWithChanges

/**
 * Represents every possible state of the MR viewer screen.
 * Mutually exclusive — prevents impossible state combinations.
 */
sealed interface DashboardUiState {
    data object Idle : DashboardUiState
    data object Loading : DashboardUiState
    data class Success(val mr: MrWithChanges) : DashboardUiState
    data class Error(val message: String) : DashboardUiState
}

