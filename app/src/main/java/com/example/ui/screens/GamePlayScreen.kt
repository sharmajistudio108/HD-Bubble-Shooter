package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UserSettings
import com.example.game.BubbleColor
import com.example.game.BubblePhysicsEngine
import com.example.game.GameMode
import com.example.game.GamePlayState
import com.example.game.GameStatus
import com.example.game.HapticCue
import com.example.game.LevelConfig
import com.example.game.SpecialBubbleType
import com.example.ui.components.drawAimingTrajectory
import com.example.ui.components.drawCannonTurret
import com.example.ui.components.drawGlossyBubble
import com.example.ui.theme.CandyMagenta
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.sin
import kotlin.random.Random

private data class HudSnapshot(
    val mode: GameMode,
    val levelConfig: LevelConfig,
    val difficultyStage: Int,
    val colorCount: Int,
    val descentTimerSeconds: Float,
    val descentTimerRemaining: Float,
    val status: GameStatus,
    val score: Int,
    val shotsRemaining: Int,
    val missesUntilDrop: Int,
    val comboCount: Int,
    val maxCombo: Int,
    val bubblesPopped: Int,
    val starsEarned: Int,
    val nextColor: BubbleColor,
    val currentSpecial: SpecialBubbleType,
    val bombCharges: Int,
    val colorBombCharges: Int,
    val rainbowCharges: Int
)

