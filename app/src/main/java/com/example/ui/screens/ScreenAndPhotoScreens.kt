package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.MrMode
import com.example.ui.components.PrivacyIndicatorStrip
import com.example.viewmodel.MrAssistantViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenUnderstandingScreen(
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var screenQuestion by remember { mutableStateOf("इस स्क्रीन पर क्या दिखाई दे रहा है और मुझे आगे कहाँ टैप करना चाहिए?") }
    var selectedScreenshotUri by remember { mutableStateOf<Uri?>(null) }

    val screenshotPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedScreenshotUri = uri
            val bmp = loadBitmapFromUri(context, uri)
            if (bmp != null) {
                viewModel.setScreenSharingActive(true)
                viewModel.analyzeVisualBitmap(bmp, screenQuestion, MrMode.SCREEN_UNDERSTANDING)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Screen Understanding") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    if (session.screenSharingActive) {
                        IconButton(onClick = { viewModel.setScreenSharingActive(false) }) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop screen understanding")
                        }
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
            PrivacyIndicatorStrip(
                micActive = session.micActive,
                cameraActive = session.cameraActive,
                screenSharingActive = session.screenSharingActive,
                sendingToAi = session.sendingToAi
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Zero-Covert Capture Guarantee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Mr never captures your screen silently. Pick any screenshot below to get step-by-step UI guidance. Password fields, OTPs, and banking screens are never auto-tapped, and frames are discarded from memory after analysis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Minimal Data / Text-First Mode", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Prioritize concise UI element labels over full descriptions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.ocrOnlyScreenMode,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(ocrOnlyScreenMode = checked) }
                    }
                )
            }

            OutlinedTextField(
                value = screenQuestion,
                onValueChange = { screenQuestion = it },
                label = { Text("What should Mr explain on this screen?") },
                modifier = Modifier.fillMaxWidth().testTag("screen_question_input")
            )

            Button(
                onClick = {
                    screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !session.sendingToAi,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pick_screenshot_button")
            ) {
                Icon(Icons.Filled.ScreenShare, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Select Screenshot for Guided Analysis")
            }

            if (session.sendingToAi) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Sending screenshot to Gemini AI…")
                }
            }

            selectedScreenshotUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Selected screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            session.lastVisionAnswer?.let { answer ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Screen Guidance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(answer, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

data class PhotoReviewCandidate(
    val uri: Uri,
    val reasons: List<String>,
    val blurScore: Double,
    val selectedForReview: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoReviewScreen(
    viewModel: MrAssistantViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var candidates by remember { mutableStateOf<List<PhotoReviewCandidate>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var reviewStatus by remember { mutableStateOf<String?>(null) }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scanning = true
            reviewStatus = null
            scope.launch {
                val analyzed = withContext(Dispatchers.Default) {
                    analyzePhotosLocally(context, uris)
                }
                candidates = analyzed
                scanning = false
                reviewStatus = "Scanned ${analyzed.size} selected photos on-device. Nothing is ever auto-deleted."
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Photo & File Review") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Uses Android's zero-permission Photo Picker. Blur (Laplacian variance) and near-duplicate checks run 100% on-device. Mr never deletes photos silently.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Button(
                onClick = {
                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pick_photos_review_button")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Select Photos to Review (On-Device Scan)")
            }

            if (scanning) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Evaluating sharpness and duplicates on-device…")
                }
            }

            reviewStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            if (candidates.isNotEmpty()) {
                val selectedCount = candidates.count { it.selectedForReview }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$selectedCount marked for cleanup review", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        onClick = {
                            candidates = candidates.map { it.copy(selectedForReview = false) }
                        }
                    ) {
                        Text("Clear Selection")
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(candidates, key = { it.uri.toString() }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = "Candidate photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item.reasons.forEach { reason ->
                                            AssistChip(onClick = {}, label = { Text(reason, style = MaterialTheme.typography.labelSmall) })
                                        }
                                    }
                                    Text(
                                        text = "Sharpness score: ${item.blurScore.toInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = item.selectedForReview,
                                    onCheckedChange = { checked ->
                                        candidates = candidates.map {
                                            if (it.uri == item.uri) it.copy(selectedForReview = checked) else it
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun loadBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                .copy(Bitmap.Config.ARGB_8888, false)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }.getOrNull()
}

private fun analyzePhotosLocally(context: android.content.Context, uris: List<Uri>): List<PhotoReviewCandidate> {
    val hashes = mutableListOf<Pair<Uri, Long>>()
    val scores = mutableMapOf<Uri, Double>()
    for (uri in uris) {
        val bmp = loadBitmapFromUri(context, uri) ?: continue
        val tiny = Bitmap.createScaledBitmap(bmp, 64, 64, true)
        scores[uri] = computeLaplacianVariance(tiny)
        hashes.add(uri to computeDHash(tiny))
    }
    return uris.map { uri ->
        val blur = scores[uri] ?: 200.0
        val myHash = hashes.firstOrNull { it.first == uri }?.second
        val isDup = myHash != null && hashes.any { (otherUri, otherHash) ->
            otherUri != uri && java.lang.Long.bitCount(myHash xor otherHash) <= 6
        }
        val reasons = buildList {
            if (blur < 110.0) add("Blurry")
            if (isDup) add("Near Duplicate")
            if (isEmpty()) add("Protected / Sharp")
        }
        PhotoReviewCandidate(uri = uri, reasons = reasons, blurScore = blur, selectedForReview = blur < 110.0 || isDup)
    }
}

private fun computeLaplacianVariance(bmp: Bitmap): Double {
    val w = bmp.width
    val h = bmp.height
    val gray = IntArray(w * h)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val px = bmp.getPixel(x, y)
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            gray[y * w + x] = (r * 30 + g * 59 + b * 11) / 100
        }
    }
    var sum = 0.0
    var sumSq = 0.0
    var count = 0
    for (y in 1 until h - 1) {
        for (x in 1 until w - 1) {
            val lap = -4 * gray[y * w + x] +
                gray[(y - 1) * w + x] + gray[(y + 1) * w + x] +
                gray[y * w + (x - 1)] + gray[y * w + (x + 1)]
            val v = abs(lap).toDouble()
            sum += v
            sumSq += v * v
            count++
        }
    }
    if (count == 0) return 0.0
    val mean = sum / count
    return (sumSq / count) - (mean * mean)
}

private fun computeDHash(bmp: Bitmap): Long {
    val small = Bitmap.createScaledBitmap(bmp, 9, 8, true)
    var hash = 0L
    var bit = 0
    for (y in 0 until 8) {
        for (x in 0 until 8) {
            val left = small.getPixel(x, y) and 0xFF
            val right = small.getPixel(x + 1, y) and 0xFF
            if (left > right) hash = hash or (1L shl bit)
            bit++
        }
    }
    return hash
}
