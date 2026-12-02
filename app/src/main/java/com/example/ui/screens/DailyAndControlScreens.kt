package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ProposedToolAction
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.ui.components.ConfirmationGateSheet
import com.example.viewmodel.DataUiState
import com.example.viewmodel.MrAssistantViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLifeScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.requestConfirmationForTool(
                            ProposedToolAction("create_calendar_event", "Mr Daily Plan Review")
                        )
                    }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Add to device Calendar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add task or reminder")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Daily Briefing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "“Mr, आज मुझे क्या करना है?” — speaks your top priorities.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { viewModel.generateDailyBriefing() },
                        modifier = Modifier.testTag("daily_briefing_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Brief Me")
                    }
                }
            }

            when (val st = tasksState) {
                is DataUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                is DataUiState.Error -> Text(st.message, color = MaterialTheme.colorScheme.error)
                is DataUiState.Success -> {
                    if (st.data.isEmpty()) {
                        Text(
                            "No tasks or reminders yet. Tap + to add a Personal, Study, Work, or Content task.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(st.data, key = { it.id }) { task ->
                                val completed = task.status == "COMPLETED"
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = completed,
                                            onCheckedChange = { viewModel.toggleTask(task) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = buildString {
                                                    append(TaskCategory.fromRaw(task.category).displayName)
                                                    append(" • ")
                                                    append(task.priority)
                                                    if (task.dueLabel.isNotBlank()) append(" • ${task.dueLabel}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (task.notes.isNotBlank()) {
                                                Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete task")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    session.pendingConfirmation?.let { pending ->
        ConfirmationGateSheet(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }

    if (showAddDialog) {
        var taskTitle by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var dueLabel by remember { mutableStateOf("Today") }
        var category by remember { mutableStateOf(TaskCategory.PERSONAL) }
        var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Task / Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = taskTitle, onValueChange = { taskTitle = it }, label = { Text("Title") })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") })
                    OutlinedTextField(value = dueLabel, onValueChange = { dueLabel = it }, label = { Text("Due / Reminder time") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        TaskCategory.entries.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.displayName) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.displayName) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (taskTitle.isNotBlank()) {
                        viewModel.addTask(taskTitle, notes, category, priority, dueLabel)
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResearchScreen(
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Internet Research") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Powered by Gemini with live Google Search Grounding. Only real returned source URLs are displayed — Mr never invents citations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Research topic, comparison, or fact-check") },
                placeholder = { Text("e.g., Free Fire MAX latest OB update patch notes") },
                modifier = Modifier.fillMaxWidth().testTag("research_query_input")
            )

            Button(
                onClick = { if (query.isNotBlank()) viewModel.runWebResearch(query) },
                enabled = !session.sendingToAi && query.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_research_button")
            ) {
                Icon(Icons.Filled.Public, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Search & Verify with Sources")
            }

            if (session.sendingToAi) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Searching Google & verifying facts…")
                }
            }

            session.lastResearchAnswer?.let { answer ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Verified Research Report", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(answer, style = MaterialTheme.typography.bodyMedium)

                        if (session.lastResearchSources.isNotEmpty()) {
                            Text("Sources", style = MaterialTheme.typography.labelLarge)
                            session.lastResearchSources.forEach { src ->
                                AssistChip(
                                    onClick = { viewModel.phoneControl.openUrl(src.url) },
                                    label = { Text(src.title.take(48)) },
                                    trailingIcon = { Icon(Icons.Filled.OpenInNew, contentDescription = "Open source", Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneControlScreen(
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    var torchOn by remember { mutableStateOf(false) }
    var appQuery by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var messageDraft by remember { mutableStateOf("") }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.refreshTelemetry() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Phone Control & Messaging") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Real Device Telemetry
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryCard(
                    icon = Icons.Filled.BatteryStd,
                    label = "Battery",
                    value = "${telemetry.batteryPercent}%",
                    sub = if (telemetry.isCharging) "Charging" else "Discharging",
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    icon = Icons.Filled.Storage,
                    label = "Free Space",
                    value = String.format(Locale.US, "%.1f GB", telemetry.freeStorageGb),
                    sub = String.format(Locale.US, "of %.0f GB", telemetry.totalStorageGb),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryCard(
                    icon = Icons.Filled.Wifi,
                    label = "Network",
                    value = telemetry.networkSummary,
                    sub = "Tap panel to toggle",
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    icon = Icons.Filled.VolumeUp,
                    label = "Media Vol",
                    value = "${telemetry.volumePercent}%",
                    sub = "Hardware stream",
                    modifier = Modifier.weight(1f)
                )
            }

            actionFeedback?.let {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            // Quick Reversible Local Controls (L1)
            Text("Local Controls (L1)", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        torchOn = !torchOn
                        val r = viewModel.phoneControl.toggleFlashlight(torchOn)
                        actionFeedback = "[${r.honestyLabel}] ${r.message}"
                    },
                    modifier = Modifier.weight(1f).testTag("toggle_flashlight_button")
                ) {
                    Icon(Icons.Filled.FlashlightOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (torchOn) "Torch Off" else "Torch On")
                }
                OutlinedButton(
                    onClick = {
                        val r = viewModel.phoneControl.openSettingsPanel("internet")
                        actionFeedback = "[${r.honestyLabel}] ${r.message}"
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Wi-Fi Panel")
                }
            }

            // Open Installed App by Label
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = appQuery,
                    onValueChange = { appQuery = it },
                    label = { Text("Open app (YouTube, Instagram, Free Fire MAX)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val r = viewModel.phoneControl.openAppByLabel(appQuery)
                    actionFeedback = "[${r.honestyLabel}] ${r.message}"
                }) { Text("Open") }
            }

            // Calling, Messaging & Social Hand-offs (L2 Confirmation Gate Required)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Calling, Messaging & Social Hand-off (L2 Confirmed)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Mr opens your native Dialer, WhatsApp, SMS, or Android Share Sheet only after your explicit confirmation. Mr never speaks inside carrier calls or sends messages silently.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("Phone number (with country code, e.g. +91...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it },
                        label = { Text("Message or social caption draft") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                viewModel.requestConfirmationForTool(ProposedToolAction("call_contact", recipient))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dial")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.requestConfirmationForTool(ProposedToolAction("draft_whatsapp", "$recipient|$messageDraft"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.requestConfirmationForTool(ProposedToolAction("share_content", messageDraft.ifBlank { "Shared from Mr" }))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }

    session.pendingConfirmation?.let { pending ->
        ConfirmationGateSheet(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }
}

@Composable
private fun TelemetryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowsScreen(
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val workflowsState by viewModel.workflowsState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Automation Engine") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_workflow_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Create workflow")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Safe, visible, stoppable routines with hard iteration caps. Blocked by policy: game auto-clickers, ad bots, banking/OTP automation, and spam messaging.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            when (val st = workflowsState) {
                is DataUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                is DataUiState.Error -> Text(st.message, color = MaterialTheme.colorScheme.error)
                is DataUiState.Success -> {
                    if (st.data.isEmpty()) {
                        Text(
                            "No routines created yet. Tap + to create a capped device check or reminder routine.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            items(st.data, key = { it.id }) { wf ->
                                val isRunning = session.runningWorkflowId == wf.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(wf.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(wf.stepsSummary, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                "Status: ${wf.status} • Cap: ${wf.completedIterations}/${wf.maxIterations} • Interval: ${wf.repeatIntervalSec}s",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            if (isRunning) viewModel.stopAllSessions()
                                            else viewModel.requestStartWorkflow(wf)
                                        }) {
                                            Icon(
                                                if (isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = if (isRunning) "Stop workflow" else "Run workflow"
                                            )
                                        }
                                        IconButton(onClick = { viewModel.deleteWorkflow(wf.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete workflow")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    session.pendingConfirmation?.let { pending ->
        ConfirmationGateSheet(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var steps by remember { mutableStateOf("Refresh device battery & storage telemetry") }
        var interval by remember { mutableStateOf("10") }
        var maxCap by remember { mutableStateOf("3") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Safe Workflow") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") })
                    OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Registered Tool Steps") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = interval,
                            onValueChange = { interval = it.filter(Char::isDigit) },
                            label = { Text("Interval (sec)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxCap,
                            onValueChange = { maxCap = it.filter(Char::isDigit) },
                            label = { Text("Max Runs (1-20)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addWorkflow(
                            name = name,
                            triggerLabel = "Manual (Confirmed)",
                            stepsSummary = steps,
                            repeatSec = interval.toIntOrNull() ?: 5,
                            maxIter = (maxCap.toIntOrNull() ?: 3).coerceIn(1, 20)
                        )
                        showCreate = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}
