package com.phonepe.plugin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import com.phonepe.plugin.data.GitLabApiImpl
import com.phonepe.plugin.data.MrDiff
import com.phonepe.plugin.data.MrWithChanges
import com.phonepe.plugin.settings.DashboardSettings
import org.jetbrains.jewel.bridge.JewelComposePanel
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import javax.swing.JComponent

/**
 * Factory registered in plugin.xml.
 * Creates the ViewModel, ties its lifecycle to the tool window's Disposable.
 */
class DashboardToolWindowFactory : ToolWindowFactory {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val viewModel = DashboardViewModel(
            api = GitLabApiImpl.getInstance(),
            settings = DashboardSettings.getInstance(),
        )
        // Cancel coroutines when the tool window is closed
        Disposer.register(toolWindow.disposable, viewModel)

        val panel = createComposePanel(viewModel)
        val content = ContentFactory.getInstance().createContent(panel, null, false)
        toolWindow.contentManager.addContent(content)
    }

    override fun shouldBeAvailable(project: Project) = true

    private fun createComposePanel(viewModel: DashboardViewModel): JComponent {
        return JewelComposePanel(focusOnClickInside = true) {
            DashboardScreen(viewModel)
        }
    }
}

// ─── Screen ─────────────────────────────────────────────────────────────────

@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val settings = remember { DashboardSettings.getInstance() }

    var tokenField by remember { mutableStateOf(TextFieldValue(settings.getToken())) }
    var mrIdField by remember { mutableStateOf(TextFieldValue("")) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {

        // ── Header ──────────────────────────────────────────────────────
        Text("GitLab MR Viewer", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Project: ${settings.state.gitlabProjectPath}", fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))

        // ── Token field ─────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        ) {
            Text("Token:", fontSize = 12.sp, modifier = Modifier.width(100.dp))
            TextField(
                value = tokenField,
                onValueChange = { tokenField = it },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(12.dp))

        // ── MR input row ────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("MR ID:", fontSize = 13.sp)
            TextField(
                value = mrIdField,
                onValueChange = { new ->
                    val filtered = new.text.filter { it.isDigit() }
                    mrIdField = TextFieldValue(filtered, new.selection)
                },
                modifier = Modifier.width(100.dp),
            )
            DefaultButton(
                onClick = {
                    val mrIid = mrIdField.text.toIntOrNull() ?: return@DefaultButton
                    viewModel.fetchMr(tokenField.text, mrIid)
                },
                enabled = uiState !is DashboardUiState.Loading,
            ) {
                Text(if (uiState is DashboardUiState.Loading) "Loading…" else "Fetch MR")
            }
        }

        Spacer(Modifier.height(8.dp))

        // ── Content based on state ──────────────────────────────────────
        when (val state = uiState) {
            is DashboardUiState.Idle -> { /* nothing */ }
            is DashboardUiState.Loading -> {
                Text("Fetching MR data…", fontSize = 12.sp)
            }
            is DashboardUiState.Error -> {
                Text("⚠ ${state.message}", fontSize = 12.sp)
            }
            is DashboardUiState.Success -> {
                MrHeaderCard(state.mr)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Changed Files  (${state.mr.changes.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(state.mr.changes) { diff -> DiffRow(diff) }
                }
            }
        }
    }
}

// ─── Reusable composables ───────────────────────────────────────────────────

@Composable
private fun MrHeaderCard(mr: MrWithChanges) {
    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Text("!${mr.iid}  ${mr.title}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(
            "${mr.sourceBranch} → ${mr.targetBranch}   |   ${mr.state}   |   ${mr.author?.name ?: "unknown"}",
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun DiffRow(diff: MrDiff) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(diff.statusLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(diff.displayPath, fontSize = 12.sp)
    }
}

