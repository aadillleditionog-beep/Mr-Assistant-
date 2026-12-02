package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.ModelDefaults
import com.example.core.MrIdentity
import com.example.core.SettingsRegistry
import com.example.ui.theme.MrCrimson
import com.example.ui.theme.MrMint
import com.example.viewmodel.DataUiState
import com.example.viewmodel.MrAssistantViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileAndPersonalizationScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data

    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var addressStyle by remember(profile?.addressStyle) { mutableStateOf(profile?.addressStyle ?: "Sir") }
    var language by remember(profile?.preferredLanguage) { mutableStateOf(profile?.preferredLanguage ?: "Hinglish") }
    var script by remember(profile?.hinglishScript) { mutableStateOf(profile?.hinglishScript ?: "Devanagari") }
    var proactivity by remember(profile?.proactivityLevel) { mutableStateOf(profile?.proactivityLevel ?: "NORMAL") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Owner Profile", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Your Name (used by Mr in greetings)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("How Mr Addresses You", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sir", "Madam", "Name", "None").forEach { style ->
                            FilterChip(
                                selected = addressStyle == style,
                                onClick = { addressStyle = style },
                                label = { Text(style) }
                            )
                        }
                    }
                    Text(
                        text = MrIdentity.selfIntroHindi(nameInput),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Language & Script", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Hinglish", "Hindi", "English").forEach { lang ->
                            FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                        }
                    }
                    Text("Hinglish Display Script", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Devanagari", "Roman").forEach { sc ->
                            FilterChip(selected = script == sc, onClick = { script = sc }, label = { Text(sc) })
                        }
                    }
                    Text("Proactive Intelligence Level", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("OFF", "LOW", "NORMAL").forEach { level ->
                            FilterChip(selected = proactivity == level, onClick = { proactivity = level }, label = { Text(level) })
                        }
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.updateProfile(
                        displayName = nameInput.ifBlank { "Sir" },
                        addressStyle = addressStyle,
                        preferredLanguage = language,
                        hinglishScript = script,
                        proactivityLevel = proactivity
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button")
            ) {
                Text("Save Profile & Preferences")
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out of Google Account")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceAndAiSettingsScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ampSource by viewModel.amplitudeSource.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data
    val modelTier = profile?.aiModelTier ?: "AUTO"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gemini AI Model Selection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Routed securely through Firebase AI Logic + App Check (zero embedded API keys).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "AUTO" to "Auto (Flash)",
                            "FAST" to "Ultra Fast",
                            "DEEP" to "Deep Thinking"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = modelTier == key,
                                onClick = { viewModel.updateProfile(aiModelTier = key) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = "Active defaults: Flash=${ModelDefaults.DEFAULT_FLASH} • Lite=${ModelDefaults.FAST_LITE} • Deep=${ModelDefaults.DEEP_REASONING}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Voice Synthesis & Listening", style = MaterialTheme.typography.titleMedium)
                    Text("Speaking Speed (${String.format("%.1fx", settings.speechRate)})", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.speechRate,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(speechRate = v) } },
                        valueRange = 0.7f..1.6f
                    )
                    Text("Voice Pitch (${String.format("%.1fx", settings.speechPitch)})", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.speechPitch,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(speechPitch = v) } },
                        valueRange = 0.7f..1.4f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Auto-Detect Spoken Language", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.autoLanguageDetect,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoLanguageDetect = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Headset-Only Barge-In", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.bargeInHeadsetOnly,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(bargeInHeadsetOnly = v) } }
                        )
                    }
                    Text(
                        text = "Diagnostics — Orb Amplitude Source: ${ampSource.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsAndPrivacyScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onSignedOutAfterDelete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val auditLog by viewModel.aiAuditLog.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data
    val privacyMode = profile?.privacyMode ?: false

    var exportedPreview by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val permissions = buildList {
        add(Triple("Microphone (RECORD_AUDIO)", "Voice conversation & orb reactivity", Manifest.permission.RECORD_AUDIO))
        add(Triple("Camera (CAMERA)", "Camera Intelligence Q&A", Manifest.permission.CAMERA))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Triple("Notifications (POST_NOTIFICATIONS)", "Reminders & service status", Manifest.permission.POST_NOTIFICATIONS))
        }
        add(Triple("Contacts (READ_CONTACTS)", "Optional assisted dialer lookup", Manifest.permission.READ_CONTACTS))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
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
            // Privacy Mode Toggle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Disables cloud memory injection and cloud camera/screen image analysis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = privacyMode,
                        onCheckedChange = { enabled -> viewModel.updateProfile(privacyMode = enabled) },
                        modifier = Modifier.testTag("privacy_mode_switch")
                    )
                }
            }

            // Live Permissions Dashboard
            Text("Permissions Dashboard (Just-in-Time)", style = MaterialTheme.typography.titleMedium)
            permissions.forEach { (label, purpose, perm) ->
                val granted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = if (granted) MrMint else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall)
                            Text(purpose, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { viewModel.phoneControl.openAppDetailsSettings() }) {
                            Text(if (granted) "Manage" else "Settings")
                        }
                    }
                }
            }

            // What Mr Sent to AI Audit Log
            Text("What Mr Sent to AI (Session Log)", style = MaterialTheme.typography.titleMedium)
            if (auditLog.isEmpty()) {
                Text("No AI requests sent in this session yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
                auditLog.take(8).forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "${fmt.format(Date(entry.timestampMillis))} • ${entry.feature}" + if (entry.includedImage) " (Image)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Export & Delete Controls
            Text("Data & Account Controls", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        viewModel.exportAllData { json ->
                            exportedPreview = json
                            viewModel.phoneControl.shareTextContent(json, "Mr Data Export (JSON)")
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("export_data_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export JSON")
                }
                Button(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MrCrimson),
                    modifier = Modifier.weight(1f).testTag("delete_all_data_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Data")
                }
            }

            exportedPreview?.let {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Text(it.take(600), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Cloud Data?") },
            text = { Text("This permanently deletes your synced Mr profile, memories, tasks, conversation history, game logs, and workflows from Cloud Firestore.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MrCrimson),
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAllCloudData(onComplete = onSignedOutAfterDelete)
                    }
                ) { Text("Delete Permanently") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportAndAboutScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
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
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${MrIdentity.ASSISTANT_NAME} — v${MrIdentity.VERSION_LABEL}", style = MaterialTheme.typography.headlineMedium)
                    Text("Immutable Assistant Name: ${MrIdentity.ASSISTANT_NAME} • Wake Phrase: “${MrIdentity.WAKE_PHRASE}”", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "Voice-first native Android AI assistant powered by Firebase AI Logic (Gemini) and Cloud Firestore with zero hardcoded API keys.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Honest Android Capabilities & Out-of-Scope", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Mr will never root devices, bypass PIN/biometrics, record covertly, cheat in games, read banking/OTP screens, speak inside carrier phone calls, or silently delete photos. All consequential actions require your explicit tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OEM “Keep Mr Running” Guide", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Samsung, Xiaomi, Oppo/Realme, Vivo, and OnePlus may pause background services to save battery. Open App Info -> Battery -> Unrestricted to improve reliability.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = { viewModel.phoneControl.openAppDetailsSettings() }) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Android App Info")
                    }
                }
            }

            HorizontalDivider()
            Text(
                "Registered Settings Contract: ${SettingsRegistry.specs.size} active settings wired to runtime consumers.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
