package com.kidgamer0022.supernova

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kidgamer0022.supernova.data.EffectCatalog
import com.kidgamer0022.supernova.data.ProjectRepository
import com.kidgamer0022.supernova.data.Studio3DObjectStore
import com.kidgamer0022.supernova.data.StudioSettingsManager
import com.kidgamer0022.supernova.data.local.AppDatabase
import com.kidgamer0022.supernova.data.remote.FirestoreProjectRepository
import com.kidgamer0022.supernova.data.remote.FirestoreVideoLibraryRepository
import com.kidgamer0022.supernova.ui.EditorViewModel
import com.kidgamer0022.supernova.ui.auth.AuthScreen
import com.kidgamer0022.supernova.ui.auth.OnboardingPrefs
import com.kidgamer0022.supernova.ui.auth.ensureFirebaseInitialized
import com.kidgamer0022.supernova.ui.auth.signOutGoogle
import com.kidgamer0022.supernova.ui.components.WorkspacePreferenceScreen
import com.kidgamer0022.supernova.ui.screens.EditorScreen
import com.kidgamer0022.supernova.ui.screens.LandingScreen
import com.kidgamer0022.supernova.ui.screens.NovaCutLoadingScreen
import com.kidgamer0022.supernova.ui.theme.MyApplicationTheme
import com.kidgamer0022.supernova.ui.theme.ThemeManager
import com.kidgamer0022.supernova.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf

enum class AppScreen {
    LANDING,
    EDITOR
}

