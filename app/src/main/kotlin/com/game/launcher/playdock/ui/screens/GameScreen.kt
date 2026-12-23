package com.game.launcher.playdock.ui.screens

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.launcher.playdock.R
import com.game.launcher.playdock.game.GameEngine
import com.game.launcher.playdock.game.GameHudState
import com.game.launcher.playdock.game.GamePhase
import com.game.launcher.playdock.game.InputMode
import com.game.launcher.playdock.ui.components.BladeTrailOverlay.drawBladeRibbon
import com.game.launcher.playdock.ui.components.BladeTrailOverlay.drawHandCursor
import com.game.launcher.playdock.ui.components.FruitRenderer.drawSlicedHalf
import com.game.launcher.playdock.ui.components.FruitRenderer.drawWholeFruit
import com.game.launcher.playdock.ui.components.HudOverlay
import com.game.launcher.playdock.ui.theme.NeonCyan
import com.game.launcher.playdock.ui.theme.NeonFrost
import com.game.launcher.playdock.ui.theme.NeonGold
import com.game.launcher.playdock.ui.theme.NeonOutline
import com.game.launcher.playdock.ui.theme.NeonSurface
import com.game.launcher.playdock.ui.theme.NeonVoid
import com.game.launcher.playdock.ui.theme.OrbitronFontFamily

