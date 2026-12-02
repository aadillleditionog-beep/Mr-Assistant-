package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.MrIdentity
import com.example.core.MrMode
import com.example.core.OrbState
import com.example.ui.components.ConfirmationGateSheet
import com.example.ui.components.MrOrb
import com.example.ui.components.PrivacyIndicatorStrip
import com.example.ui.theme.MrCrimson
import com.example.ui.theme.MrCrimsonContainer
import com.example.ui.theme.MrMint
import com.example.viewmodel.MrAssistantViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MrAssistantViewModel,
    onOpenDrawer: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val amplitude by viewModel.audioAmplitude.collectAsStateWithLifecycle()

    var showKeyboardBar by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }
    var showModeMenu by remember { mutableStateOf(false) }
    var showWakeSheet by remember { mutableStateOf(false) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            showKeyboardBar = true
        }
        pendingMicAction = null
    }

    fun runWithMicPermission(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val bgPreset = settings.backgroundPreset
    val bgModifier = if (bgPreset.secondaryColor != null) {
        Modifier.background(Brush.verticalGradient(listOf(bgPreset.primaryColor, bgPreset.secondaryColor)))
    } else {
        Modifier.background(
            if (settings.themeMode == com.example.ui.theme.AppThemeMode.DARK) {
                MaterialTheme.colorScheme.background
            } else {
                bgPreset.primaryColor
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().then(bgModifier)) {
        // Optional user-selected background image with legibility scrim
        if (settings.backgroundImageUri.isNotBlank()) {
            AsyncImage(
                model = settings.backgroundImageUri,
                contentDescription = "Custom assistant background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TOP BAR: Hamburger | Centered Status Chip | Mode Chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(48.dp).testTag("open_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.cd_open_drawer)
                    )
                }

                // Centered real status chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("home_status_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val dotColor = when (session.orbState) {
                            OrbState.LISTENING -> MrMint
                            OrbState.SPEAKING -> MaterialTheme.colorScheme.primary
                            OrbState.PROCESSING -> MaterialTheme.colorScheme.secondary
                            OrbState.WAKE_ARMED -> MaterialTheme.colorScheme.tertiary
                            OrbState.ERROR -> MrCrimson
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = if (session.liveConversationActive) {
                                "Live • ${session.liveSessionSeconds}s"
                            } else {
                                session.orbState.statusLabel
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Right Mode selector chip
                Box {
                    Surface(
                        onClick = { showModeMenu = true },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.testTag("mode_selector_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Select assistant mode",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = session.activeMode.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showModeMenu,
                        onDismissRequest = { showModeMenu = false }
                    ) {
                        MrMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.displayName) },
                                onClick = {
                                    showModeMenu = false
                                    viewModel.setMode(mode)
                                    when (mode) {
                                        MrMode.CAMERA_INTELLIGENCE -> onNavigate(MrRoutes.CAMERA_SETTINGS)
                                        MrMode.SCREEN_UNDERSTANDING -> onNavigate(MrRoutes.SCREEN_UNDERSTANDING)
                                        MrMode.GAMING -> onNavigate(MrRoutes.GAMING)
                                        MrMode.RESEARCH -> onNavigate(MrRoutes.RESEARCH)
                                        MrMode.DAILY_PLANNER -> onNavigate(MrRoutes.TASKS)
                                        else -> Unit
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Running workflow / status / error banner (honest, compact)
            if (session.runningWorkflowLabel != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Running: ${session.runningWorkflowLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = { viewModel.stopAllSessions() }) {
                            Text("Stop")
                        }
                    }
                }
            }

            if (session.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearBanner() }) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            // 2. CENTER: Generous White Space + Animated Audio-Reactive MrOrb
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                MrOrb(
                    orbState = session.orbState,
                    audioAmplitudeProvider = { amplitude },
                    preset = settings.orbPreset,
                    style = settings.orbStyle,
                    sizeDp = settings.orbSizeDp.dp,
                    glowIntensity = settings.orbGlowIntensity,
                    animationSpeed = settings.orbAnimationSpeed,
                    reduceMotion = settings.reduceMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        runWithMicPermission { viewModel.startSingleVoiceListen() }
                    }
                )

                Spacer(Modifier.height(18.dp))

                // 3. LIVE CAPTIONS UNDER THE CIRCLE (max 2 lines user + assistant)
                if (session.liveCaptionUser.isNotBlank()) {
                    Text(
                        text = "“${session.liveCaptionUser}”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Text(
                    text = session.liveCaptionAssistant,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .testTag("home_live_caption")
                )

                // Verified Google Search source chips when present
                if (session.latestSources.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        session.latestSources.take(4).forEach { src ->
                            AssistChip(
                                onClick = { viewModel.phoneControl.openUrl(src.url) },
                                label = {
                                    Text(
                                        text = src.title.take(24),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingIcon = {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = "Open source", Modifier.size(14.dp))
                                }
                            )
                        }
                    }
                }

                // Follow-up suggestion chips
                if (session.suggestedActions.isNotEmpty() && !showKeyboardBar) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        session.suggestedActions.take(3).forEach { suggestion ->
                            AssistChip(
                                onClick = { viewModel.submitUserMessage(suggestion, speakReply = true) },
                                label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            // 4. PRIVACY INDICATOR STRIP (appears only when active)
            PrivacyIndicatorStrip(
                micActive = session.micActive,
                cameraActive = session.cameraActive,
                screenSharingActive = session.screenSharingActive,
                sendingToAi = session.sendingToAi,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Optional expandable Keyboard Input bar (shares same conversation)
            AnimatedVisibility(visible = showKeyboardBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = { Text("Ask ${MrIdentity.ASSISTANT_NAME} in Hindi, English, or Hinglish…") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (typedInput.isNotBlank()) {
                                viewModel.submitUserMessage(typedInput, speakReply = true)
                                typedInput = ""
                            }
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("keyboard_message_input")
                    )
                    Surface(
                        onClick = {
                            if (typedInput.isNotBlank()) {
                                viewModel.submitUserMessage(typedInput, speakReply = true)
                                typedInput = ""
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("send_message_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // 5. BOTTOM DOCK: 6 Large Touch-Friendly Controls (Section 4.6)
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 2.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockControlButton(
                        icon = Icons.Filled.GraphicEq,
                        label = "Live",
                        contentDescription = stringResource(R.string.cd_live_conversation),
                        active = session.liveConversationActive,
                        testTag = "dock_live_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            runWithMicPermission { viewModel.toggleLiveConversation() }
                        }
                    )
                    DockControlButton(
                        icon = Icons.Filled.Mic,
                        label = "Mr",
                        contentDescription = stringResource(R.string.cd_activate_assistant),
                        active = session.micActive && !session.liveConversationActive,
                        isPrimaryAccent = true,
                        testTag = "dock_activate_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            runWithMicPermission { viewModel.startSingleVoiceListen() }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showWakeSheet = true
                        }
                    )
                    DockControlButton(
                        icon = Icons.Filled.Keyboard,
                        label = "Type",
                        contentDescription = stringResource(R.string.cd_keyboard_input),
                        active = showKeyboardBar,
                        testTag = "dock_keyboard_button",
                        onClick = { showKeyboardBar = !showKeyboardBar }
                    )
                    DockControlButton(
                        icon = Icons.Filled.CameraAlt,
                        label = "Camera",
                        contentDescription = stringResource(R.string.cd_camera_intelligence),
                        active = session.cameraActive,
                        testTag = "dock_camera_button",
                        onClick = { onNavigate(MrRoutes.CAMERA_SETTINGS) }
                    )
                    DockControlButton(
                        icon = Icons.Filled.ScreenShare,
                        label = if (session.screenSharingActive) "Stop" else "Screen",
                        contentDescription = stringResource(R.string.cd_screen_understanding),
                        active = session.screenSharingActive,
                        testTag = "dock_screen_button",
                        onClick = {
                            if (session.screenSharingActive) {
                                viewModel.setScreenSharingActive(false)
                            } else {
                                onNavigate(MrRoutes.SCREEN_UNDERSTANDING)
                            }
                        }
                    )
                    DockControlButton(
                        icon = Icons.Filled.Stop,
                        label = "Stop",
                        contentDescription = stringResource(R.string.cd_stop_session),
                        active = false,
                        isDanger = true,
                        testTag = "dock_stop_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.stopAllSessions()
                        }
                    )
                }
            }
        }
    }

    // L2 Confirmation Gate Modal
    session.pendingConfirmation?.let { pending ->
        ConfirmationGateSheet(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }

    // Wake Word Availability Sheet (Long-press on Activate button)
    if (showWakeSheet) {
        ModalBottomSheet(onDismissRequest = { showWakeSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Wake Word (“${MrIdentity.WAKE_PHRASE}”)",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Android restricts permanent background microphone listening on many OEM devices. When armed inside Mr, the orb shows a wake-ready halo and prioritizes single-tap voice activation. No audio ever leaves your device before activation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Arm Wake-Ready State",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Switch(
                        checked = settings.wakeWordArmed,
                        onCheckedChange = { armed ->
                            viewModel.updateSettings { it.copy(wakeWordArmed = armed) }
                        }
                    )
                }
                TextButton(onClick = {
                    showWakeSheet = false
                    onNavigate(MrRoutes.HELP)
                }) {
                    Text("View OEM “Keep Mr Running” Guide")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockControlButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    isPrimaryAccent: Boolean = false,
    isDanger: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val containerColor = when {
        isDanger -> MrCrimsonContainer
        active -> MaterialTheme.colorScheme.primary
        isPrimaryAccent -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val iconTint = when {
        isDanger -> MrCrimson
        active -> MaterialTheme.colorScheme.onPrimary
        isPrimaryAccent -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (active) MaterialTheme.colorScheme.primary else Color.Transparent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.5.dp, borderColor, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (active || isPrimaryAccent) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
