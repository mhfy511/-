package com.game.launcher.playdock.game

import androidx.compose.ui.graphics.Color
import com.game.launcher.playdock.audio.SoundEngine
import com.game.launcher.playdock.camera.MotionFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Core 60 FPS Motion Ninja game simulation engine with pooled entities to minimize GC stutter.
 * Works in aspect-correct logical world coordinates where height = 1.0f and width = aspectRatio.
 */
class GameEngine(
    private val soundEngine: SoundEngine,
    private val onGameOver: (GameHudState) -> Unit
) {
    private val random = Random.Default
    private val comboSystem = ComboSystem()
    private val waveDirector = WaveDirector(random)

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    // Pooled entities (zero per-frame list allocations)
    private val fruitPool = MutableList(MAX_FRUITS) { FruitEntity() }
    private val halfPool = MutableList(MAX_HALVES) { FruitHalfEntity() }
    private val particlePool = MutableList(MAX_PARTICLES) { ParticleEntity() }
    private val floatingTextPool = MutableList(MAX_FLOATING_TEXTS) { FloatingTextEntity() }

    private val rightTrail = ArrayList<BladePoint>(MAX_TRAIL_POINTS)
    private val leftTrail = ArrayList<BladePoint>(MAX_TRAIL_POINTS)
    private val touchTrail = ArrayList<BladePoint>(MAX_TRAIL_POINTS)

    val renderSnapshot = GameRenderSnapshot(
        fruits = fruitPool,
        halves = halfPool,
        particles = particlePool,
        floatingTexts = floatingTextPool,
        rightTrail = rightTrail,
        leftTrail = leftTrail,
        touchTrail = touchTrail
    )

    private data class PendingSpawn(
        val type: FruitType,
        val spawnXRatio: Float,
        val targetXRatio: Float,
        val peakHeightRatio: Float,
        var delaySeconds: Float
    )

    private val pendingSpawns = ArrayList<PendingSpawn>(24)

    private var nextFruitId = 1L
    private var countdownTimer = 0f
    private var lastCountdownShown = 0
    private var sensitivityMultiplier = 1.0f
    private var whooshCooldownMs = 0L
    private var shakeIntensity = 0f
    private var activeBestScore = 0
    private var dpadNormalizedX = 0.5f
    private var dpadNormalizedY = 0.5f

    // Locks access between CameraX background analysis thread and Compose game loop
    private val inputLock = Any()
    private var prevRightX = -1f
    private var prevRightY = -1f
    private var prevLeftX = -1f
    private var prevLeftY = -1f
    private var prevTouchX = -1f
    private var prevTouchY = -1f
    private var pendingRightSegment: SliceSegment? = null
    private var pendingLeftSegment: SliceSegment? = null
    private var pendingTouchSegments = ArrayList<SliceSegment>(8)

    private data class SliceSegment(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val speedNormPerSec: Float
    )

    fun configureSettings(
        sensitivity: Float,
        soundEnabled: Boolean,
        reducedEffects: Boolean,
        bladeStyle: BladeStyle,
        mode: GameMode,
        bestScore: Int,
        inputMode: InputMode,
        cameraAvailable: Boolean
    ) {
        sensitivityMultiplier = sensitivity.coerceIn(0.6f, 1.6f)
        soundEngine.setEnabled(soundEnabled)
        activeBestScore = bestScore
        _hudState.update { state ->
            state.copy(
                soundEnabled = soundEnabled,
                reducedEffects = reducedEffects,
                bladeStyle = bladeStyle,
                mode = if (state.phase == GamePhase.MENU) mode else state.mode,
                bestScore = if (state.phase == GamePhase.MENU || state.phase == GamePhase.GAME_OVER) bestScore else state.bestScore,
                inputMode = inputMode,
                cameraAvailable = cameraAvailable,
                trackingQuality = if (inputMode == InputMode.TOUCH_FALLBACK) {
                    TrackingQuality.TOUCH_FALLBACK
                } else {
                    state.trackingQuality
                }
            )
        }
    }

    fun setAspectRatio(widthPx: Float, heightPx: Float) {
        if (widthPx > 0f && heightPx > 0f) {
            renderSnapshot.aspectRatio = (widthPx / heightPx).coerceIn(1.0f, 3.0f)
        }
    }

    fun startGame(mode: GameMode, bestScoreForMode: Int, inputMode: InputMode) {
        clearPools()
        pendingSpawns.clear()
        comboSystem.reset()
        waveDirector.reset()
        activeBestScore = bestScoreForMode
        countdownTimer = 2.6f
        lastCountdownShown = 4
        shakeIntensity = 0f
        renderSnapshot.bombFlashAlpha = 0f
        renderSnapshot.freezeOverlayAlpha = 0f
        renderSnapshot.frenzyOverlayAlpha = 0f
        synchronized(inputLock) {
            rightTrail.clear()
            leftTrail.clear()
            touchTrail.clear()
            pendingRightSegment = null
            pendingLeftSegment = null
            pendingTouchSegments.clear()
            prevRightX = -1f
            prevLeftX = -1f
            prevTouchX = -1f
        }

        _hudState.update {
            it.copy(
                phase = GamePhase.COUNTDOWN,
                mode = mode,
                score = 0,
                bestScore = bestScoreForMode,
                isNewRecord = false,
                lives = if (mode == GameMode.CLASSIC) 3 else 0,
                maxLives = if (mode == GameMode.CLASSIC) 3 else 0,
                timeRemainingSeconds = if (mode == GameMode.TIME_ATTACK) TIME_ATTACK_SECONDS else 0f,
                countdownValue = 3,
                comboCount = 0,
                maxCombo = 0,
                slicedFruits = 0,
                totalFruitsSpawned = 0,
                freezeTimerSeconds = 0f,
                frenzyTimerSeconds = 0f,
                waveNumber = 1,
                inputMode = inputMode
            )
        }
    }

    fun pauseGame() {
        if (_hudState.value.phase == GamePhase.PLAYING || _hudState.value.phase == GamePhase.COUNTDOWN) {
            _hudState.update { it.copy(phase = GamePhase.PAUSED) }
        }
    }

    fun resumeGame() {
        if (_hudState.value.phase == GamePhase.PAUSED) {
            _hudState.update { it.copy(phase = GamePhase.PLAYING) }
        }
    }

    fun returnToMenu() {
        clearPools()
        pendingSpawns.clear()
        synchronized(inputLock) {
            rightTrail.clear()
            leftTrail.clear()
            touchTrail.clear()
            pendingRightSegment = null
            pendingLeftSegment = null
            pendingTouchSegments.clear()
        }
        _hudState.update { it.copy(phase = GamePhase.MENU, comboCount = 0, freezeTimerSeconds = 0f, frenzyTimerSeconds = 0f) }
    }

    fun updateTrackingQuality(quality: TrackingQuality) {
        if (_hudState.value.inputMode == InputMode.CAMERA) {
            _hudState.update { it.copy(trackingQuality = quality) }
        }
    }

    fun setInputMode(mode: InputMode) {
        synchronized(inputLock) {
            rightTrail.clear()
            leftTrail.clear()
            touchTrail.clear()
            pendingRightSegment = null
            pendingLeftSegment = null
            pendingTouchSegments.clear()
            prevRightX = -1f
            prevLeftX = -1f
            prevTouchX = -1f
            renderSnapshot.rightCursorActive = false
            renderSnapshot.leftCursorActive = false
            renderSnapshot.touchCursorActive = false
        }
        _hudState.update {
            it.copy(
                inputMode = mode,
                trackingQuality = if (mode == InputMode.TOUCH_FALLBACK) {
                    TrackingQuality.TOUCH_FALLBACK
                } else {
                    TrackingQuality.NO_PERSON
                }
            )
        }
    }

    /**
     * Receives real-time ML Kit pose landmarks from CameraX analyzer thread.
     */
    fun onMotionFrame(frame: MotionFrame) {
        if (_hudState.value.inputMode != InputMode.CAMERA) return
        val nowMs = System.currentTimeMillis()
        val aspect = renderSnapshot.aspectRatio

        synchronized(inputLock) {
            // Right hand
            if (frame.rightHand.isActive) {
                val wx = frame.rightHand.x * aspect
                val wy = frame.rightHand.y
                renderSnapshot.rightCursorX = wx
                renderSnapshot.rightCursorY = wy
                renderSnapshot.rightCursorActive = true
                if (prevRightX >= 0f) {
                    pendingRightSegment = SliceSegment(
                        x1 = prevRightX,
                        y1 = prevRightY,
                        x2 = wx,
                        y2 = wy,
                        speedNormPerSec = frame.rightHand.speedNormPerSec
                    )
                }
                prevRightX = wx
                prevRightY = wy
                appendTrail(rightTrail, wx, wy, nowMs)
            } else {
                prevRightX = -1f
                renderSnapshot.rightCursorActive = false
            }

            // Left hand
            if (frame.leftHand.isActive) {
                val wx = frame.leftHand.x * aspect
                val wy = frame.leftHand.y
                renderSnapshot.leftCursorX = wx
                renderSnapshot.leftCursorY = wy
                renderSnapshot.leftCursorActive = true
                if (prevLeftX >= 0f) {
                    pendingLeftSegment = SliceSegment(
                        x1 = prevLeftX,
                        y1 = prevLeftY,
                        x2 = wx,
                        y2 = wy,
                        speedNormPerSec = frame.leftHand.speedNormPerSec
                    )
                }
                prevLeftX = wx
                prevLeftY = wy
                appendTrail(leftTrail, wx, wy, nowMs)
            } else {
                prevLeftX = -1f
                renderSnapshot.leftCursorActive = false
            }
        }

        _hudState.update { state ->
            if (state.trackingQuality != frame.quality && state.inputMode == InputMode.CAMERA) {
                state.copy(trackingQuality = frame.quality)
            } else {
                state
            }
        }
    }

    /**
     * Handles real touch / mouse fallback drag input in normalized [0..1] screen coordinates.
     */
    fun onTouchSliceStart(normX: Float, normY: Float) {
        val aspect = renderSnapshot.aspectRatio
        val wx = normX.coerceIn(0f, 1f) * aspect
        val wy = normY.coerceIn(0f, 1f)
        val nowMs = System.currentTimeMillis()
        synchronized(inputLock) {
            touchTrail.clear()
            prevTouchX = wx
            prevTouchY = wy
            renderSnapshot.touchCursorX = wx
            renderSnapshot.touchCursorY = wy
            renderSnapshot.touchCursorActive = true
            appendTrail(touchTrail, wx, wy, nowMs)
        }
    }

    fun onTouchSliceMove(normX: Float, normY: Float) {
        val aspect = renderSnapshot.aspectRatio
        val wx = normX.coerceIn(0f, 1f) * aspect
        val wy = normY.coerceIn(0f, 1f)
        val nowMs = System.currentTimeMillis()
        synchronized(inputLock) {
            if (prevTouchX >= 0f) {
                val dist = hypot(wx - prevTouchX, wy - prevTouchY)
                if (dist > 0.004f) {
                    val seg = SliceSegment(
                        x1 = prevTouchX,
                        y1 = prevTouchY,
                        x2 = wx,
                        y2 = wy,
                        speedNormPerSec = (dist / 0.016f).coerceAtLeast(1.2f)
                    )
                    if (pendingTouchSegments.size < 8) {
                        pendingTouchSegments.add(seg)
                    }
                    prevTouchX = wx
                    prevTouchY = wy
                    renderSnapshot.touchCursorX = wx
                    renderSnapshot.touchCursorY = wy
                    renderSnapshot.touchCursorActive = true
                    appendTrail(touchTrail, wx, wy, nowMs)
                }
            } else {
                onTouchSliceStart(normX, normY)
            }
        }
    }

    fun onTouchSliceEnd() {
        synchronized(inputLock) {
            prevTouchX = -1f
            renderSnapshot.touchCursorActive = false
        }
    }

    /**
     * D-Pad / TV remote fallback slash action moving virtual katana across the screen.
     */
    fun onDpadMove(dx: Float, dy: Float) {
        val nextX = (dpadNormalizedX + dx * 0.14f).coerceIn(0.06f, 0.94f)
        val nextY = (dpadNormalizedY + dy * 0.14f).coerceIn(0.08f, 0.92f)
        if (_hudState.value.inputMode != InputMode.TOUCH_FALLBACK) {
            setInputMode(InputMode.TOUCH_FALLBACK)
        }
        onTouchSliceMove(nextX, nextY)
        dpadNormalizedX = nextX
        dpadNormalizedY = nextY
    }

    /**
     * Advances the simulation by [rawDtSeconds]. Called once per frame from Compose withFrameNanos.
     */
    fun step(rawDtSeconds: Float) {
        val dt = rawDtSeconds.coerceIn(0.001f, 0.05f)
        val nowMs = System.currentTimeMillis()
        val state = _hudState.value

        // Always prune old trail points so ribbons decay smoothly even on menu/pause
        synchronized(inputLock) {
            pruneTrail(rightTrail, nowMs)
            pruneTrail(leftTrail, nowMs)
            pruneTrail(touchTrail, nowMs)
        }

        // Decay screen flash and shake
        renderSnapshot.bombFlashAlpha = (renderSnapshot.bombFlashAlpha - dt * 2.4f).coerceAtLeast(0f)
        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 3.8f).coerceAtLeast(0f)
            if (!state.reducedEffects) {
                renderSnapshot.screenShakeX = (random.nextFloat() * 2f - 1f) * shakeIntensity
                renderSnapshot.screenShakeY = (random.nextFloat() * 2f - 1f) * shakeIntensity
            } else {
                renderSnapshot.screenShakeX = 0f
                renderSnapshot.screenShakeY = 0f
            }
        } else {
            renderSnapshot.screenShakeX = 0f
            renderSnapshot.screenShakeY = 0f
        }

        if (state.phase == GamePhase.COUNTDOWN) {
            countdownTimer -= dt
            val shown = when {
                countdownTimer > 1.75f -> 3
                countdownTimer > 0.95f -> 2
                countdownTimer > 0.25f -> 1
                else -> 0
            }
            if (shown != lastCountdownShown) {
                lastCountdownShown = shown
                if (shown > 0) soundEngine.playCountdownTick() else soundEngine.playGo()
                _hudState.update { it.copy(countdownValue = shown) }
            }
            if (countdownTimer <= 0f) {
                _hudState.update { it.copy(phase = GamePhase.PLAYING) }
            }
            renderSnapshot.frameRevision++
            return
        }

        if (state.phase != GamePhase.PLAYING) {
            // Still animate particles/halves subtly after Game Over for satisfying finish
            if (state.phase == GamePhase.GAME_OVER) {
                updateHalves(dt)
                updateParticles(dt)
                updateFloatingTexts(dt)
            }
            renderSnapshot.frameRevision++
            return
        }

        // Timers
        var freezeRemaining = (state.freezeTimerSeconds - dt).coerceAtLeast(0f)
        var frenzyRemaining = (state.frenzyTimerSeconds - dt).coerceAtLeast(0f)
        val timeScale = if (freezeRemaining > 0f) 0.42f else 1.0f
        val worldDt = dt * timeScale

        renderSnapshot.freezeOverlayAlpha = if (freezeRemaining > 0f) {
            ((freezeRemaining / 1.0f).coerceAtMost(1f) * 0.52f)
        } else {
            0f
        }
        renderSnapshot.frenzyOverlayAlpha = if (frenzyRemaining > 0f) {
            ((frenzyRemaining / 1.0f).coerceAtMost(1f) * 0.28f)
        } else {
            0f
        }

        // Time attack clock (also slows slightly during Freeze)
        var timeRemaining = state.timeRemainingSeconds
        if (state.mode == GameMode.TIME_ATTACK) {
            timeRemaining = (timeRemaining - dt * (if (freezeRemaining > 0f) 0.45f else 1f)).coerceAtLeast(0f)
            if (timeRemaining <= 0f) {
                finishGame()
                return
            }
        }

        // Wave director spawning
        val waveItems = waveDirector.update(worldDt, state.mode, frenzyRemaining > 0f)
        for (item in waveItems) {
            pendingSpawns.add(
                PendingSpawn(
                    type = item.type,
                    spawnXRatio = item.spawnXRatio,
                    targetXRatio = item.targetXRatio,
                    peakHeightRatio = item.peakHeightRatio,
                    delaySeconds = item.delaySeconds
                )
            )
        }
        processPendingSpawns(worldDt)

        // Grab pending blade segments safely
        var rSeg: SliceSegment? = null
        var lSeg: SliceSegment? = null
        val tSegs = ArrayList<SliceSegment>(8)
        synchronized(inputLock) {
            rSeg = pendingRightSegment
            pendingRightSegment = null
            lSeg = pendingLeftSegment
            pendingLeftSegment = null
            if (pendingTouchSegments.isNotEmpty()) {
                tSegs.addAll(pendingTouchSegments)
                pendingTouchSegments.clear()
            }
        }

        // Slice threshold tuned so stationary hands don't accidentally slice
        val minSliceSpeed = (MIN_SLICE_SPEED_BASE / sensitivityMultiplier).coerceIn(0.32f, 1.35f)
        var gameEndedThisTick = false

        val checkSegment: (SliceSegment, Boolean) -> Unit = { seg, isTouch ->
            if (!gameEndedThisTick && (isTouch || seg.speedNormPerSec >= minSliceSpeed)) {
                if (nowMs - whooshCooldownMs > 180L && seg.speedNormPerSec >= minSliceSpeed * 1.45f) {
                    whooshCooldownMs = nowMs
                    soundEngine.playWhoosh()
                }
                val result = checkSliceHits(seg, nowMs, state.mode, frenzyRemaining > 0f)
                if (result.hitFreeze) freezeRemaining = FREEZE_DURATION_SECONDS
                if (result.hitFrenzy) frenzyRemaining = FRENZY_DURATION_SECONDS
                if (result.endedGame) gameEndedThisTick = true
            }
        }

        rSeg?.let { checkSegment(it, false) }
        lSeg?.let { checkSegment(it, false) }
        for (seg in tSegs) {
            checkSegment(seg, true)
        }

        if (gameEndedThisTick) {
            renderSnapshot.frameRevision++
            return
        }

        // Update world entities
        val missedCount = updateFruits(worldDt)
        updateHalves(worldDt)
        updateParticles(dt)
        updateFloatingTexts(dt)

        var newLives = _hudState.value.lives
        if (state.mode == GameMode.CLASSIC && missedCount > 0) {
            newLives = (newLives - missedCount).coerceAtLeast(0)
            spawnFloatingText(
                text = "-$missedCount ❤️",
                x = renderSnapshot.aspectRatio * 0.5f,
                y = 0.85f,
                color = Color(0xFFFF3D3D),
                scale = 1.15f
            )
            if (newLives <= 0) {
                _hudState.update { it.copy(lives = 0) }
                finishGame()
                return
            }
        }

        val currentCombo = comboSystem.decayIfExpired(nowMs)
        _hudState.update { current ->
            current.copy(
                lives = newLives,
                timeRemainingSeconds = timeRemaining,
                comboCount = currentCombo,
                maxCombo = comboSystem.maxCombo,
                freezeTimerSeconds = freezeRemaining,
                frenzyTimerSeconds = frenzyRemaining,
                waveNumber = waveDirector.waveNumber
            )
        }

        renderSnapshot.frameRevision++
    }

    private fun processPendingSpawns(dt: Float) {
        val iterator = pendingSpawns.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            item.delaySeconds -= dt
            if (item.delaySeconds <= 0f) {
                spawnFruit(item)
                iterator.remove()
            }
        }
    }

    private fun spawnFruit(spec: PendingSpawn) {
        val slot = fruitPool.firstOrNull { !it.active } ?: return
        val aspect = renderSnapshot.aspectRatio
        val spawnX = spec.spawnXRatio * aspect
        val spawnY = 1.09f
        val targetX = spec.targetXRatio * aspect

        // Compute exact upward velocity to reach desired peakHeightRatio under GRAVITY
        val peakHeight = spec.peakHeightRatio.coerceIn(0.58f, 0.90f)
        val vy = -sqrt(2f * GRAVITY * peakHeight)
        val flightTimeToPeak = -vy / GRAVITY
        val vx = ((targetX - spawnX) / (flightTimeToPeak * 1.45f)).coerceIn(-0.95f, 0.95f)

        slot.id = nextFruitId++
        slot.type = spec.type
        slot.x = spawnX
        slot.y = spawnY
        slot.vx = vx
        slot.vy = vy
        slot.rotationDeg = random.nextFloat() * 360f
        slot.angularVelDeg = (random.nextFloat() * 2f - 1f) * 190f
        slot.radius = spec.type.radiusWorld
        slot.sliced = false
        slot.enteredArena = false
        slot.active = true

        if (!spec.type.isBomb) {
            _hudState.update { it.copy(totalFruitsSpawned = it.totalFruitsSpawned + 1) }
        }
    }

    private data class SliceHitOutcome(
        val hitFreeze: Boolean = false,
        val hitFrenzy: Boolean = false,
        val endedGame: Boolean = false
    )

    private fun checkSliceHits(
        seg: SliceSegment,
        nowMs: Long,
        mode: GameMode,
        isFrenzy: Boolean
    ): SliceHitOutcome {
        var hitFreeze = false
        var hitFrenzy = false
        var endedGame = false

        for (fruit in fruitPool) {
            if (!fruit.active || fruit.sliced) continue
            // Slight forgiving hitbox boost for high-energy motion camera play
            val hitRadius = fruit.radius * (if (fruit.type.isBomb) 0.92f else 1.24f)
            if (SlicerMath.segmentIntersectsCircle(
                    seg.x1, seg.y1, seg.x2, seg.y2,
                    fruit.x, fruit.y, hitRadius
                )
            ) {
                fruit.sliced = true
                fruit.active = false
                val cutAngle = SlicerMath.sliceAngleRad(seg.x1, seg.y1, seg.x2, seg.y2)

                if (fruit.type.isBomb) {
                    handleBombSliced(fruit, mode)
                    if (mode == GameMode.CLASSIC) {
                        endedGame = true
                        break
                    }
                } else {
                    if (fruit.type == FruitType.FREEZE_BERRY) {
                        hitFreeze = true
                        soundEngine.playFreeze()
                        spawnFloatingText("تجميد!", fruit.x, fruit.y - 0.05f, Color(0xFF66E8FF), 1.3f)
                    } else if (fruit.type == FruitType.FRENZY_STAR) {
                        hitFrenzy = true
                        soundEngine.playFrenzy()
                        spawnFloatingText("نقاط ×2!", fruit.x, fruit.y - 0.05f, Color(0xFFFFD600), 1.35f)
                    } else {
                        soundEngine.playSlice()
                    }

                    splitFruitIntoHalves(fruit, cutAngle)
                    spawnJuiceParticles(fruit, cutAngle)

                    val comboRes = comboSystem.registerFruitSlice(
                        basePoints = fruit.type.basePoints,
                        nowMs = nowMs,
                        frenzyMultiplier = if (isFrenzy) 2 else 1
                    )
                    if (comboRes.triggeredComboBanner) {
                        soundEngine.playCombo()
                        spawnFloatingText(
                            text = "كومبو ×${comboRes.comboCount}! +${comboRes.comboBonusPoints}",
                            x = fruit.x,
                            y = fruit.y - 0.11f,
                            color = Color(0xFFFFD600),
                            scale = 1.45f
                        )
                    }
                    spawnFloatingText(
                        text = "+${comboRes.pointsAwarded}",
                        x = fruit.x,
                        y = fruit.y,
                        color = fruit.type.fleshColor,
                        scale = 1.05f
                    )

                    _hudState.update { s ->
                        val nextScore = s.score + comboRes.pointsAwarded
                        val newRecord = nextScore > activeBestScore
                        s.copy(
                            score = nextScore,
                            bestScore = maxOf(s.bestScore, nextScore),
                            isNewRecord = newRecord,
                            slicedFruits = s.slicedFruits + 1,
                            comboCount = comboRes.comboCount,
                            maxCombo = maxOf(s.maxCombo, comboRes.comboCount)
                        )
                    }
                }
            }
        }
        return SliceHitOutcome(hitFreeze, hitFrenzy, endedGame)
    }

    private fun handleBombSliced(bomb: FruitEntity, mode: GameMode) {
        soundEngine.playBomb()
        shakeIntensity = if (_hudState.value.reducedEffects) 0f else 0.045f
        renderSnapshot.bombFlashAlpha = if (_hudState.value.reducedEffects) 0.25f else 0.85f
        spawnExplosionParticles(bomb.x, bomb.y)

        if (mode == GameMode.CLASSIC) {
            spawnFloatingText("انفجار!", bomb.x, bomb.y, Color(0xFFFF3D3D), 1.6f)
            _hudState.update { it.copy(lives = 0) }
            finishGame()
        } else if (mode == GameMode.TIME_ATTACK) {
            spawnFloatingText("-25", bomb.x, bomb.y, Color(0xFFFF3D3D), 1.45f)
            _hudState.update { s ->
                s.copy(score = (s.score - 25).coerceAtLeast(0), comboCount = 0)
            }
            comboSystem.reset()
        }
    }

    private fun splitFruitIntoHalves(fruit: FruitEntity, cutAngleRad: Float) {
        val (nx, ny) = SlicerMath.separationNormal(cutAngleRad)
        val impulse = 0.30f

        for (isUpper in listOf(true, false)) {
            val slot = halfPool.firstOrNull { !it.active } ?: continue
            val sign = if (isUpper) -1f else 1f
            slot.type = fruit.type
            slot.x = fruit.x + nx * sign * 0.015f
            slot.y = fruit.y + ny * sign * 0.015f
            slot.vx = fruit.vx * 0.65f + nx * sign * impulse
            slot.vy = fruit.vy * 0.45f + ny * sign * impulse - 0.14f
            slot.rotationDeg = fruit.rotationDeg
            slot.angularVelDeg = sign * (180f + random.nextFloat() * 140f)
            slot.cutAngleRad = cutAngleRad
            slot.isUpperHalf = isUpper
            slot.radius = fruit.radius
            slot.alpha = 1f
            slot.lifeSeconds = 0f
            slot.active = true
        }
    }

    private fun spawnJuiceParticles(fruit: FruitEntity, cutAngleRad: Float) {
        val count = if (_hudState.value.reducedEffects) 8 else 18
        val baseDirX = cos(cutAngleRad)
        val baseDirY = sin(cutAngleRad)
        for (i in 0 until count) {
            val slot = particlePool.firstOrNull { !it.active } ?: break
            val spreadAngle = (random.nextFloat() - 0.5f) * 2.5f
            val speed = 0.25f + random.nextFloat() * 0.85f
            val ca = cos(spreadAngle)
            val sa = sin(spreadAngle)
            val dirX = baseDirX * ca - baseDirY * sa
            val dirY = baseDirX * sa + baseDirY * ca

            slot.x = fruit.x
            slot.y = fruit.y
            slot.vx = dirX * speed + fruit.vx * 0.2f
            slot.vy = dirY * speed - 0.18f
            slot.size = 0.008f + random.nextFloat() * 0.016f
            slot.color = if (i % 3 == 0) fruit.type.rindColor else fruit.type.juiceColor
            slot.lifeSeconds = 0f
            slot.maxLifeSeconds = 0.42f + random.nextFloat() * 0.35f
            slot.active = true
        }
    }

    private fun spawnExplosionParticles(x: Float, y: Float) {
        val count = if (_hudState.value.reducedEffects) 14 else 32
        for (i in 0 until count) {
            val slot = particlePool.firstOrNull { !it.active } ?: break
            val angle = random.nextFloat() * (Math.PI * 2.0).toFloat()
            val speed = 0.35f + random.nextFloat() * 1.15f
            slot.x = x
            slot.y = y
            slot.vx = cos(angle) * speed
            slot.vy = sin(angle) * speed
            slot.size = 0.012f + random.nextFloat() * 0.022f
            slot.color = when (i % 3) {
                0 -> Color(0xFFFF3D3D)
                1 -> Color(0xFFFFB800)
                else -> Color.White
            }
            slot.lifeSeconds = 0f
            slot.maxLifeSeconds = 0.45f + random.nextFloat() * 0.40f
            slot.active = true
        }
    }

    private fun spawnFloatingText(text: String, x: Float, y: Float, color: Color, scale: Float) {
        val slot = floatingTextPool.firstOrNull { !it.active } ?: return
        slot.text = text
        slot.x = x
        slot.y = y
        slot.vy = -0.22f
        slot.color = color
        slot.scale = scale
        slot.lifeSeconds = 0f
        slot.maxLifeSeconds = 0.85f
        slot.active = true
    }

    private fun updateFruits(dt: Float): Int {
        var missedRegularFruits = 0
        for (fruit in fruitPool) {
            if (!fruit.active) continue
            fruit.vy += GRAVITY * dt
            fruit.x += fruit.vx * dt
            fruit.y += fruit.vy * dt
            fruit.rotationDeg += fruit.angularVelDeg * dt
            if (fruit.y < 0.92f) {
                fruit.enteredArena = true
            }
            if (fruit.enteredArena && fruit.y > 1.16f && fruit.vy > 0f) {
                fruit.active = false
                if (!fruit.type.isBomb && !fruit.type.isPowerUp && !fruit.sliced) {
                    missedRegularFruits++
                }
            }
        }
        return missedRegularFruits
    }

    private fun updateHalves(dt: Float) {
        for (half in halfPool) {
            if (!half.active) continue
            half.vy += GRAVITY * 1.15f * dt
            half.x += half.vx * dt
            half.y += half.vy * dt
            half.rotationDeg += half.angularVelDeg * dt
            half.lifeSeconds += dt
            half.alpha = (1f - (half.lifeSeconds / 1.35f)).coerceIn(0f, 1f)
            if (half.lifeSeconds >= 1.35f || half.y > 1.35f) {
                half.active = false
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particlePool) {
            if (!p.active) continue
            p.vy += GRAVITY * 0.65f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.lifeSeconds += dt
            if (p.lifeSeconds >= p.maxLifeSeconds) {
                p.active = false
            }
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        for (ft in floatingTextPool) {
            if (!ft.active) continue
            ft.y += ft.vy * dt
            ft.vy *= 0.94f
            ft.lifeSeconds += dt
            if (ft.lifeSeconds >= ft.maxLifeSeconds) {
                ft.active = false
            }
        }
    }

    private fun finishGame() {
        soundEngine.playGameOver()
        val finalState = _hudState.value.copy(
            phase = GamePhase.GAME_OVER,
            maxCombo = maxOf(_hudState.value.maxCombo, comboSystem.maxCombo)
        )
        _hudState.value = finalState
        onGameOver(finalState)
    }

    private fun appendTrail(trail: MutableList<BladePoint>, x: Float, y: Float, nowMs: Long) {
        if (trail.size >= MAX_TRAIL_POINTS) {
            trail.removeAt(0)
        }
        trail.add(BladePoint(x, y, nowMs))
    }

    private fun pruneTrail(trail: MutableList<BladePoint>, nowMs: Long) {
        val cutoff = nowMs - TRAIL_LIFETIME_MS
        while (trail.isNotEmpty() && trail[0].timestampMs < cutoff) {
            trail.removeAt(0)
        }
    }

    private fun clearPools() {
        for (f in fruitPool) f.active = false
        for (h in halfPool) h.active = false
        for (p in particlePool) p.active = false
        for (t in floatingTextPool) t.active = false
    }

    companion object {
        private const val GRAVITY = 1.65f
        private const val MAX_FRUITS = 28
        private const val MAX_HALVES = 44
        private const val MAX_PARTICLES = 180
        private const val MAX_FLOATING_TEXTS = 24
        private const val MAX_TRAIL_POINTS = 18
        private const val TRAIL_LIFETIME_MS = 240L
        private const val MIN_SLICE_SPEED_BASE = 0.62f
        private const val TIME_ATTACK_SECONDS = 60f
        private const val FREEZE_DURATION_SECONDS = 5.0f
        private const val FRENZY_DURATION_SECONDS = 7.0f
    }
}
