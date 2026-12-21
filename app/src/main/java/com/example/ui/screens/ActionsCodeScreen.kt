package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.AgentIntentExecutor
import com.example.data.ActionStatus
import com.example.data.ActionType
import com.example.data.AgentAction
import com.example.data.CodeSnippet
import com.example.data.UiState
import com.example.ui.components.ActionLaunchBadge
import com.example.ui.components.CodeBlockCard
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarAmber
import com.example.viewmodel.StreamToolState

private val languages = listOf("Kotlin", "Python", "TypeScript", "Java", "SQL", "C++")

@Composable
fun ActionsCodeScreen(
    actionsState: UiState<List<AgentAction>>,
    snippetsState: UiState<List<CodeSnippet>>,
    codeToolState: StreamToolState,
    onUpdateActionStatus: (String, ActionStatus) -> Unit,
    onDeleteAction: (String) -> Unit,
    onContinueCode: (title: String, language: String, source: String, instruction: String) -> Unit,
    onDeleteSnippet: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSplitLaptop = maxWidth >= 900.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isSplitLaptop) 1240.dp else 820.dp)
                .padding(horizontal = if (isSplitLaptop) 20.dp else 16.dp),
        ) {
            Text(
                text = "Actions & Code",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
            )

            if (isSplitLaptop) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                            Text("Action Queue", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        }
                        ActionsListPane(
                            state = actionsState,
                            onUpdateStatus = onUpdateActionStatus,
                            onDelete = onDeleteAction,
                        )
                    }
                    Column(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Text("Code Vault & Continuation IDE", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        }
                        CodeVaultPane(
                            snippetsState = snippetsState,
                            codeToolState = codeToolState,
                            onContinueCode = onContinueCode,
                            onDeleteSnippet = onDeleteSnippet,
                        )
                    }
                }
            } else {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ObsidianContainer,
                    contentColor = NeonCyan,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = NeonCyan,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Action Queue") },
                        icon = { Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("tab_action_queue"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Code Vault") },
                        icon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("tab_code_vault"),
                    )
                }

                if (selectedTab == 0) {
                    ActionsListPane(
                        state = actionsState,
                        onUpdateStatus = onUpdateActionStatus,
                        onDelete = onDeleteAction,
                    )
                } else {
                    CodeVaultPane(
                        snippetsState = snippetsState,
                        codeToolState = codeToolState,
                        onContinueCode = onContinueCode,
                        onDeleteSnippet = onDeleteSnippet,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionsListPane(
    state: UiState<List<AgentAction>>,
    onUpdateStatus: (String, ActionStatus) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = SolarAmber.copy(alpha = 0.7f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No actions yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Say \"Hi\", \"MyGen, open YouTube\", or \"Open Settings\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(state.data, key = { it.id }) { action ->
                        val type = ActionType.fromRaw(action.actionType)
                        val status = ActionStatus.fromRaw(action.status)
                        val statusColor = when (status) {
                            ActionStatus.PENDING -> SolarAmber
                            ActionStatus.LAUNCHED -> NeonCyan
                            ActionStatus.COMPLETED -> EmeraldPulse
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianContainer,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusColor.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = "${type.label} · ${status.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val next = if (status == ActionStatus.COMPLETED) ActionStatus.PENDING else ActionStatus.COMPLETED
                                                onUpdateStatus(action.id, next)
                                            },
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Mark complete",
                                                tint = if (status == ActionStatus.COMPLETED) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDelete(action.id) },
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete action",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                                Text(action.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                if (!action.vendor.isNullOrBlank()) {
                                    Text("Vendor: ${action.vendor}", style = MaterialTheme.typography.bodySmall, color = SolarAmber)
                                }
                                if (!action.detail.isNullOrBlank()) {
                                    Text(action.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(10.dp))
                                ActionLaunchBadge(
                                    label = "Launch ${type.label}",
                                    onClick = {
                                        AgentIntentExecutor.execute(
                                            context = context,
                                            type = type,
                                            target = action.target,
                                            vendor = action.vendor,
                                            detail = action.detail,
                                        )
                                        onUpdateStatus(action.id, ActionStatus.LAUNCHED)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeVaultPane(
    snippetsState: UiState<List<CodeSnippet>>,
    codeToolState: StreamToolState,
    onContinueCode: (title: String, language: String, source: String, instruction: String) -> Unit,
    onDeleteSnippet: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Kotlin") }
    var sourceCode by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("Continue and complete this code cleanly with error handling.") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianContainer,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Continue or Refactor Code", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Snippet title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("code_title_input"),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        languages.forEach { lang ->
                            val selected = lang == language
                            Surface(
                                onClick = { language = lang },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) NeonCyan.copy(alpha = 0.16f) else ObsidianVoid,
                                border = BorderStroke(1.dp, if (selected) NeonCyan else ObsidianOutline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = sourceCode,
                        onValueChange = { sourceCode = it },
                        label = { Text("Paste existing code here...") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        minLines = 4,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth().testTag("code_source_input"),
                    )
                    OutlinedTextField(
                        value = instruction,
                        onValueChange = { instruction = it },
                        label = { Text("What should MyGen do?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onContinueCode(title, language, sourceCode, instruction) },
                        enabled = sourceCode.isNotBlank() && codeToolState !is StreamToolState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("continue_code_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Continue with MyGen", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (codeToolState !is StreamToolState.Idle) {
            item {
                when (codeToolState) {
                    is StreamToolState.Loading -> Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                    is StreamToolState.Streaming -> CodeBlockCard(language = language, code = codeToolState.text)
                    is StreamToolState.Success -> CodeBlockCard(language = "$language · Done", code = codeToolState.text)
                    is StreamToolState.Error -> Text(codeToolState.message, color = MaterialTheme.colorScheme.error)
                    else -> Unit
                }
            }
        }

        when (snippetsState) {
            is UiState.Success -> {
                if (snippetsState.data.isNotEmpty()) {
                    item {
                        Text(
                            "Saved in Local Vault",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(snippetsState.data, key = { it.id }) { snippet ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianContainer,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(snippet.title, style = MaterialTheme.typography.titleMedium)
                                        Text(snippet.language, style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                                    }
                                    IconButton(
                                        onClick = {
                                            title = snippet.title
                                            language = snippet.language
                                            sourceCode = snippet.sourceCode
                                        },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Load snippet", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteSnippet(snippet.id) },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete snippet", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                CodeBlockCard(
                                    language = snippet.language,
                                    code = snippet.continuation ?: snippet.sourceCode,
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
