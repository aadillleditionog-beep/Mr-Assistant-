package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.BackgroundPreset
import com.example.core.OrbAnimationStyle
import com.example.core.OrbPreset
import com.example.core.OrbState
import com.example.ui.components.MrOrb
import com.example.ui.theme.AppThemeMode
import com.example.viewmodel.MrAssistantViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CircleCustomizationScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var previewState by remember { mutableStateOf(OrbState.SPEAKING) }
    var testLevel by remember { mutableFloatStateOf(0.45f) }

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
                    IconButton(
                        onClick = { viewModel.resetOrbCustomization() },
                        modifier = Modifier.testTag("reset_orb_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset MrOrb to default")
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
            // Live Interactive Preview
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MrOrb(
                        orbState = previewState,
                        audioAmplitudeProvider = { testLevel },
                        preset = settings.orbPreset,
                        style = settings.orbStyle,
                        sizeDp = settings.orbSizeDp.coerceIn(130f, 220f).dp,
                        glowIntensity = settings.orbGlowIntensity,
                        animationSpeed = settings.orbAnimationSpeed,
                        reduceMotion = settings.reduceMotion
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                        listOf(OrbState.IDLE, OrbState.LISTENING, OrbState.PROCESSING, OrbState.SPEAKING).forEach { st ->
                            FilterChip(
                                selected = previewState == st,
                                onClick = { previewState = st },
                                label = { Text(st.statusLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Preview Audio Level (Settings Preview Only)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = testLevel,
                        onValueChange = { testLevel = it },
                        valueRange = 0f..1f
                    )
                }
            }

            // Color & Gradient Presets
            Text("Circle Colors & Presets", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrbPreset.entries.forEach { preset ->
                    val selected = settings.orbPreset == preset
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                viewModel.updateSettings { it.copy(orbPreset = preset) }
                                viewModel.updateProfile(orbPreset = preset.displayName)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(preset.colors))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(preset.displayName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Animation Style
            Text("Animation Style", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrbAnimationStyle.entries.forEach { st ->
                    FilterChip(
                        selected = settings.orbStyle == st,
                        onClick = { viewModel.updateSettings { cur -> cur.copy(orbStyle = st) } },
                        label = { Text(st.displayName) }
                    )
                }
            }

            // Fine Tuning Sliders
            LabeledSlider(
                label = "Circle Size (${settings.orbSizeDp.toInt()} dp)",
                value = settings.orbSizeDp,
                range = 150f..250f,
                onChange = { v -> viewModel.updateSettings { it.copy(orbSizeDp = v) } }
            )
            LabeledSlider(
                label = "Glow Intensity (${(settings.orbGlowIntensity * 100).toInt()}%)",
                value = settings.orbGlowIntensity,
                range = 0.1f..1.0f,
                onChange = { v -> viewModel.updateSettings { it.copy(orbGlowIntensity = v) } }
            )
            LabeledSlider(
                label = "Animation Speed (${String.format("%.1fx", settings.orbAnimationSpeed)})",
                value = settings.orbAnimationSpeed,
                range = 0.5f..1.8f,
                onChange = { v -> viewModel.updateSettings { it.copy(orbAnimationSpeed = v) } }
            )
            LabeledSlider(
                label = "Visualizer Audio Sensitivity (${String.format("%.1fx", settings.visualizerSensitivity)})",
                value = settings.visualizerSensitivity,
                range = 0.5f..2.0f,
                onChange = { v -> viewModel.updateSettings { it.copy(visualizerSensitivity = v) } }
            )

            OutlinedButton(
                onClick = { viewModel.resetOrbCustomization() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset Circle to Default")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceAndBackgroundScreen(
    title: String,
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val bgImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateSettings { it.copy(backgroundImageUri = uri.toString()) }
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Theme Mode (Light is Default)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reduce Motion", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Disables idle breathing and fluid orb wobble for accessibility or low power.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.reduceMotion,
                    onCheckedChange = { r -> viewModel.updateSettings { it.copy(reduceMotion = r) } }
                )
            }

            Text("Home Background Presets", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BackgroundPreset.entries.forEach { bg ->
                    val selected = settings.backgroundPreset == bg && settings.backgroundImageUri.isBlank()
                    val swatchMod = if (bg.secondaryColor != null) {
                        Modifier.background(Brush.verticalGradient(listOf(bg.primaryColor, bg.secondaryColor)))
                    } else {
                        Modifier.background(bg.primaryColor)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                viewModel.updateSettings {
                                    it.copy(backgroundPreset = bg, backgroundImageUri = "")
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .then(swatchMod)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(bg.displayName, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            Text("Custom Background Image", style = MaterialTheme.typography.titleMedium)
            Text(
                "Uses the zero-permission Android Photo Picker and applies an automatic contrast scrim so Mr stays readable.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        bgImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Image")
                }
                if (settings.backgroundImageUri.isNotBlank()) {
                    OutlinedButton(
                        onClick = { viewModel.updateSettings { it.copy(backgroundImageUri = "") } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear Image")
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