private enum class RootEntryStage {
    LOADING,
    MODE_PREFERENCE,
    AUTH,
    AUTHENTICATED,
    GUEST
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        ThemeManager.initialize(this)
        StudioSettingsManager.initialize(this)
        Studio3DObjectStore.initialize(this)
        EffectCatalog.preloadAsync()
        enableEdgeToEdge()
        setContent {
            val currentTheme by ThemeManager.currentTheme.collectAsStateWithLifecycle()
            val activePalette by ThemeManager.activePalette.collectAsStateWithLifecycle()
            val uiConfig by ThemeManager.uiConfig.collectAsStateWithLifecycle()
            val studioSettings by StudioSettingsManager.settings.collectAsStateWithLifecycle()
            MyApplicationTheme(
                themePreset = currentTheme,
                studioPaletteOverride = activePalette,
                uiConfig = uiConfig,
                appLanguage = studioSettings.appLanguage
            ) {
                MotionCutAppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
fun MotionCutAppRoot(
    auth: FirebaseAuth? = null,
    initialLoadingDurationMs: Long = 1800L
) {
    val context = LocalContext.current
    val resolvedAuth = remember(auth, context) {
        auth ?: if (ensureFirebaseInitialized(context)) Firebase.auth else null
    }
    val currentUser by (resolvedAuth?.authStateFlow() ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = resolvedAuth?.currentUser)

    var showLoadingScreen by remember { mutableStateOf(initialLoadingDurationMs > 0L) }
    var hasChosenUiMode by rememberSaveable { mutableStateOf(OnboardingPrefs.hasChosenUiMode(context)) }
    var manualSignInRequested by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialLoadingDurationMs) {
        if (initialLoadingDurationMs > 0L) {
            delay(initialLoadingDurationMs)
            showLoadingScreen = false
        }
    }

    LaunchedEffect(Unit) {
        OnboardingPrefs.markSignUpSeen(context)
    }

    val user = currentUser
    LaunchedEffect(user) {
        if (user != null) {
            OnboardingPrefs.markSignUpSeen(context)
            manualSignInRequested = false
        }
    }

    BackHandler(enabled = !showLoadingScreen && manualSignInRequested) {
        manualSignInRequested = false
    }

    val stage = when {
        showLoadingScreen -> RootEntryStage.LOADING
        !hasChosenUiMode -> RootEntryStage.MODE_PREFERENCE
        user != null -> RootEntryStage.AUTHENTICATED
        manualSignInRequested -> RootEntryStage.AUTH
        else -> RootEntryStage.GUEST
    }

    Crossfade(
        targetState = stage,
        label = "RootEntryTransition",
        modifier = Modifier.fillMaxSize()
    ) { activeStage ->
        when (activeStage) {
            RootEntryStage.LOADING -> {
                NovaCutLoadingScreen(
                    durationMs = initialLoadingDurationMs,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RootEntryStage.MODE_PREFERENCE -> {
                val studioSettings by StudioSettingsManager.settings.collectAsStateWithLifecycle()
                WorkspacePreferenceScreen(
                    initialMode = studioSettings.editorUiMode,
                    onConfirmMode = { chosenMode ->
                        StudioSettingsManager.setEditorUiMode(chosenMode, context)
                        OnboardingPrefs.markUiModeChosen(context)
                        hasChosenUiMode = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            RootEntryStage.AUTHENTICATED -> {
                val signedInUser = user
                if (signedInUser != null) {
                    key(signedInUser.uid) {
                        AuthenticatedMotionCutApp(currentUser = signedInUser)
                    }
                }
            }
            RootEntryStage.GUEST -> {
                key("guest_local_session") {
                    GuestMotionCutApp(
                        onSignInRequested = { manualSignInRequested = true }
                    )
                }
            }
            RootEntryStage.AUTH -> {
                AuthScreen(
                    onAuthSuccess = {
                        OnboardingPrefs.markSignUpSeen(context)
                        manualSignInRequested = false
                    },
                    onContinueWithoutSignIn = {
                        OnboardingPrefs.markSignUpSeen(context)
                        manualSignInRequested = false
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedMotionCutApp(
    currentUser: FirebaseUser
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: EditorViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localRepo = ProjectRepository(AppDatabase.getInstance(app).projectDao())
                val cloudRepo = FirestoreProjectRepository(firestore, Firebase.auth)
                val videoLibraryRepo = FirestoreVideoLibraryRepository(firestore, Firebase.auth)
                EditorViewModel(
                    repository = localRepo,
                    firestoreRepository = cloudRepo,
                    videoLibraryRepository = videoLibraryRepo,
                    currentUserId = currentUser.uid,
                    currentUserDisplayName = currentUser.displayName,
                    currentUserPhotoUrl = currentUser.photoUrl?.toString()
                )
            }
        }
    )

    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.LANDING) }

    Crossfade(
        targetState = currentScreen,
        label = "AppScreenTransition",
        modifier = Modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            AppScreen.LANDING -> {
                LandingScreen(
                    viewModel = viewModel,
                    onOpenProject = {
                        currentScreen = AppScreen.EDITOR
                    },
                    userDisplayName = currentUser.displayName,
                    userEmail = currentUser.email,
                    onSignOutClicked = {
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = coroutineScope
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            AppScreen.EDITOR -> {
                EditorScreen(
                    viewModel = viewModel,
                    onNavigateToLanding = {
                        currentScreen = AppScreen.LANDING
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun GuestMotionCutApp(
    onSignInRequested: () -> Unit
) {
    val viewModel: EditorViewModel = viewModel(
        key = "guest_local_session",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val localRepo = ProjectRepository(AppDatabase.getInstance(app).projectDao())
                EditorViewModel(
                    repository = localRepo,
                    firestoreRepository = null,
                    currentUserId = null
                )
            }
        }
    )

    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.LANDING) }

    Crossfade(
        targetState = currentScreen,
        label = "GuestScreenTransition",
        modifier = Modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            AppScreen.LANDING -> {
                LandingScreen(
                    viewModel = viewModel,
                    onOpenProject = {
                        currentScreen = AppScreen.EDITOR
                    },
                    userDisplayName = "Local Studio (Guest)",
                    userEmail = null,
                    onSignOutClicked = null,
                    onSignInClicked = onSignInRequested,
                    modifier = Modifier.fillMaxSize()
                )
            }
            AppScreen.EDITOR -> {
                EditorScreen(
                    viewModel = viewModel,
                    onNavigateToLanding = {
                        currentScreen = AppScreen.LANDING
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