@Composable
fun GamePlayScreen(
    gameStateFlow: StateFlow<GamePlayState>,
    settings: UserSettings,
    hapticEvents: SharedFlow<HapticCue>,
    onBoardResized: (Float, Float) -> Unit,
    onStepFrame: (Float) -> Unit,
    onAimDrag: (Float, Float) -> Unit,
    onAimRelease: () -> Unit,
    onCancelAim: () -> Unit,
    onSwapBubbles: () -> Unit,
    onToggleBomb: () -> Unit,
    onToggleColorBomb: () -> Unit,
    onToggleRainbow: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenVoiceTranscribe: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onExitHome: () -> Unit
) {
    val gameState = gameStateFlow.collectAsStateWithLifecycle()

    // Derived snapshot isolates HUD recompositions from 60fps Canvas draw invalidations
    val hudSnapshot by remember {
        derivedStateOf {
            val s = gameState.value
            HudSnapshot(
                mode = s.mode,
                levelConfig = s.levelConfig,
                difficultyStage = s.difficultyStage,
                colorCount = s.difficultyProfile.colorCount,
                descentTimerSeconds = s.difficultyProfile.descentTimerSeconds,
                descentTimerRemaining = s.descentTimerRemaining,
                status = s.status,
                score = s.score,
                shotsRemaining = s.shotsRemaining,
                missesUntilDrop = s.missesUntilDrop,
                comboCount = s.comboCount,
                maxCombo = s.maxCombo,
                bubblesPopped = s.bubblesPopped,
                starsEarned = s.starsEarned,
                nextColor = s.nextColor,
                currentSpecial = s.currentSpecial,
                bombCharges = s.bombCharges,
                colorBombCharges = s.colorBombCharges,
                rainbowCharges = s.rainbowCharges
            )
        }
    }

    BackHandler {
        when (hudSnapshot.status) {
            GameStatus.PLAYING -> onTogglePause()
            GameStatus.PAUSED -> onTogglePause()
            else -> onExitHome()
        }
    }

    val haptic = LocalHapticFeedback.current
    LaunchedEffect(hapticEvents, settings.hapticsEnabled) {
        hapticEvents.collect { cue ->
            if (!settings.hapticsEnabled) return@collect
            when (cue) {
                HapticCue.BOUNCE, HapticCue.POP ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                HapticCue.BOMB, HapticCue.WIN ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    onStepFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_arcade_nebula),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidNavy.copy(alpha = 0.72f))
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopGameHud(
                hud = hudSnapshot,
                soundEnabled = settings.soundEnabled,
                onPause = onTogglePause,
                onToggleSound = onToggleSound,
                onOpenVoiceTranscribe = onOpenVoiceTranscribe,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // Isolated Draw-Phase Playfield Canvas (zero parent recompositions during physics!)
            GameBoardCanvas(
                gameState = gameState,
                colorblindSymbols = settings.colorblindSymbols,
                onBoardResized = onBoardResized,
                onAimDrag = onAimDrag,
                onAimRelease = onAimRelease,
                onCancelAim = onCancelAim,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(VoidNavy.copy(alpha = 0.45f))
            )

            BottomLauncherDock(
                hud = hudSnapshot,
                showSymbols = settings.colorblindSymbols,
                onSwap = onSwapBubbles,
                onToggleBomb = onToggleBomb,
                onToggleColorBomb = onToggleColorBomb,
                onToggleRainbow = onToggleRainbow,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        AnimatedVisibility(
            visible = hudSnapshot.status != GameStatus.PLAYING,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidNavy.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                when (hudSnapshot.status) {
                    GameStatus.PAUSED -> PauseDialogCard(
                        onResume = onTogglePause,
                        onRestart = onRestart,
                        onExitHome = onExitHome
                    )

                    GameStatus.WON -> VictoryDialogCard(
                        hud = hudSnapshot,
                        onNextLevel = { onNextLevel(hudSnapshot.levelConfig.levelId + 1) },
                        onReplay = onRestart,
                        onExitHome = onExitHome
                    )

                    GameStatus.GAME_OVER -> GameOverDialogCard(
                        hud = hudSnapshot,
                        onRetry = onRestart,
                        onExitHome = onExitHome
                    )

                    GameStatus.PLAYING -> Unit
                }
            }
        }
    }
}

@Composable
private fun GameBoardCanvas(
    gameState: State<GamePlayState>,
    colorblindSymbols: Boolean,
    onBoardResized: (Float, Float) -> Unit,
    onAimDrag: (Float, Float) -> Unit,
    onAimRelease: () -> Unit,
    onCancelAim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .testTag("game_board_canvas")
            .onSizeChanged { size ->
                onBoardResized(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAimDrag(down.position.x, down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null) {
                            onCancelAim()
                            break
                        }
                        if (!change.pressed) {
                            onAimRelease()
                            break
                        }
                        onAimDrag(change.position.x, change.position.y)
                    }
                }
            }
    ) {
        val state = gameState.value
        val w = size.width
        val h = size.height
        val r = state.bubbleRadius
        if (r <= 0f) return@Canvas

        val shakeX = if (state.boardShake > 0f) {
            (Random.nextFloat() - 0.5f) * state.boardShake * 12f
        } else 0f
        val shakeY = if (state.boardShake > 0f) {
            (Random.nextFloat() - 0.5f) * state.boardShake * 8f
        } else 0f
        val dropY = state.boardDropOffsetY

        // Wall & ceiling neon borders
        drawLine(
            color = NeonCyan.copy(alpha = 0.35f),
            start = Offset(1f, 0f),
            end = Offset(1f, h),
            strokeWidth = 3f
        )
        drawLine(
            color = NeonCyan.copy(alpha = 0.35f),
            start = Offset(w - 1f, 0f),
            end = Offset(w - 1f, h),
            strokeWidth = 3f
        )
        drawLine(
            color = NeonCyan.copy(alpha = 0.55f),
            start = Offset(0f, 1.5f),
            end = Offset(w, 1.5f),
            strokeWidth = 3f
        )

        // Danger threshold dashed line
        val dangerY = r + BubblePhysicsEngine.DANGER_ROW * (r * BubblePhysicsEngine.SQRT_3)
        val highestDangerRow = state.grid.keys.maxOfOrNull { it.row } ?: 0
        val dangerUrgent = highestDangerRow >= BubblePhysicsEngine.DANGER_ROW - 2
        val dangerAlpha = if (dangerUrgent) {
            0.45f + 0.45f * sin(pulsePhase * 6.283f)
        } else {
            0.24f
        }
        drawLine(
            color = DangerCrimson.copy(alpha = dangerAlpha),
            start = Offset(0f, dangerY),
            end = Offset(w, dangerY),
            strokeWidth = if (dangerUrgent) 3.5f else 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
        )

        // Highlight target color across board when aiming Colour Bomber
        val colorBombTargetColor = if (
            state.currentSpecial == SpecialBubbleType.COLOR_BOMB &&
            state.status == GameStatus.PLAYING
        ) {
            state.aimTrajectory.hitCell?.let { state.grid[it]?.color }
        } else null
        val highlightStrength = 0.55f + 0.45f * sin(pulsePhase * 6.283f)

        // Draw grid bubbles
        for (cell in state.grid.values) {
            val (cx, cy) = BubblePhysicsEngine.cellToCenter(
                cell.row,
                cell.col,
                r,
                state.topRowParity
            )
            drawGlossyBubble(
                center = Offset(cx + shakeX, cy + shakeY + dropY),
                radius = r,
                bubbleColor = cell.color,
                showSymbol = colorblindSymbols,
                scale = cell.spawnScale,
                targetHighlight = if (cell.color == colorBombTargetColor) highlightStrength else 0f
            )
        }

        // Draw aiming laser & predicted landing ring
        if (state.status == GameStatus.PLAYING && state.flyingBubble == null) {
            drawAimingTrajectory(
                trajectory = state.aimTrajectory,
                bubbleRadius = r,
                bubbleColor = state.currentColor,
                special = state.currentSpecial,
                topRowParity = state.topRowParity,
                pulsePhase = pulsePhase
            )
        }

        // Draw falling detached bubbles
        for (fb in state.fallingBubbles) {
            rotate(degrees = fb.rotation, pivot = Offset(fb.x, fb.y)) {
                drawGlossyBubble(
                    center = Offset(fb.x, fb.y),
                    radius = r,
                    bubbleColor = fb.color,
                    showSymbol = colorblindSymbols,
                    alpha = fb.alpha
                )
            }
        }

        // Draw shockwave rings
        for (sw in state.shockwaves) {
            val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = sw.color.copy(alpha = 0.7f * alpha),
                radius = sw.currentRadius,
                center = Offset(sw.x, sw.y),
                style = Stroke(width = 5f * alpha + 1.5f)
            )
        }

        // Draw pop particles
        for (p in state.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.radius * (0.5f + 0.5f * alpha),
                center = Offset(p.x, p.y)
            )
        }

        // Draw cannon turret at bottom center
        val cannonOrigin = Offset(w / 2f, state.cannonY)
        drawCannonTurret(
            origin = cannonOrigin,
            angleRad = state.aimAngleRad,
            bubbleRadius = r,
            recoil = state.cannonRecoil
        )

        // Draw loaded bubble inside cannon with smooth pop-in scale
        if (state.flyingBubble == null) {
            drawGlossyBubble(
                center = cannonOrigin,
                radius = r * 0.96f,
                bubbleColor = state.currentColor,
                special = state.currentSpecial,
                showSymbol = colorblindSymbols,
                scale = state.loadedBubbleScale
            )
        }

        // Draw flying bubble & motion trail
        state.flyingBubble?.let { fb ->
            fb.trail.forEachIndexed { idx, (tx, ty) ->
                val trailFrac = (idx + 1).toFloat() / fb.trail.size.coerceAtLeast(1)
                val tColor = when (fb.special) {
                    SpecialBubbleType.BOMB -> ElectricGold
                    SpecialBubbleType.COLOR_BOMB -> CandyMagenta
                    SpecialBubbleType.RAINBOW -> Color.White
                    SpecialBubbleType.NONE -> fb.color.lightColor
                }
                drawCircle(
                    color = tColor.copy(alpha = 0.28f * trailFrac),
                    radius = r * 0.56f * trailFrac,
                    center = Offset(tx, ty)
                )
            }
            drawGlossyBubble(
                center = Offset(fb.x, fb.y),
                radius = r,
                bubbleColor = fb.color,
                special = fb.special,
                showSymbol = colorblindSymbols
            )
        }

        // Draw floating score popups
        for (pop in state.scorePopups) {
            val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
            val mainLayout = textMeasurer.measure(
                text = pop.text,
                style = TextStyle(
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = pop.color.copy(alpha = alpha)
                )
            )
            val px = (pop.x - mainLayout.size.width / 2f)
                .coerceIn(8f, (w - mainLayout.size.width - 8f).coerceAtLeast(8f))
            val py = pop.y.coerceAtLeast(8f)
            drawText(mainLayout, topLeft = Offset(px, py))

            pop.subText?.let { sub ->
                val subLayout = textMeasurer.measure(
                    text = sub,
                    style = TextStyle(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = alpha)
                    )
                )
                val sx = (pop.x - subLayout.size.width / 2f)
                    .coerceIn(8f, (w - subLayout.size.width - 8f).coerceAtLeast(8f))
                drawText(subLayout, topLeft = Offset(sx, py - subLayout.size.height - 2f))
            }
        }
    }
}

