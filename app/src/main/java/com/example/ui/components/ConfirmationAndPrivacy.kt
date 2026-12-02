package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PendingConfirmation
import com.example.ui.theme.MrAmber
import com.example.ui.theme.MrAmberContainer
import com.example.ui.theme.MrCobalt
import com.example.ui.theme.MrCobaltContainer
import com.example.ui.theme.MrCrimson
import com.example.ui.theme.MrCrimsonContainer
import com.example.ui.theme.MrMint
import com.example.ui.theme.MrMintContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyIndicatorStrip(
    micActive: Boolean,
    cameraActive: Boolean,
    screenSharingActive: Boolean,
    sendingToAi: Boolean,
    modifier: Modifier = Modifier
) {
    if (!micActive && !cameraActive && !screenSharingActive && !sendingToAi) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("privacy_indicator_strip")
    ) {
        if (micActive) {
            PrivacyChip(Icons.Filled.Mic, "Mic Active", MrMint, MrMintContainer)
        }
        if (cameraActive) {
            PrivacyChip(Icons.Filled.CameraAlt, "Camera Active", MrAmber, MrAmberContainer)
        }
        if (screenSharingActive) {
            PrivacyChip(Icons.Filled.ScreenShare, "Screen Sharing", MrCrimson, MrCrimsonContainer)
        }
        if (sendingToAi) {
            PrivacyChip(Icons.Filled.CloudUpload, "Sending to AI", MrCobalt, MrCobaltContainer)
        }
    }
}

@Composable
private fun PrivacyChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    container: Color
) {
    AssistChip(
        onClick = {},
        enabled = false,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            disabledContainerColor = container,
            disabledLabelColor = tint,
            disabledLeadingIconContentColor = tint
        ),
        border = null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmationGateSheet(
    pending: PendingConfirmation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onCancel,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
                .testTag("confirmation_gate_sheet")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MrAmberContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Confirmation required",
                        tint = MrAmber,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = pending.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = pending.riskLevel.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MrAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = pending.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    pending.parameters.entries.forEachIndexed { idx, (key, value) ->
                        if (idx > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text(
                            text = key,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("confirmation_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("confirmation_confirm_button")
                ) {
                    Text("Confirm")
                }
            }
        }
    }
}
