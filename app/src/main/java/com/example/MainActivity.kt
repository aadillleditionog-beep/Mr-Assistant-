package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.MrAiEngine
import com.example.core.MrSettingsStore
import com.example.core.configureAppCheck
import com.example.data.MrFirestoreRepository
import com.example.tools.PhoneControlEngine
import com.example.ui.components.AuthScreen
import com.example.ui.components.signOutUser
import com.example.ui.screens.AppearanceAndBackgroundScreen
import com.example.ui.screens.CameraIntelligenceScreen
import com.example.ui.screens.CircleCustomizationScreen
import com.example.ui.screens.ConversationHistoryScreen
import com.example.ui.screens.DailyLifeScreen
import com.example.ui.screens.GamingCoachScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryManagementScreen
import com.example.ui.screens.MrNavigationDrawerContent
import com.example.ui.screens.MrRoutes
import com.example.ui.screens.PermissionsAndPrivacyScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.PhotoReviewScreen
import com.example.ui.screens.ProfileAndPersonalizationScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.ScreenUnderstandingScreen
import com.example.ui.screens.SupportAndAboutScreen
import com.example.ui.screens.VoiceAndAiSettingsScreen
import com.example.ui.screens.WorkflowsScreen
import com.example.ui.theme.MrTheme
import com.example.viewmodel.DataUiState
import com.example.viewmodel.MrAssistantViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent BEFORE UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            MrAppRoot()
        }
    }
}

@Composable
private fun MrAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        MrTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        // Key composition & ViewModel by authenticated UID to isolate multi-account state cleanly.
        key(uid) {
            AuthenticatedMrApp(
                currentUserId = uid,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedMrApp(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MrAssistantViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MrAssistantViewModel(
                    appContext = app,
                    repository = MrFirestoreRepository(db),
                    settingsStore = MrSettingsStore(app),
                    aiEngine = MrAiEngine(),
                    phoneControl = PhoneControlEngine(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()

    val userName = (profileState as? DataUiState.Success)?.data?.displayName ?: "Sir"
    val pendingMemoryCount = (memoriesState as? DataUiState.Success)?.data?.count { !it.approved } ?: 0
    val missingMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: MrRoutes.HOME

    val performSignOut: () -> Unit = {
        viewModel.stopAllSessions()
        signOutUser(credentialManager, scope) {
            onSignedOut()
        }
    }

    MrTheme(themeMode = settings.themeMode) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = currentRoute == MrRoutes.HOME,
            drawerContent = {
                MrNavigationDrawerContent(
                    currentRoute = currentRoute,
                    userName = userName,
                    pendingMemoryCount = pendingMemoryCount,
                    missingCorePermissions = missingMic,
                    onNavigate = { route ->
                        scope.launch { drawerState.close() }
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
        ) {
            NavHost(
                navController = navController,
                startDestination = MrRoutes.HOME
            ) {
                composable(MrRoutes.HOME) {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onNavigate = { route ->
                            navController.navigate(route) { launchSingleTop = true }
                        }
                    )
                }

                // Assistant Group
                composable(MrRoutes.PROFILE) {
                    ProfileAndPersonalizationScreen("Profile", viewModel, performSignOut) { navController.popBackStack() }
                }
                composable(MrRoutes.PERSONALIZATION) {
                    ProfileAndPersonalizationScreen("Personalization", viewModel, performSignOut) { navController.popBackStack() }
                }
                composable(MrRoutes.ASSISTANT_SETTINGS) {
                    VoiceAndAiSettingsScreen("Assistant Settings", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.VOICE_SETTINGS) {
                    VoiceAndAiSettingsScreen("Voice Settings", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.LANGUAGE_SETTINGS) {
                    ProfileAndPersonalizationScreen("Language Settings", viewModel, performSignOut) { navController.popBackStack() }
                }
                composable(MrRoutes.AI_MODEL_SETTINGS) {
                    VoiceAndAiSettingsScreen("AI Model Settings", viewModel) { navController.popBackStack() }
                }

                // Appearance Group
                composable(MrRoutes.APPEARANCE) {
                    AppearanceAndBackgroundScreen("Appearance and Themes", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.BACKGROUND) {
                    AppearanceAndBackgroundScreen("Background Customization", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.CIRCLE_APPEARANCE) {
                    CircleCustomizationScreen("Circle Appearance", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.COLOR_CUSTOMIZATION) {
                    CircleCustomizationScreen("Color Customization", viewModel) { navController.popBackStack() }
                }

                // Intelligence Group
                composable(MrRoutes.MEMORY) {
                    MemoryManagementScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.HISTORY) {
                    ConversationHistoryScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.GAMING) {
                    GamingCoachScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.SCREEN_UNDERSTANDING) {
                    ScreenUnderstandingScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.CAMERA_SETTINGS) {
                    CameraIntelligenceScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.RESEARCH) {
                    ResearchScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.PHOTO_REVIEW) {
                    PhotoReviewScreen(viewModel) { navController.popBackStack() }
                }

                // Life Group
                composable(MrRoutes.TASKS) {
                    DailyLifeScreen("Daily Tasks", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.REMINDERS) {
                    DailyLifeScreen("Reminders", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.CALENDAR) {
                    DailyLifeScreen("Calendar", viewModel) { navController.popBackStack() }
                }

                // Control & Services Group
                composable(MrRoutes.PHONE_CONTROL) {
                    PhoneControlScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.WORKFLOWS) {
                    WorkflowsScreen(viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.CONNECTED_SERVICES) {
                    PhoneControlScreen(viewModel) { navController.popBackStack() }
                }

                // Privacy & System Group
                composable(MrRoutes.PERMISSIONS) {
                    PermissionsAndPrivacyScreen("Permissions Dashboard", viewModel, performSignOut) { navController.popBackStack() }
                }
                composable(MrRoutes.PRIVACY) {
                    PermissionsAndPrivacyScreen("Privacy and Security", viewModel, performSignOut) { navController.popBackStack() }
                }
                composable(MrRoutes.NOTIFICATIONS) {
                    PermissionsAndPrivacyScreen("Notification Settings", viewModel, performSignOut) { navController.popBackStack() }
                }
                composable(MrRoutes.DATA_STORAGE) {
                    PermissionsAndPrivacyScreen("Data and Storage", viewModel, performSignOut) { navController.popBackStack() }
                }

                // Support Group
                composable(MrRoutes.HELP) {
                    SupportAndAboutScreen("Help and Support", viewModel) { navController.popBackStack() }
                }
                composable(MrRoutes.ABOUT) {
                    SupportAndAboutScreen("About Mr", viewModel) { navController.popBackStack() }
                }
            }
        }
    }
}
