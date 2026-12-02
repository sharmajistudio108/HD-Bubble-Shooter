package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.ScoreRecordEntity
import com.example.data.UserSettings
import com.example.ui.theme.CandyMagenta
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

sealed interface AppDestination {
    data object Home : AppDestination
    data object LevelSelect : AppDestination
    data class Playing(val mode: GameMode, val levelId: Int) : AppDestination
}

enum class HapticCue {
    BOUNCE,
    POP,
    BOMB,
    WIN
}

data class GamePlayState(
    val mode: GameMode = GameMode.LEVEL,
    val levelConfig: LevelConfig = LevelCatalog.getLevel(1),
    val difficultyStage: Int = 1,
    val difficultyProfile: DifficultyProfile = LevelManager.difficultyForStage(1),
    val descentTimerRemaining: Float = 26f,
    val status: GameStatus = GameStatus.PLAYING,
    val grid: Map<GridPos, BubbleCell> = emptyMap(),
    val topRowParity: Int = 0,
    val currentColor: BubbleColor = BubbleColor.CYAN,
    val currentSpecial: SpecialBubbleType = SpecialBubbleType.NONE,
    val nextColor: BubbleColor = BubbleColor.RED,
    val flyingBubble: FlyingBubble? = null,
    val fallingBubbles: List<FallingBubble> = emptyList(),
    val particles: List<PopParticle> = emptyList(),
    val shockwaves: List<ShockwaveRing> = emptyList(),
    val scorePopups: List<ScorePopup> = emptyList(),
    val aimAngleRad: Float = (-PI / 2.0).toFloat(),
    val isAiming: Boolean = false,
    val aimTrajectory: AimTrajectory = AimTrajectory(emptyList(), null),
    val score: Int = 0,
    val shotsRemaining: Int = 30,
    val missesUntilDrop: Int = 6,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val bubblesPopped: Int = 0,
    val bombCharges: Int = 1,
    val colorBombCharges: Int = 1,
    val rainbowCharges: Int = 1,
    val starsEarned: Int = 0,
    val boardWidth: Float = 0f,
    val boardHeight: Float = 0f,
    val bubbleRadius: Float = 0f,
    val cannonY: Float = 0f,
    val cannonRecoil: Float = 0f,
    val loadedBubbleScale: Float = 1f,
    val boardDropOffsetY: Float = 0f,
    val boardShake: Float = 0f
)