@Composable
private fun TopGameHud(
    hud: HudSnapshot,
    soundEnabled: Boolean,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenVoiceTranscribe: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pause_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_pause_game),
                    tint = TextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (hud.mode == GameMode.ENDLESS) {
                                "STAGE ${hud.difficultyStage}"
                            } else {
                                "LVL ${hud.levelConfig.levelId}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonCyan
                        )
                        Surface(
                            color = MidnightSlate,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (hud.mode == GameMode.LEVEL && hud.shotsRemaining <= 5) {
                                    DangerCrimson.copy(alpha = 0.7f)
                                } else {
                                    GlassStroke
                                }
                            )
                        ) {
                            Text(
                                text = if (hud.mode == GameMode.LEVEL) {
                                    "${hud.shotsRemaining} SHOTS"
                                } else {
                                    "${hud.colorCount}C • DROP ${hud.missesUntilDrop}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (hud.mode == GameMode.LEVEL && hud.shotsRemaining <= 5) {
                                    DangerCrimson
                                } else {
                                    TextSecondary
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (hud.comboCount >= 2) {
                        Surface(
                            color = ElectricGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ElectricGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "x${hud.comboCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "${hud.score}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                val progress = if (hud.mode == GameMode.ENDLESS) {
                    (hud.descentTimerRemaining / hud.descentTimerSeconds.coerceAtLeast(1f))
                        .coerceIn(0f, 1f)
                } else {
                    (hud.score.toFloat() / hud.levelConfig.starThreeScore.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (hud.mode == GameMode.ENDLESS && progress < 0.28f) {
                            DangerCrimson
                        } else if (hud.mode == GameMode.ENDLESS) {
                            NeonCyan
                        } else {
                            ElectricGold
                        },
                        trackColor = MidnightSlate
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (hud.mode == GameMode.ENDLESS) {
                        Text(
                            text = "${hud.descentTimerRemaining.toInt()}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (progress < 0.28f) DangerCrimson else TextSecondary
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            for (s in 1..3) {
                                Icon(
                                    imageVector = if (s <= hud.starsEarned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null,
                                    tint = if (s <= hud.starsEarned) ElectricGold else TextSecondary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = onOpenVoiceTranscribe,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("hud_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = stringResource(R.string.cd_voice_transcribe),
                    tint = CandyMagenta
                )
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("hud_sound_button")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp
                    else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = stringResource(R.string.cd_toggle_sound),
                    tint = if (soundEnabled) NeonCyan else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun BottomLauncherDock(
    hud: HudSnapshot,
    showSymbols: Boolean,
    onSwap: () -> Unit,
    onToggleBomb: () -> Unit,
    onToggleColorBomb: () -> Unit,
    onToggleRainbow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PowerUpButton(
                label = "Bomb",
                charges = hud.bombCharges,
                active = hud.currentSpecial == SpecialBubbleType.BOMB,
                accent = ElectricGold,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = stringResource(R.string.cd_bomb_powerup),
                        tint = if (hud.currentSpecial == SpecialBubbleType.BOMB) VoidNavy else ElectricGold,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = onToggleBomb,
                testTag = "powerup_bomb_button"
            )

            PowerUpButton(
                label = "Colour",
                charges = hud.colorBombCharges,
                active = hud.currentSpecial == SpecialBubbleType.COLOR_BOMB,
                accent = CandyMagenta,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.ColorLens,
                        contentDescription = stringResource(R.string.cd_color_bomb_powerup),
                        tint = if (hud.currentSpecial == SpecialBubbleType.COLOR_BOMB) VoidNavy else CandyMagenta,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = onToggleColorBomb,
                testTag = "powerup_color_bomb_button"
            )

            // Next Bubble + Tap-to-Swap Control
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MidnightSlate,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .clickable(onClick = onSwap)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("swap_bubble_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(34.dp)) {
                        drawGlossyBubble(
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension / 2f,
                            bubbleColor = hud.nextColor,
                            showSymbol = showSymbols
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = stringResource(R.string.cd_swap_bubbles),
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Swap",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            PowerUpButton(
                label = "Wild",
                charges = hud.rainbowCharges,
                active = hud.currentSpecial == SpecialBubbleType.RAINBOW,
                accent = NeonCyan,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_rainbow_powerup),
                        tint = if (hud.currentSpecial == SpecialBubbleType.RAINBOW) VoidNavy else NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = onToggleRainbow,
                testTag = "powerup_rainbow_button"
            )
        }
    }
}

@Composable
private fun PowerUpButton(
    label: String,
    charges: Int,
    active: Boolean,
    accent: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    val enabled = charges > 0 || active
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(width = 64.dp, height = 52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = when {
            active -> accent
            enabled -> MidnightSlate
            else -> MidnightSlate.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (active) 2.dp else 1.dp,
            color = if (enabled) accent.copy(alpha = 0.7f) else GlassStroke.copy(alpha = 0.2f)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                icon()
                Text(
                    text = "$label ($charges)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (active) VoidNavy else if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
private fun PauseDialogCard(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitHome: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .padding(24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = DeepIndigo),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Paused",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("resume_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidNavy)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Resume", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pause_restart_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GlassStroke)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricGold)
                Spacer(Modifier.width(8.dp))
                Text("Restart", color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onExitHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pause_home_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GlassStroke)
            ) {
                Icon(Icons.Filled.Home, contentDescription = null, tint = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Text("Main Menu", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun VictoryDialogCard(
    hud: HudSnapshot,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onExitHome: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .padding(24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = DeepIndigo),
        border = BorderStroke(1.5.dp, ElectricGold.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Level Cleared!",
                style = MaterialTheme.typography.headlineLarge,
                color = MintEmerald,
                textAlign = TextAlign.Center
            )
            Text(
                text = hud.levelConfig.title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in 1..3) {
                    Icon(
                        imageVector = if (s <= hud.starsEarned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = if (s <= hud.starsEarned) ElectricGold else TextSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${hud.score} PTS",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = ElectricGold
            )
            Text(
                text = "${hud.bubblesPopped} popped • ${hud.maxCombo}x max combo",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onNextLevel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("next_level_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidNavy)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Next Level", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReplay,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("win_replay_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassStroke)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Replay", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onExitHome,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("win_home_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassStroke)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, tint = TextSecondary)
                    Spacer(Modifier.width(6.dp))
                    Text("Home", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun GameOverDialogCard(
    hud: HudSnapshot,
    onRetry: () -> Unit,
    onExitHome: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 370.dp)
            .padding(24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = DeepIndigo),
        border = BorderStroke(1.5.dp, DangerCrimson.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Game Over",
                style = MaterialTheme.typography.headlineLarge,
                color = DangerCrimson
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hud.mode == GameMode.ENDLESS) "The bubbles crossed the danger line!"
                else if (hud.shotsRemaining <= 0) "Out of shots!" else "The bubbles crossed the danger line!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "${hud.score} PTS",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = ElectricGold
            )
            Text(
                text = "${hud.bubblesPopped} popped • ${hud.maxCombo}x max combo",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("retry_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidNavy)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Try Again", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onExitHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gameover_home_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GlassStroke)
            ) {
                Icon(Icons.Filled.Home, contentDescription = null, tint = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Text("Main Menu", color = TextSecondary)
            }
        }
    }
}
