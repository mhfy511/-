package com.game.launcher.playdock

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.game.launcher.playdock.audio.SoundEngine
import com.game.launcher.playdock.camera.CameraManager
import com.game.launcher.playdock.data.GamePreferences
import com.game.launcher.playdock.data.UserGameSettings
import com.game.launcher.playdock.game.GameEngine
import com.game.launcher.playdock.game.GamePhase
import com.game.launcher.playdock.game.InputMode
import com.game.launcher.playdock.game.TrackingQuality
import com.game.launcher.playdock.ui.components.CameraPreviewLayer
import com.game.launcher.playdock.ui.screens.GameOverScreen
import com.game.launcher.playdock.ui.screens.GameScreen
import com.game.launcher.playdock.ui.screens.MenuScreen
import com.game.launcher.playdock.ui.screens.SettingsDialog
import com.game.launcher.playdock.ui.theme.MotionNinjaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var soundEngine: SoundEngine
    private lateinit var cameraManager: CameraManager
    private lateinit var preferences: GamePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveMode()

        soundEngine = SoundEngine(applicationContext)
        cameraManager = CameraManager(applicationContext)
        preferences = GamePreferences(applicationContext)

        setContent {
            MotionNinjaTheme {
                MotionNinjaRoot(
                    activity = this,
                    soundEngine = soundEngine,
                    cameraManager = cameraManager,
                    preferences = preferences
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveMode()
        }
    }

    override fun onPause() {
        super.onPause()
        cameraManager.stopAnalysis()
    }

    override fun onDestroy() {
        cameraManager.release()
        soundEngine.release()
        super.onDestroy()
    }

    private fun enterImmersiveMode() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun MotionNinjaRoot(
    activity: ComponentActivity,
    soundEngine: SoundEngine,
    cameraManager: CameraManager,
    preferences: GamePreferences
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserGameSettings())
    val engine = remember {
        GameEngine(
            soundEngine = soundEngine,
            onGameOver = { finalState ->
                scope.launch {
                    preferences.recordGameResult(
                        mode = finalState.mode,
                        score = finalState.score,
                        maxCombo = finalState.maxCombo
                    )
                }
            }
        )
    }
    val hud by engine.hudState.collectAsStateWithLifecycle()

    val cameraAvailable = remember { cameraManager.hasAnyCamera() }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var permissionPermanentlyDenied by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    var inputMode by remember {
        mutableStateOf(if (cameraAvailable) InputMode.CAMERA else InputMode.TOUCH_FALLBACK)
    }

    val mirrorRef = remember { mutableStateOf(settings.mirrorHorizontal) }
    mirrorRef.value = settings.mirrorHorizontal

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
        if (granted) {
            permissionPermanentlyDenied = false
            cameraFailed = false
            inputMode = InputMode.CAMERA
            engine.setInputMode(InputMode.CAMERA)
        } else {
            val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.CAMERA
            )
            permissionPermanentlyDenied = permissionRequestedOnce && !canShowRationale
            inputMode = InputMode.TOUCH_FALLBACK
            engine.setInputMode(InputMode.TOUCH_FALLBACK)
        }
    }

    // Re-check camera permission when returning from App Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                hasCameraPermission = granted
                if (granted && cameraAvailable && !cameraFailed && inputMode == InputMode.CAMERA) {
                    permissionPermanentlyDenied = false
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                engine.pauseGame()
                cameraManager.stopAnalysis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Request camera permission cleanly once on first launch if camera hardware exists
    LaunchedEffect(cameraAvailable) {
        if (cameraAvailable && !hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Sync DataStore settings into the game engine
    LaunchedEffect(settings, inputMode, cameraAvailable) {
        engine.configureSettings(
            sensitivity = settings.sensitivity,
            soundEnabled = settings.soundEnabled,
            reducedEffects = settings.reducedEffects,
            bladeStyle = settings.selectedBlade,
            mode = settings.selectedMode,
            bestScore = settings.bestScoreFor(settings.selectedMode),
            inputMode = inputMode,
            cameraAvailable = cameraAvailable
        )
    }

    val shouldRunCamera = cameraAvailable && hasCameraPermission && inputMode == InputMode.CAMERA && !cameraFailed

    // Bind/unbind CameraX cleanly when camera state, lens, or preview surface changes
    DisposableEffect(shouldRunCamera, settings.useFrontCamera, previewViewRef, lifecycleOwner) {
        if (shouldRunCamera && previewViewRef != null) {
            cameraManager.start(
                lifecycleOwner = lifecycleOwner,
                previewView = previewViewRef,
                preferFrontCamera = settings.useFrontCamera,
                isMirroredProvider = { mirrorRef.value },
                onMotionFrame = { frame -> engine.onMotionFrame(frame) },
                onError = {
                    cameraFailed = true
                    engine.updateTrackingQuality(TrackingQuality.CAMERA_ERROR)
                    inputMode = InputMode.TOUCH_FALLBACK
                    engine.setInputMode(InputMode.TOUCH_FALLBACK)
                }
            )
        } else {
            cameraManager.stopAnalysis()
        }
        onDispose {
            cameraManager.stopAnalysis()
        }
    }

    val openAppSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent mirrored live camera layer shared seamlessly across menu and gameplay
        if (shouldRunCamera) {
            CameraPreviewLayer(
                mirrored = settings.mirrorHorizontal,
                modifier = Modifier.fillMaxSize(),
                onPreviewViewReady = { view ->
                    if (previewViewRef !== view) {
                        previewViewRef = view
                    }
                }
            )
        }

        when (hud.phase) {
            GamePhase.MENU -> {
                MenuScreen(
                    settings = settings,
                    trackingQuality = hud.trackingQuality,
                    inputMode = inputMode,
                    cameraAvailable = cameraAvailable,
                    hasCameraPermission = hasCameraPermission,
                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                    showCameraBackdrop = shouldRunCamera,
                    onSelectMode = { mode ->
                        scope.launch { preferences.setSelectedMode(mode) }
                    },
                    onSelectBlade = { style ->
                        scope.launch { preferences.setSelectedBlade(style) }
                    },
                    onStartGame = {
                        engine.startGame(
                            mode = settings.selectedMode,
                            bestScoreForMode = settings.bestScoreFor(settings.selectedMode),
                            inputMode = inputMode
                        )
                    },
                    onOpenSettings = { showSettings = true },
                    onRequestCameraPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onOpenAppSettings = openAppSettings,
                    onToggleInputMode = {
                        val next = if (inputMode == InputMode.CAMERA) InputMode.TOUCH_FALLBACK else InputMode.CAMERA
                        if (next == InputMode.CAMERA && !hasCameraPermission && cameraAvailable) {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        } else {
                            cameraFailed = false
                            inputMode = next
                            engine.setInputMode(next)
                        }
                    }
                )
            }

            GamePhase.COUNTDOWN, GamePhase.PLAYING, GamePhase.PAUSED -> {
                GameScreen(
                    engine = engine,
                    hud = hud,
                    showCameraBackdrop = shouldRunCamera,
                    onPauseToggle = {
                        if (hud.phase == GamePhase.PAUSED) engine.resumeGame() else engine.pauseGame()
                    },
                    onRestart = {
                        engine.startGame(
                            mode = hud.mode,
                            bestScoreForMode = settings.bestScoreFor(hud.mode),
                            inputMode = inputMode
                        )
                    },
                    onReturnMenu = { engine.returnToMenu() },
                    onToggleSound = {
                        scope.launch { preferences.setSoundEnabled(!settings.soundEnabled) }
                    },
                    onSwitchCamera = {
                        scope.launch { preferences.setUseFrontCamera(!settings.useFrontCamera) }
                    }
                )
            }

            GamePhase.GAME_OVER -> {
                GameScreen(
                    engine = engine,
                    hud = hud,
                    showCameraBackdrop = shouldRunCamera,
                    onPauseToggle = {},
                    onRestart = {},
                    onReturnMenu = { engine.returnToMenu() },
                    onToggleSound = {
                        scope.launch { preferences.setSoundEnabled(!settings.soundEnabled) }
                    },
                    onSwitchCamera = {
                        scope.launch { preferences.setUseFrontCamera(!settings.useFrontCamera) }
                    }
                )
                GameOverScreen(
                    hud = hud,
                    onPlayAgain = {
                        engine.startGame(
                            mode = hud.mode,
                            bestScoreForMode = settings.bestScoreFor(hud.mode),
                            inputMode = inputMode
                        )
                    },
                    onReturnMenu = { engine.returnToMenu() }
                )
            }
        }

        if (showSettings) {
            SettingsDialog(
                settings = settings,
                inputMode = inputMode,
                cameraAvailable = cameraAvailable,
                onSensitivityChange = { v -> scope.launch { preferences.setSensitivity(v) } },
                onMirrorToggle = { enabled -> scope.launch { preferences.setMirrorHorizontal(enabled) } },
                onFrontCameraToggle = { front -> scope.launch { preferences.setUseFrontCamera(front) } },
                onReducedEffectsToggle = { enabled -> scope.launch { preferences.setReducedEffects(enabled) } },
                onSoundToggle = { enabled -> scope.launch { preferences.setSoundEnabled(enabled) } },
                onTouchFallbackToggle = { touch ->
                    val next = if (touch) InputMode.TOUCH_FALLBACK else InputMode.CAMERA
                    inputMode = next
                    cameraFailed = false
                    engine.setInputMode(next)
                },
                onDismiss = { showSettings = false }
            )
        }
    }
}