class GameViewModel(
    private val repository: GameRepository,
    val soundManager: SoundEffectsManager
) : ViewModel() {

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Home)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _gameState = MutableStateFlow(GamePlayState())
    val gameState: StateFlow<GamePlayState> = _gameState.asStateFlow()

    private val _hapticEvents = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
    val hapticEvents: SharedFlow<HapticCue> = _hapticEvents.asSharedFlow()

    val levelProgressMap: StateFlow<Map<Int, LevelProgressEntity>> = repository.levelProgressMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val topScores: StateFlow<List<ScoreRecordEntity>> = repository.topScores
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bestEndlessScore: StateFlow<Int> = repository.bestEndlessScore
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val overallBestScore: StateFlow<Int> = repository.overallBestScore
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    init {
        viewModelScope.launch {
            repository.ensureInitialLevelUnlocked()
        }
        viewModelScope.launch {
            settings.collect { userSettings ->
                soundManager.enabled = userSettings.soundEnabled
            }
        }
    }

    fun navigateHome() {
        _destination.value = AppDestination.Home
    }

    fun navigateToLevelSelect() {
        _destination.value = AppDestination.LevelSelect
    }

    fun startLevel(levelId: Int) {
        val config = LevelCatalog.getLevel(levelId)
        val gridMap = config.initialCells.associateBy { GridPos(it.row, it.col) }
        val activeColors = gridMap.values.map { it.color }.distinct().ifEmpty { config.availableColors }
        val profile = LevelManager.difficultyForStage(levelId)

        _gameState.update { prev ->
            val newState = GamePlayState(
                mode = GameMode.LEVEL,
                levelConfig = config,
                difficultyStage = levelId,
                difficultyProfile = profile,
                descentTimerRemaining = profile.descentTimerSeconds,
                status = GameStatus.PLAYING,
                grid = gridMap,
                topRowParity = 0,
                currentColor = activeColors.random(),
                currentSpecial = SpecialBubbleType.NONE,
                nextColor = activeColors.random(),
                shotsRemaining = config.maxShots,
                missesUntilDrop = profile.missesPerDrop,
                bombCharges = 1,
                colorBombCharges = 1,
                rainbowCharges = 1,
                boardWidth = prev.boardWidth,
                boardHeight = prev.boardHeight,
                bubbleRadius = prev.bubbleRadius,
                cannonY = prev.cannonY
            )
            recomputeAimTrajectory(newState)
        }
        _destination.value = AppDestination.Playing(GameMode.LEVEL, levelId)
    }

    fun startEndless() {
        val profile = LevelManager.difficultyForStage(1)
        val initialMap = LevelManager.buildWaveGrid(profile, topRowParity = 0)
        val endlessConfig = LevelConfig(
            levelId = 0,
            title = "Endless Arcade",
            subtitle = "Difficulty rises with every cleared screen",
            maxShots = 999,
            starOneScore = 1500,
            starTwoScore = 4000,
            starThreeScore = 8000,
            availableColors = profile.availableColors,
            initialCells = initialMap.values.toList()
        )
        _gameState.update { prev ->
            val newState = GamePlayState(
                mode = GameMode.ENDLESS,
                levelConfig = endlessConfig,
                difficultyStage = 1,
                difficultyProfile = profile,
                descentTimerRemaining = profile.descentTimerSeconds,
                status = GameStatus.PLAYING,
                grid = initialMap,
                topRowParity = 0,
                currentColor = profile.availableColors.random(),
                currentSpecial = SpecialBubbleType.NONE,
                nextColor = profile.availableColors.random(),
                shotsRemaining = 999,
                missesUntilDrop = profile.missesPerDrop,
                bombCharges = 1,
                colorBombCharges = 1,
                rainbowCharges = 1,
                boardWidth = prev.boardWidth,
                boardHeight = prev.boardHeight,
                bubbleRadius = prev.bubbleRadius,
                cannonY = prev.cannonY
            )
            recomputeAimTrajectory(newState)
        }
        _destination.value = AppDestination.Playing(GameMode.ENDLESS, 0)
    }

    fun restartCurrentGame() {
        val current = _gameState.value
        if (current.mode == GameMode.ENDLESS) {
            startEndless()
        } else {
            startLevel(current.levelConfig.levelId)
        }
    }

    fun togglePause() {
        _gameState.update { state ->
            when (state.status) {
                GameStatus.PLAYING -> state.copy(status = GameStatus.PAUSED, isAiming = false)
                GameStatus.PAUSED -> state.copy(status = GameStatus.PLAYING)
                else -> state
            }
        }
    }

    fun updateBoardDimensions(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val radius = width / (BubblePhysicsEngine.GRID_COLS * 2f)
        val cannonY = (height - radius * 1.35f).coerceAtLeast(radius * 4f)
        _gameState.update { state ->
            if (state.boardWidth == width && state.boardHeight == height) {
                state
            } else {
                recomputeAimTrajectory(
                    state.copy(
                        boardWidth = width,
                        boardHeight = height,
                        bubbleRadius = radius,
                        cannonY = cannonY
                    )
                )
            }
        }
    }

    fun onAimDrag(touchX: Float, touchY: Float) {
        _gameState.update { state ->
            if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return@update state
            if (state.boardWidth <= 0f) return@update state

            val originX = state.boardWidth / 2f
            val originY = state.cannonY
            val dx = touchX - originX
            val dy = touchY - originY

            if (dy > state.bubbleRadius * 1.1f) {
                return@update state.copy(isAiming = false)
            }

            val rawAngle = atan2(dy, dx)
            val clamped = rawAngle.coerceIn(
                BubblePhysicsEngine.MIN_AIM_ANGLE,
                BubblePhysicsEngine.MAX_AIM_ANGLE
            )
            recomputeAimTrajectory(state.copy(aimAngleRad = clamped, isAiming = true))
        }
    }

    fun onAimRelease() {
        val state = _gameState.value
        if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return
        if (!state.isAiming) return
        fireBubble()
    }

    fun cancelAim() {
        _gameState.update { it.copy(isAiming = false) }
    }

    fun fireBubble() {
        _gameState.update { state ->
            if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return@update state
            if (state.boardWidth <= 0f || state.bubbleRadius <= 0f) return@update state

            val speed = state.bubbleRadius * 42f
            val angle = state.aimAngleRad
            val startX = state.boardWidth / 2f
            val startY = state.cannonY

            val flying = FlyingBubble(
                x = startX,
                y = startY,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                color = state.currentColor,
                special = state.currentSpecial,
                trail = listOf(startX to startY)
            )
            soundManager.playShoot()

            state.copy(
                flyingBubble = flying,
                isAiming = false,
                cannonRecoil = 1f
            )
        }
    }

    fun swapBubbles() {
        _gameState.update { state ->
            if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return@update state
            if (state.currentSpecial != SpecialBubbleType.NONE) {
                return@update state.copy(
                    currentColor = state.nextColor,
                    nextColor = state.currentColor,
                    currentSpecial = SpecialBubbleType.NONE,
                    loadedBubbleScale = 0.65f
                )
            }
            state.copy(
                currentColor = state.nextColor,
                nextColor = state.currentColor,
                loadedBubbleScale = 0.65f
            )
        }
    }

    fun toggleBombPowerUp() {
        _gameState.update { state ->
            if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return@update state
            if (state.currentSpecial == SpecialBubbleType.BOMB) {
                state.copy(currentSpecial = SpecialBubbleType.NONE, loadedBubbleScale = 0.72f)
            } else if (state.bombCharges > 0) {
                state.copy(currentSpecial = SpecialBubbleType.BOMB, loadedBubbleScale = 0.72f)
            } else {
                state
            }
        }
    }

    fun toggleColorBombPowerUp() {
        _gameState.update { state ->
            if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return@update state
            if (state.currentSpecial == SpecialBubbleType.COLOR_BOMB) {
                state.copy(currentSpecial = SpecialBubbleType.NONE, loadedBubbleScale = 0.72f)
            } else if (state.colorBombCharges > 0) {
                state.copy(currentSpecial = SpecialBubbleType.COLOR_BOMB, loadedBubbleScale = 0.72f)
            } else {
                state
            }
        }
    }

    fun toggleRainbowPowerUp() {
        _gameState.update { state ->
            if (state.status != GameStatus.PLAYING || state.flyingBubble != null) return@update state
            if (state.currentSpecial == SpecialBubbleType.RAINBOW) {
                state.copy(currentSpecial = SpecialBubbleType.NONE, loadedBubbleScale = 0.72f)
            } else if (state.rainbowCharges > 0) {
                state.copy(currentSpecial = SpecialBubbleType.RAINBOW, loadedBubbleScale = 0.72f)
            } else {
                state
            }
        }
    }

    fun stepFrame(dtSeconds: Float) {
        val clampedDt = dtSeconds.coerceIn(0.001f, 0.035f)
        val current = _gameState.value
        val endlessTimerActive = current.mode == GameMode.ENDLESS && current.status == GameStatus.PLAYING
        val hasActiveAnimations = endlessTimerActive ||
            current.flyingBubble != null ||
            current.particles.isNotEmpty() ||
            current.fallingBubbles.isNotEmpty() ||
            current.shockwaves.isNotEmpty() ||
            current.scorePopups.isNotEmpty() ||
            current.cannonRecoil > 0f ||
            current.boardShake > 0f ||
            current.loadedBubbleScale < 1f ||
            current.boardDropOffsetY < 0f ||
            current.grid.values.any { it.spawnScale < 1f }

        if (!hasActiveAnimations) return

        _gameState.update { state ->
            var next = advanceVisualEffects(state, clampedDt)
            if (next.status == GameStatus.PLAYING) {
                if (next.mode == GameMode.ENDLESS) {
                    next = advanceEndlessDescentTimer(next, clampedDt)
                }
                if (next.status == GameStatus.PLAYING && next.flyingBubble != null) {
                    next = advanceFlyingBubble(next, clampedDt)
                }
            }
            next
        }
    }

    private fun advanceEndlessDescentTimer(state: GamePlayState, dt: Float): GamePlayState {
        if (state.grid.isEmpty()) return state
        val remaining = state.descentTimerRemaining - dt
        if (remaining > 0f) {
            return state.copy(descentTimerRemaining = remaining)
        }
        return pushCeilingDown(state).copy(
            descentTimerRemaining = state.difficultyProfile.descentTimerSeconds
        )
    }

    private fun pushCeilingDown(state: GamePlayState): GamePlayState {
        val r = state.bubbleRadius.coerceAtLeast(16f)
        val shifted = mutableMapOf<GridPos, BubbleCell>()
        val nextParity = (state.topRowParity + 1) % 2
        for ((pos, cell) in state.grid) {
            val newRow = pos.row + 1
            shifted[GridPos(newRow, pos.col)] = cell.copy(row = newRow)
        }
        val topCols = BubblePhysicsEngine.colsInRow(0, nextParity)
        val palette = state.difficultyProfile.availableColors
        for (c in 0 until topCols) {
            shifted[GridPos(0, c)] = BubbleCell(
                row = 0,
                col = c,
                color = palette.random(),
                spawnScale = 0.72f
            )
        }

        val breached = shifted.keys.any { it.row >= BubblePhysicsEngine.DANGER_ROW }
        var nextStatus = state.status
        if (breached) {
            nextStatus = GameStatus.GAME_OVER
            soundManager.playGameOver()
            viewModelScope.launch {
                repository.saveEndlessRun(
                    score = state.score,
                    maxCombo = state.maxCombo,
                    bubblesPopped = state.bubblesPopped
                )
            }
        }

        return recomputeAimTrajectory(
            state.copy(
                grid = shifted,
                topRowParity = nextParity,
                status = nextStatus,
                missesUntilDrop = state.difficultyProfile.missesPerDrop,
                boardDropOffsetY = -(r * BubblePhysicsEngine.SQRT_3),
                boardShake = 0.45f
            )
        )
    }

    private fun advanceVisualEffects(state: GamePlayState, dt: Float): GamePlayState {
        val r = state.bubbleRadius.coerceAtLeast(16f)
        val gravity = r * 36f

        val nextFalling = if (state.fallingBubbles.isEmpty()) state.fallingBubbles else {
            state.fallingBubbles.mapNotNull { fb ->
                val ny = fb.y + fb.vy * dt
                val nx = fb.x + fb.vx * dt
                val nvy = fb.vy + gravity * dt
                val nAlpha = (fb.alpha - dt * 0.85f).coerceAtLeast(0f)
                if (ny > state.boardHeight + r * 2f || nAlpha <= 0f) {
                    null
                } else {
                    fb.copy(
                        x = nx,
                        y = ny,
                        vy = nvy,
                        alpha = nAlpha,
                        rotation = fb.rotation + fb.angularVelocity * dt
                    )
                }
            }
        }

        val nextParticles = if (state.particles.isEmpty()) state.particles else {
            state.particles.mapNotNull { p ->
                val nl = p.life - dt
                if (nl <= 0f) null
                else p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + r * 12f * dt,
                    life = nl
                )
            }
        }

        val nextShockwaves = if (state.shockwaves.isEmpty()) state.shockwaves else {
            state.shockwaves.mapNotNull { sw ->
                val nl = sw.life - dt
                if (nl <= 0f) null
                else {
                    val progress = 1f - (nl / sw.maxLife)
                    sw.copy(
                        currentRadius = sw.maxRadius * (0.25f + 0.75f * progress),
                        life = nl
                    )
                }
            }
        }

        val nextPopups = if (state.scorePopups.isEmpty()) state.scorePopups else {
            state.scorePopups.mapNotNull { pop ->
                val nl = pop.life - dt
                if (nl <= 0f) null
                else pop.copy(
                    y = pop.y - r * 1.8f * dt,
                    life = nl
                )
            }
        }

        val nextRecoil = (state.cannonRecoil - dt * 6.5f).coerceAtLeast(0f)
        val nextShake = (state.boardShake - dt * 5.0f).coerceAtLeast(0f)
        val nextLoadedScale = if (state.loadedBubbleScale < 1f) {
            (state.loadedBubbleScale + dt * 5.5f).coerceAtMost(1f)
        } else 1f
        val nextDropOffset = if (state.boardDropOffsetY < 0f) {
            (state.boardDropOffsetY + r * 8.5f * dt).coerceAtMost(0f)
        } else 0f

        val nextGrid = if (state.grid.values.any { it.spawnScale < 1f }) {
            state.grid.mapValues { (_, cell) ->
                if (cell.spawnScale < 1f) {
                    cell.copy(spawnScale = (cell.spawnScale + dt * 7f).coerceAtMost(1f))
                } else cell
            }
        } else state.grid

        return state.copy(
            grid = nextGrid,
            fallingBubbles = nextFalling,
            particles = nextParticles,
            shockwaves = nextShockwaves,
            scorePopups = nextPopups,
            cannonRecoil = nextRecoil,
            loadedBubbleScale = nextLoadedScale,
            boardDropOffsetY = nextDropOffset,
            boardShake = nextShake
        )
    }

    private fun advanceFlyingBubble(state: GamePlayState, dt: Float): GamePlayState {
        val flying = state.flyingBubble ?: return state
        val r = state.bubbleRadius
        val boardW = state.boardWidth
        if (r <= 0f || boardW <= 0f) return state

        val subSteps = 6
        val subDt = dt / subSteps
        var x = flying.x
        var y = flying.y
        var vx = flying.vx
        var vy = flying.vy
        val trail = flying.trail.toMutableList()
        var bounced = false

        for (step in 0 until subSteps) {
            x += vx * subDt
            y += vy * subDt

            if (x <= r) {
                x = r + (r - x)
                vx = -vx
                bounced = true
            } else if (x >= boardW - r) {
                val rightWall = boardW - r
                x = rightWall - (x - rightWall)
                vx = -vx
                bounced = true
            }

            if (y <= r) {
                y = r
                if (bounced) {
                    soundManager.playBounce()
                    _hapticEvents.tryEmit(HapticCue.BOUNCE)
                }
                return resolveImpact(state, x, y, flying, hitCell = null)
            }

            val hitThreshold = r * 1.84f
            for ((pos, cell) in state.grid) {
                val (cx, cy) = BubblePhysicsEngine.cellToCenter(
                    cell.row,
                    cell.col,
                    r,
                    state.topRowParity
                )
                if (kotlin.math.abs(y - cy) <= hitThreshold && hypot(x - cx, y - cy) <= hitThreshold) {
                    if (bounced) {
                        soundManager.playBounce()
                        _hapticEvents.tryEmit(HapticCue.BOUNCE)
                    }
                    return resolveImpact(state, x, y, flying, hitCell = pos)
                }
            }
        }

        if (bounced) {
            soundManager.playBounce()
            _hapticEvents.tryEmit(HapticCue.BOUNCE)
        }

        trail.add(x to y)
        if (trail.size > 12) trail.removeAt(0)

        return state.copy(
            flyingBubble = flying.copy(x = x, y = y, vx = vx, vy = vy, trail = trail)
        )
    }

    private fun resolveImpact(
        state: GamePlayState,
        hitX: Float,
        hitY: Float,
        flying: FlyingBubble,
        hitCell: GridPos?
    ): GamePlayState {
        val r = state.bubbleRadius
        val parity = state.topRowParity
        val landing = BubblePhysicsEngine.findNearestEmptyCell(hitX, hitY, r, state.grid, parity)
            ?: return state.copy(flyingBubble = null)

        val mutableGrid = state.grid.toMutableMap()
        mutableGrid[landing] = BubbleCell(
            row = landing.row,
            col = landing.col,
            color = flying.color,
            spawnScale = 0.7f
        )

        var newBombCharges = state.bombCharges
        var newColorBombCharges = state.colorBombCharges
        var newRainbowCharges = state.rainbowCharges
        when (flying.special) {
            SpecialBubbleType.BOMB -> newBombCharges = (newBombCharges - 1).coerceAtLeast(0)
            SpecialBubbleType.COLOR_BOMB -> newColorBombCharges = (newColorBombCharges - 1).coerceAtLeast(0)
            SpecialBubbleType.RAINBOW -> newRainbowCharges = (newRainbowCharges - 1).coerceAtLeast(0)
            SpecialBubbleType.NONE -> Unit
        }

        var colorBombTargetColor: BubbleColor? = null
        val poppedPositions: Set<GridPos> = when (flying.special) {
            SpecialBubbleType.BOMB -> {
                BubblePhysicsEngine.findBombTargets(landing, mutableGrid, parity, radiusSteps = 2)
            }

            SpecialBubbleType.COLOR_BOMB -> {
                val targetColor = hitCell?.let { state.grid[it]?.color }
                    ?: BubblePhysicsEngine.getNeighbors(landing.row, landing.col, parity)
                        .firstNotNullOfOrNull { state.grid[it]?.color }
                    ?: flying.color
                colorBombTargetColor = targetColor
                BubblePhysicsEngine.findAllOfColor(targetColor, state.grid) + landing
            }

            SpecialBubbleType.RAINBOW -> {
                val neighbors = BubblePhysicsEngine.getNeighbors(landing.row, landing.col, parity)
                    .mapNotNull { pos -> mutableGrid[pos]?.let { pos to it.color } }
                val clusters = neighbors
                    .map { (pos, color) ->
                        BubblePhysicsEngine.findColorCluster(pos, color, mutableGrid, parity)
                    }
                val validMulti = clusters.filter { it.size >= 2 }.flatten().toSet()
                if (validMulti.isNotEmpty()) {
                    validMulti + landing
                } else {
                    val bestSingle = clusters.maxByOrNull { it.size } ?: emptySet()
                    if (bestSingle.isNotEmpty()) bestSingle + landing else emptySet()
                }
            }

            SpecialBubbleType.NONE -> {
                val cluster = BubblePhysicsEngine.findColorCluster(
                    landing,
                    flying.color,
                    mutableGrid,
                    parity
                )
                if (cluster.size >= 3) cluster else emptySet()
            }
        }

        val particles = state.particles.toMutableList()
        val shockwaves = state.shockwaves.toMutableList()
        val falling = state.fallingBubbles.toMutableList()
        val popups = state.scorePopups.toMutableList()

        var addedScore = 0
        var newCombo = state.comboCount
        var newMaxCombo = state.maxCombo
        var totalPopped = state.bubblesPopped
        var boardShake = state.boardShake
        var nextMissesUntilDrop = state.missesUntilDrop

        if (poppedPositions.isNotEmpty()) {
            newCombo += 1
            newMaxCombo = maxOf(newMaxCombo, newCombo)
            val comboMultiplier = (1f + (newCombo - 1) * 0.25f) * state.difficultyProfile.scoreMultiplier

            val (landCx, landCy) = BubblePhysicsEngine.cellToCenter(landing.row, landing.col, r, parity)
            when (flying.special) {
                SpecialBubbleType.BOMB -> {
                    soundManager.playBomb()
                    _hapticEvents.tryEmit(HapticCue.BOMB)
                    boardShake = 1f
                    shockwaves.add(
                        ShockwaveRing(
                            x = landCx,
                            y = landCy,
                            color = ElectricGold,
                            currentRadius = r,
                            maxRadius = r * 5.2f,
                            life = 0.42f,
                            maxLife = 0.42f
                        )
                    )
                }

                SpecialBubbleType.COLOR_BOMB -> {
                    soundManager.playColorBomb()
                    _hapticEvents.tryEmit(HapticCue.BOMB)
                    boardShake = 0.85f
                    val burstColor = colorBombTargetColor?.lightColor ?: CandyMagenta
                    shockwaves.add(
                        ShockwaveRing(
                            x = landCx,
                            y = landCy,
                            color = burstColor,
                            currentRadius = r,
                            maxRadius = r * 6.0f,
                            life = 0.48f,
                            maxLife = 0.48f
                        )
                    )
                }

                else -> {
                    soundManager.playPop(newCombo)
                    _hapticEvents.tryEmit(HapticCue.POP)
                    shockwaves.add(
                        ShockwaveRing(
                            x = landCx,
                            y = landCy,
                            color = flying.color.lightColor,
                            currentRadius = r * 0.6f,
                            maxRadius = r * 2.8f,
                            life = 0.30f,
                            maxLife = 0.30f
                        )
                    )
                }
            }

            for (pos in poppedPositions) {
                val cell = mutableGrid.remove(pos) ?: continue
                totalPopped += 1
                val (cx, cy) = BubblePhysicsEngine.cellToCenter(pos.row, pos.col, r, parity)
                if (flying.special == SpecialBubbleType.COLOR_BOMB && pos != landing) {
                    shockwaves.add(
                        ShockwaveRing(
                            x = cx,
                            y = cy,
                            color = cell.color.lightColor,
                            currentRadius = r * 0.4f,
                            maxRadius = r * 2.1f,
                            life = 0.28f,
                            maxLife = 0.28f
                        )
                    )
                }
                repeat(6) {
                    val pAngle = Random.nextFloat() * (2f * PI.toFloat())
                    val pSpeed = r * (3.5f + Random.nextFloat() * 9f)
                    particles.add(
                        PopParticle(
                            x = cx,
                            y = cy,
                            vx = cos(pAngle) * pSpeed,
                            vy = sin(pAngle) * pSpeed - r * 1.8f,
                            color = if (Random.nextBoolean()) cell.color.baseColor else cell.color.lightColor,
                            radius = r * (0.13f + Random.nextFloat() * 0.14f),
                            life = 0.40f,
                            maxLife = 0.40f
                        )
                    )
                }
            }

            val floatingPositions = BubblePhysicsEngine.findFloatingBubbles(mutableGrid, parity)
            for (fPos in floatingPositions) {
                val cell = mutableGrid.remove(fPos) ?: continue
                totalPopped += 1
                val (cx, cy) = BubblePhysicsEngine.cellToCenter(fPos.row, fPos.col, r, parity)
                falling.add(
                    FallingBubble(
                        x = cx,
                        y = cy,
                        vx = (Random.nextFloat() - 0.5f) * r * 5.5f,
                        vy = -r * (2f + Random.nextFloat() * 2.8f),
                        color = cell.color,
                        angularVelocity = (Random.nextFloat() - 0.5f) * 300f
                    )
                )
            }

            val directPoints = (poppedPositions.size * 25 * comboMultiplier).toInt()
            val dropBonus = (floatingPositions.size * 50 * comboMultiplier).toInt()
            addedScore = directPoints + dropBonus

            val sub = when {
                flying.special == SpecialBubbleType.COLOR_BOMB ->
                    "COLOUR BOMBER! ${colorBombTargetColor?.displayName ?: ""}".trim()
                floatingPositions.size >= 4 -> "AVALANCHE! +$dropBonus"
                newCombo >= 2 -> "COMBO x$newCombo!"
                else -> null
            }
            popups.add(
                ScorePopup(
                    x = landCx,
                    y = landCy - r,
                    text = "+$addedScore",
                    subText = sub,
                    color = when {
                        flying.special == SpecialBubbleType.COLOR_BOMB -> CandyMagenta
                        newCombo >= 3 -> ElectricGold
                        else -> NeonCyan
                    },
                    life = 0.95f,
                    maxLife = 0.95f
                )
            )

            if (newCombo > 0 && newCombo % 4 == 0) {
                newRainbowCharges = (newRainbowCharges + 1).coerceAtMost(3)
            }
            if (newCombo > 0 && newCombo % 5 == 0) {
                newColorBombCharges = (newColorBombCharges + 1).coerceAtMost(3)
            }
            if (newCombo > 0 && newCombo % 6 == 0) {
                newBombCharges = (newBombCharges + 1).coerceAtMost(3)
            }
        } else {
            newCombo = 0
            if (state.mode == GameMode.ENDLESS) {
                nextMissesUntilDrop -= 1
            }
        }

        var nextStage = state.difficultyStage
        var nextProfile = state.difficultyProfile
        var nextDescentTimer = state.descentTimerRemaining
        var nextLevelConfig = state.levelConfig
        var nextParity = parity
        var finalGrid: MutableMap<GridPos, BubbleCell> = mutableGrid
        var dropOffsetY = state.boardDropOffsetY

        // Shot-based ceiling descent in Endless Mode
        if (state.mode == GameMode.ENDLESS && nextMissesUntilDrop <= 0 && finalGrid.isNotEmpty()) {
            nextMissesUntilDrop = nextProfile.missesPerDrop
            nextDescentTimer = nextProfile.descentTimerSeconds
            val shifted = mutableMapOf<GridPos, BubbleCell>()
            nextParity = (parity + 1) % 2
            for ((pos, cell) in finalGrid) {
                val newRow = pos.row + 1
                shifted[GridPos(newRow, pos.col)] = cell.copy(row = newRow)
            }
            val topCols = BubblePhysicsEngine.colsInRow(0, nextParity)
            val palette = nextProfile.availableColors
            for (c in 0 until topCols) {
                shifted[GridPos(0, c)] = BubbleCell(
                    row = 0,
                    col = c,
                    color = palette.random(),
                    spawnScale = 0.72f
                )
            }
            finalGrid = shifted
            dropOffsetY = -(r * BubblePhysicsEngine.SQRT_3)
            boardShake = 0.45f
        }

        val nextShotsRemaining = if (state.mode == GameMode.LEVEL) {
            (state.shotsRemaining - 1).coerceAtLeast(0)
        } else {
            state.shotsRemaining
        }

        var updatedScore = state.score + addedScore
        var nextStatus = state.status

        if (state.mode == GameMode.LEVEL && finalGrid.isEmpty()) {
            val shotsBonus = nextShotsRemaining * 50
            updatedScore += shotsBonus
            nextStatus = GameStatus.WON
            soundManager.playWin()
            _hapticEvents.tryEmit(HapticCue.WIN)
            val stars = computeStars(updatedScore, state.levelConfig)
            viewModelScope.launch {
                repository.saveLevelWin(
                    levelId = state.levelConfig.levelId,
                    score = updatedScore,
                    stars = stars,
                    maxCombo = newMaxCombo,
                    bubblesPopped = totalPopped
                )
            }
        } else if (state.mode == GameMode.ENDLESS && finalGrid.isEmpty()) {
            // Level Management System: increment difficulty on every screen clear!
            val clearBonus = 1000 * nextStage
            updatedScore += clearBonus
            nextStage += 1
            nextProfile = LevelManager.difficultyForStage(nextStage)
            nextMissesUntilDrop = nextProfile.missesPerDrop
            nextDescentTimer = nextProfile.descentTimerSeconds
            nextLevelConfig = nextLevelConfig.copy(availableColors = nextProfile.availableColors)
            finalGrid = LevelManager.buildWaveGrid(nextProfile, nextParity).toMutableMap()
            dropOffsetY = -(r * BubblePhysicsEngine.SQRT_3)
            soundManager.playWin()
            _hapticEvents.tryEmit(HapticCue.WIN)

            popups.add(
                ScorePopup(
                    x = state.boardWidth / 2f,
                    y = r * 3.5f,
                    text = "STAGE $nextStage! +$clearBonus",
                    subText = "${nextProfile.colorCount} Colors • Faster Ceiling Drop",
                    color = ElectricGold,
                    life = 1.6f,
                    maxLife = 1.6f
                )
            )
        } else {
            val breachedDangerLine = finalGrid.keys.any { it.row >= BubblePhysicsEngine.DANGER_ROW }
            val outOfShots = state.mode == GameMode.LEVEL && nextShotsRemaining <= 0
            if (breachedDangerLine || outOfShots) {
                nextStatus = GameStatus.GAME_OVER
                soundManager.playGameOver()
                if (state.mode == GameMode.ENDLESS) {
                    viewModelScope.launch {
                        repository.saveEndlessRun(
                            score = updatedScore,
                            maxCombo = newMaxCombo,
                            bubblesPopped = totalPopped
                        )
                    }
                }
            }
        }

        val remainingColors = finalGrid.values.map { it.color }.distinct()
            .ifEmpty { nextProfile.availableColors }
        val nextCurrent = if (state.nextColor in remainingColors) state.nextColor else remainingColors.random()
        val nextQueued = remainingColors.random()
        val stars = computeStars(updatedScore, nextLevelConfig)

        val updated = state.copy(
            levelConfig = nextLevelConfig,
            difficultyStage = nextStage,
            difficultyProfile = nextProfile,
            descentTimerRemaining = nextDescentTimer,
            grid = finalGrid,
            topRowParity = nextParity,
            status = nextStatus,
            currentColor = nextCurrent,
            currentSpecial = SpecialBubbleType.NONE,
            nextColor = nextQueued,
            flyingBubble = null,
            fallingBubbles = falling,
            particles = particles,
            shockwaves = shockwaves,
            scorePopups = popups,
            score = updatedScore,
            shotsRemaining = nextShotsRemaining,
            missesUntilDrop = nextMissesUntilDrop,
            comboCount = newCombo,
            maxCombo = newMaxCombo,
            bubblesPopped = totalPopped,
            bombCharges = newBombCharges,
            colorBombCharges = newColorBombCharges,
            rainbowCharges = newRainbowCharges,
            starsEarned = stars,
            loadedBubbleScale = 0.45f,
            boardDropOffsetY = dropOffsetY,
            boardShake = boardShake
        )
        return recomputeAimTrajectory(updated)
    }

    private fun computeStars(score: Int, config: LevelConfig): Int {
        return when {
            score >= config.starThreeScore -> 3
            score >= config.starTwoScore -> 2
            score >= config.starOneScore || score > 0 -> 1
            else -> 0
        }
    }

    private fun recomputeAimTrajectory(state: GamePlayState): GamePlayState {
        if (state.boardWidth <= 0f || state.bubbleRadius <= 0f) return state
        val trajectory = BubblePhysicsEngine.computeAimTrajectory(
            startX = state.boardWidth / 2f,
            startY = state.cannonY,
            angleRad = state.aimAngleRad,
            boardWidth = state.boardWidth,
            bubbleRadius = state.bubbleRadius,
            grid = state.grid,
            topRowParity = state.topRowParity,
            maxBounces = 2
        )
        return state.copy(aimTrajectory = trajectory)
    }

    fun toggleSound() {
        viewModelScope.launch {
            repository.setSoundEnabled(!settings.value.soundEnabled)
        }
    }

    fun toggleHaptics() {
        viewModelScope.launch {
            repository.setHapticsEnabled(!settings.value.hapticsEnabled)
        }
    }

    fun toggleColorblindSymbols() {
        viewModelScope.launch {
            repository.setColorblindSymbols(!settings.value.colorblindSymbols)
        }
    }

    class Factory(
        private val repository: GameRepository,
        private val soundManager: SoundEffectsManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository, soundManager) as T
        }
    }
}
