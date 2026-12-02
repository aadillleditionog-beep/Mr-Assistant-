package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.MrMode
import com.example.viewmodel.DataUiState
import com.example.viewmodel.MrAssistantViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamingCoachScreen(
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val gameSessionsState by viewModel.gameSessionsState.collectAsStateWithLifecycle()

    val profile = (profileState as? DataUiState.Success)?.data
    val fairPlayEnabled = profile?.fairPlayEnabled ?: true

    val games = listOf("Free Fire MAX", "Ludo", "Chess", "Carrom")
    var selectedGame by remember { mutableStateOf("Free Fire MAX") }
    var matchMode by remember { mutableStateOf("Battle Royale") }
    var placementText by remember { mutableStateOf("3") }
    var elimsText by remember { mutableStateOf("5") }
    var matchNotes by remember { mutableStateOf("") }
    var coachQuestion by remember {
        mutableStateOf("Mini-map, zone rotation, और HUD positioning के हिसाब से अगला best tactical move बताओ।")
    }

    val hudScreenshotPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                        .copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
            if (bmp != null) {
                viewModel.analyzeVisualBitmap(
                    bitmap = bmp,
                    question = "Game: $selectedGame ($matchMode). $coachQuestion",
                    mode = MrMode.GAMING
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gaming Intelligence") },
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
            // Fair-Play Guarantee Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(8.dp))
                            Text("Fair-Play Coach Switch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = fairPlayEnabled,
                            onCheckedChange = { enabled -> viewModel.updateProfile(fairPlayEnabled = enabled) },
                            modifier = Modifier.testTag("fair_play_switch")
                        )
                    }
                    Text(
                        text = "Coach, never cheat. Mr gives macro tactical, HUD, sensitivity, and strategy guidance from visible screenshots you share. No bots, auto-aim, macros, or memory reading.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Game Profiles
            Text("Game Profile", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                games.forEach { game ->
                    FilterChip(
                        selected = selectedGame == game,
                        onClick = { selectedGame = game },
                        label = { Text(game, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // HUD / Gameplay Screenshot Coach
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$selectedGame HUD & Tactical Coach", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = coachQuestion,
                        onValueChange = { coachQuestion = it },
                        label = { Text("Coaching question (HUD, sensitivity, rotation)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                hudScreenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !session.sendingToAi,
                            modifier = Modifier.weight(1f).testTag("analyze_hud_screenshot_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Analyze HUD")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.setMode(MrMode.GAMING)
                                viewModel.submitUserMessage("Game: $selectedGame ($matchMode). $coachQuestion", speakReply = true)
                            },
                            enabled = !session.sendingToAi,
                            modifier = Modifier.weight(1f).testTag("ask_game_coach_button")
                        ) {
                            Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ask Coach")
                        }
                    }
                    if (session.sendingToAi) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Analyzing tactical situation…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    session.lastVisionAnswer?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Log Confirmed Match Session
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Log Confirmed Match Progress", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = matchMode,
                            onValueChange = { matchMode = it },
                            label = { Text("Mode") },
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = placementText,
                            onValueChange = { placementText = it.filter(Char::isDigit) },
                            label = { Text("Rank #") },
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = elimsText,
                            onValueChange = { elimsText = it.filter(Char::isDigit) },
                            label = { Text("Elims") },
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = matchNotes,
                        onValueChange = { matchNotes = it },
                        label = { Text("Mistakes or rotation notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.logGameSession(
                                gameName = selectedGame,
                                modeLabel = matchMode,
                                placement = placementText.toIntOrNull() ?: 1,
                                eliminations = elimsText.toIntOrNull() ?: 0,
                                notes = matchNotes.ifBlank { "Logged match progress" }
                            )
                            matchNotes = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("log_game_session_button")
                    ) {
                        Text("Save Confirmed Match Log")
                    }
                }
            }

            // Recent Match Logs
            Text("Recent Match History", style = MaterialTheme.typography.titleMedium)
            when (val st = gameSessionsState) {
                is DataUiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                is DataUiState.Error -> Text(st.message, color = MaterialTheme.colorScheme.error)
                is DataUiState.Success -> {
                    if (st.data.isEmpty()) {
                        Text("No matches logged yet. Log a match above to track improvement.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        st.data.forEach { s ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("${s.gameName} • ${s.modeLabel}", style = MaterialTheme.typography.titleSmall)
                                    Text("Rank #${s.placement} • ${s.eliminations} Eliminations", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    if (s.notes.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(s.notes, style = MaterialTheme.typography.bodySmall)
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
