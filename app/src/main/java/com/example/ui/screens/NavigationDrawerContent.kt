package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LensBlur
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenSearchDesktop
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MrIdentity
import com.example.ui.theme.MrAmber

object MrRoutes {
    const val HOME = "home"
    // Assistant (6)
    const val PROFILE = "profile"
    const val PERSONALIZATION = "personalization"
    const val ASSISTANT_SETTINGS = "assistant_settings"
    const val VOICE_SETTINGS = "voice_settings"
    const val LANGUAGE_SETTINGS = "language_settings"
    const val AI_MODEL_SETTINGS = "ai_model_settings"
    // Appearance (4)
    const val APPEARANCE = "appearance"
    const val BACKGROUND = "background"
    const val CIRCLE_APPEARANCE = "circle_appearance"
    const val COLOR_CUSTOMIZATION = "color_customization"
    // Intelligence (5)
    const val MEMORY = "memory"
    const val HISTORY = "history"
    const val GAMING = "gaming"
    const val SCREEN_UNDERSTANDING = "screen_understanding"
    const val CAMERA_SETTINGS = "camera_settings"
    // Life (3)
    const val TASKS = "tasks"
    const val REMINDERS = "reminders"
    const val CALENDAR = "calendar"
    // Control & Services (2)
    const val PHONE_CONTROL = "phone_control"
    const val CONNECTED_SERVICES = "connected_services"
    // Privacy & System (4)
    const val PERMISSIONS = "permissions"
    const val PRIVACY = "privacy"
    const val NOTIFICATIONS = "notifications"
    const val DATA_STORAGE = "data_storage"
    // Support (2)
    const val HELP = "help"
    const val ABOUT = "about"
    // Additional Feature Destinations
    const val RESEARCH = "research"
    const val PHOTO_REVIEW = "photo_review"
    const val WORKFLOWS = "workflows"
}

private data class DrawerEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val attentionDot: Boolean = false
)

private data class DrawerGroup(
    val title: String,
    val items: List<DrawerEntry>
)

@Composable
fun MrNavigationDrawerContent(
    currentRoute: String,
    userName: String,
    pendingMemoryCount: Int,
    missingCorePermissions: Boolean,
    onNavigate: (String) -> Unit
) {
    val groups = listOf(
        DrawerGroup(
            "Assistant",
            listOf(
                DrawerEntry(MrRoutes.PROFILE, "Profile", Icons.Filled.AccountCircle),
                DrawerEntry(MrRoutes.PERSONALIZATION, "Personalization", Icons.Filled.Tune),
                DrawerEntry(MrRoutes.ASSISTANT_SETTINGS, "Assistant Settings", Icons.Filled.Settings),
                DrawerEntry(MrRoutes.VOICE_SETTINGS, "Voice Settings", Icons.Filled.RecordVoiceOver),
                DrawerEntry(MrRoutes.LANGUAGE_SETTINGS, "Language Settings", Icons.Filled.Translate),
                DrawerEntry(MrRoutes.AI_MODEL_SETTINGS, "AI Model Settings", Icons.Filled.AutoAwesome)
            )
        ),
        DrawerGroup(
            "Appearance",
            listOf(
                DrawerEntry(MrRoutes.APPEARANCE, "Appearance and Themes", Icons.Filled.Palette),
                DrawerEntry(MrRoutes.BACKGROUND, "Background Customization", Icons.Filled.Wallpaper),
                DrawerEntry(MrRoutes.CIRCLE_APPEARANCE, "Circle Appearance", Icons.Filled.LensBlur),
                DrawerEntry(MrRoutes.COLOR_CUSTOMIZATION, "Color Customization", Icons.Filled.ColorLens)
            )
        ),
        DrawerGroup(
            "Intelligence",
            listOf(
                DrawerEntry(MrRoutes.MEMORY, "Memory Management", Icons.Filled.Memory, attentionDot = pendingMemoryCount > 0),
                DrawerEntry(MrRoutes.HISTORY, "Conversation History", Icons.Filled.History),
                DrawerEntry(MrRoutes.GAMING, "Gaming Intelligence", Icons.Filled.SportsEsports),
                DrawerEntry(MrRoutes.SCREEN_UNDERSTANDING, "Screen Understanding", Icons.Filled.ScreenSearchDesktop),
                DrawerEntry(MrRoutes.CAMERA_SETTINGS, "Camera Intelligence", Icons.Filled.CameraAlt),
                DrawerEntry(MrRoutes.RESEARCH, "Internet Research", Icons.Filled.Public),
                DrawerEntry(MrRoutes.PHOTO_REVIEW, "Photo & File Review", Icons.Filled.PhotoLibrary)
            )
        ),
        DrawerGroup(
            "Life",
            listOf(
                DrawerEntry(MrRoutes.TASKS, "Daily Tasks", Icons.Filled.CheckCircleOutline),
                DrawerEntry(MrRoutes.REMINDERS, "Reminders", Icons.Filled.Alarm),
                DrawerEntry(MrRoutes.CALENDAR, "Calendar", Icons.Filled.CalendarMonth)
            )
        ),
        DrawerGroup(
            "Control and Services",
            listOf(
                DrawerEntry(MrRoutes.PHONE_CONTROL, "Phone Control", Icons.Filled.PhoneAndroid),
                DrawerEntry(MrRoutes.WORKFLOWS, "Automation Engine", Icons.Filled.AutoFixHigh),
                DrawerEntry(MrRoutes.CONNECTED_SERVICES, "Connected Services", Icons.Filled.Hub)
            )
        ),
        DrawerGroup(
            "Privacy and System",
            listOf(
                DrawerEntry(MrRoutes.PERMISSIONS, "Permissions Dashboard", Icons.Filled.Security, attentionDot = missingCorePermissions),
                DrawerEntry(MrRoutes.PRIVACY, "Privacy and Security", Icons.Filled.Security),
                DrawerEntry(MrRoutes.NOTIFICATIONS, "Notification Settings", Icons.Filled.Notifications),
                DrawerEntry(MrRoutes.DATA_STORAGE, "Data and Storage", Icons.Filled.Storage)
            )
        ),
        DrawerGroup(
            "Support",
            listOf(
                DrawerEntry(MrRoutes.HELP, "Help and Support", Icons.AutoMirrored.Filled.HelpOutline),
                DrawerEntry(MrRoutes.ABOUT, "About ${MrIdentity.ASSISTANT_NAME}", Icons.Filled.Info)
            )
        )
    )

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(308.dp)
            .fillMaxHeight()
            .testTag("mr_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = MrIdentity.ASSISTANT_NAME,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Personal AI for $userName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            groups.forEach { group ->
                Text(
                    text = group.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )

                group.items.forEach { item ->
                    NavigationDrawerItem(
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.attentionDot) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MrAmber,
                                        modifier = Modifier.size(8.dp)
                                    ) {}
                                }
                            }
                        },
                        selected = currentRoute == item.route,
                        onClick = { onNavigate(item.route) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("drawer_item_${item.route}")
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