@Composable
fun GameScreen(
    engine: GameEngine,
    hud: GameHudState,
    showCameraBackdrop: Boolean,
    onPauseToggle: () -> Unit,
    onRestart: () -> Unit,
    onReturnMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    var frameRev by remember { mutableLongStateOf(0L) }
    var canvasWidthPx by remember { mutableLongStateOf(1L) }
    var canvasHeightPx by remember { mutableLongStateOf(1L) }

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    BackHandler {
        if (hud.phase == GamePhase.PAUSED) {
            engine.resumeGame()
        } else {
            engine.pauseGame()
        }
    }

    // Drive smooth 60+ FPS game loop synced to Choreographer via withFrameNanos
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = (nanos - lastNanos) / 1_000_000_000.0f
                    engine.step(dt)
                    frameRev = engine.renderSnapshot.frameRevision
                }
                lastNanos = nanos
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // Safe focus request
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> { engine.onDpadMove(-1f, 0f); true }
                    Key.DirectionRight -> { engine.onDpadMove(1f, 0f); true }
                    Key.DirectionUp -> { engine.onDpadMove(0f, -1f); true }
                    Key.DirectionDown -> { engine.onDpadMove(0f, 1f); true }
                    Key.Back, Key.Escape, Key.MediaPlayPause -> { onPauseToggle(); true }
                    else -> false
                }
            }
    ) {
        if (!showCameraBackdrop) {
            Image(
                painter = painterResource(id = R.drawable.img_tv_banner_1798035394932),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Tuned scrim over live camera so neon fruits and blade arcs stand out vividly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NeonVoid.copy(alpha = if (showCameraBackdrop) 0.34f else 0.52f))
        )

        // Core interactive 60 FPS Canvas layer (supports direct touch/mouse drag fallback too!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    canvasWidthPx = size.width.coerceAtLeast(1).toLong()
                    canvasHeightPx = size.height.coerceAtLeast(1).toLong()
                    engine.setAspectRatio(size.width.toFloat(), size.height.toFloat())
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val nx = offset.x / size.width.coerceAtLeast(1)
                            val ny = offset.y / size.height.coerceAtLeast(1)
                            engine.onTouchSliceStart(nx, ny)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val nx = change.position.x / size.width.coerceAtLeast(1)
                            val ny = change.position.y / size.height.coerceAtLeast(1)
                            engine.onTouchSliceMove(nx, ny)
                        },
                        onDragEnd = { engine.onTouchSliceEnd() },
                        onDragCancel = { engine.onTouchSliceEnd() }
                    )
                }
                .testTag("game_canvas")
        ) {
            // Read frameRev so Compose redraws every frame tick
            val rev = frameRev
            val snap = engine.renderSnapshot
            val unitScalePx = size.height
            val shakeX = snap.screenShakeX * unitScalePx
            val shakeY = snap.screenShakeY * unitScalePx
            val timeSec = rev * 0.016f

            // Freeze frost border glow
            if (snap.freezeOverlayAlpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            NeonFrost.copy(alpha = snap.freezeOverlayAlpha)
                        ),
                        center = center,
                        radius = size.maxDimension * 0.72f
                    ),
                    size = size
                )
            }

            // Frenzy gold aura border
            if (snap.frenzyOverlayAlpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            NeonGold.copy(alpha = snap.frenzyOverlayAlpha)
                        ),
                        center = center,
                        radius = size.maxDimension * 0.72f
                    ),
                    size = size
                )
            }

            // Apply shake offset cleanly without allocating matrix
            with(drawContext.canvas) {
                save()
                translate(shakeX, shakeY)

                // Sliced fruit halves
                for (half in snap.halves) {
                    if (half.active) {
                        drawSlicedHalf(half, unitScalePx, timeSec)
                    }
                }

                // Whole fruits & bombs
                for (fruit in snap.fruits) {
                    if (fruit.active) {
                        drawWholeFruit(fruit, unitScalePx, timeSec)
                    }
                }

                // Juice splatter & explosion particles
                for (p in snap.particles) {
                    if (p.active) {
                        val lifeRatio = (1f - (p.lifeSeconds / p.maxLifeSeconds)).coerceIn(0f, 1f)
                        drawCircle(
                            color = p.color.copy(alpha = lifeRatio),
                            radius = p.size * unitScalePx * (0.4f + 0.6f * lifeRatio),
                            center = Offset(p.x * unitScalePx, p.y * unitScalePx)
                        )
                    }
                }

                // Neon blade ribbons (Right hand, Left hand, Touch/D-Pad fallback)
                drawBladeRibbon(
                    trail = snap.rightTrail,
                    unitScalePx = unitScalePx,
                    primaryColor = hud.bladeStyle.primaryColor,
                    glowColor = hud.bladeStyle.glowColor,
                    reducedEffects = hud.reducedEffects
                )
                drawBladeRibbon(
                    trail = snap.leftTrail,
                    unitScalePx = unitScalePx,
                    primaryColor = hud.bladeStyle.secondaryColor,
                    glowColor = hud.bladeStyle.secondaryColor,
                    reducedEffects = hud.reducedEffects
                )
                drawBladeRibbon(
                    trail = snap.touchTrail,
                    unitScalePx = unitScalePx,
                    primaryColor = hud.bladeStyle.primaryColor,
                    glowColor = hud.bladeStyle.glowColor,
                    reducedEffects = hud.reducedEffects
                )

                // Active hand reticles
                if (snap.rightCursorActive) {
                    drawHandCursor(
                        snap.rightCursorX,
                        snap.rightCursorY,
                        unitScalePx,
                        hud.bladeStyle.primaryColor,
                        hud.reducedEffects
                    )
                }
                if (snap.leftCursorActive) {
                    drawHandCursor(
                        snap.leftCursorX,
                        snap.leftCursorY,
                        unitScalePx,
                        hud.bladeStyle.secondaryColor,
                        hud.reducedEffects
                    )
                }
                if (snap.touchCursorActive) {
                    drawHandCursor(
                        snap.touchCursorX,
                        snap.touchCursorY,
                        unitScalePx,
                        hud.bladeStyle.primaryColor,
                        hud.reducedEffects
                    )
                }

                // Floating score & combo popups
                for (ft in snap.floatingTexts) {
                    if (!ft.active) continue
                    val alpha = (1f - (ft.lifeSeconds / ft.maxLifeSeconds)).coerceIn(0f, 1f)
                    textPaint.textSize = unitScalePx * 0.056f * ft.scale
                    textPaint.color = ft.color.copy(alpha = alpha).toArgb()
                    textPaint.setShadowLayer(12f, 0f, 0f, Color.Black.copy(alpha = alpha).toArgb())
                    nativeCanvas.drawText(
                        ft.text,
                        ft.x * unitScalePx,
                        ft.y * unitScalePx,
                        textPaint
                    )
                }

                restore()
            }

            // Bomb explosion screen flash
            if (snap.bombFlashAlpha > 0f) {
                drawRect(
                    color = Color.White.copy(alpha = snap.bombFlashAlpha * 0.72f),
                    size = size
                )
            }
        }

        // HUD Overlay
        HudOverlay(
            hud = hud,
            onPauseClick = onPauseToggle,
            onToggleSound = onToggleSound,
            onSwitchCamera = onSwitchCamera
        )

        // Subtle fallback hint pill along bottom edge during touch fallback mode
        if (hud.inputMode == InputMode.TOUCH_FALLBACK && hud.phase == GamePhase.PLAYING) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(NeonSurface.copy(alpha = 0.65f))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.touch_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Countdown overlay (3 - 2 - 1 - انطلق!)
        AnimatedVisibility(
            visible = hud.phase == GamePhase.COUNTDOWN,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                text = if (hud.countdownValue > 0) hud.countdownValue.toString() else stringResource(R.string.go_shout),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = if (hud.countdownValue > 0) OrbitronFontFamily else MaterialTheme.typography.displayLarge.fontFamily,
                    fontSize = 96.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (hud.countdownValue > 0) NeonCyan else NeonGold
            )
        }

        // Pause dialog overlay
        if (hud.phase == GamePhase.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeonVoid.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(NeonSurface)
                        .border(1.5.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.paused_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { engine.resumeGame() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = NeonVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(240.dp)
                            .height(50.dp)
                            .testTag("pause_resume_button")
                    ) {
                        Text(stringResource(R.string.resume), style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onRestart,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pause_restart_button")
                        ) {
                            Text(stringResource(R.string.restart), color = NeonGold)
                        }
                        OutlinedButton(
                            onClick = onReturnMenu,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pause_menu_button")
                        ) {
                            Text(stringResource(R.string.return_menu), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
