package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AudioTranscriptionViewModel
import com.example.ai.VoiceGameAction
import com.example.ai.configureAppCheck
import com.example.data.BubblePopDatabase
import com.example.data.GamePreferences
import com.example.data.GameRepository
import com.example.game.AppDestination
import com.example.game.GameViewModel
import com.example.game.SoundEffectsManager
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.ScoresBottomSheet
import com.example.ui.screens.VoiceTranscribeSheet
import com.example.ui.theme.BubblePopTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: GameRepository
    private val soundManager = SoundEffectsManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        val db = BubblePopDatabase.getInstance(applicationContext)
        val prefs = GamePreferences(applicationContext)
        repository = GameRepository(
            levelDao = db.levelProgressDao(),
            scoreDao = db.scoreRecordDao(),
            preferences = prefs
        )

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            BubblePopTheme {
                val context = LocalContext.current
                val gameViewModel: GameViewModel = viewModel(
                    factory = remember { GameViewModel.Factory(repository, soundManager) }
                )
                val transcriptionViewModel: AudioTranscriptionViewModel = viewModel(
                    factory = remember { AudioTranscriptionViewModel.Factory(context) }
                )
                BubblePopApp(
                    viewModel = gameViewModel,
                    transcriptionViewModel = transcriptionViewModel
                )
            }
        }
    }
}

@Composable
private fun BubblePopApp(
    viewModel: GameViewModel,
    transcriptionViewModel: AudioTranscriptionViewModel
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val levelProgressMap by viewModel.levelProgressMap.collectAsStateWithLifecycle()
    val topScores by viewModel.topScores.collectAsStateWithLifecycle()
    val bestEndlessScore by viewModel.bestEndlessScore.collectAsStateWithLifecycle()
    val overallBestScore by viewModel.overallBestScore.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val transcribeState by transcriptionViewModel.uiState.collectAsStateWithLifecycle()

    var showScoresSheet by rememberSaveable { mutableStateOf(false) }
    var showVoiceSheet by rememberSaveable { mutableStateOf(false) }

    Crossfade(targetState = destination, label = "screen_nav") { dest ->
        when (dest) {
            AppDestination.Home -> {
                HomeScreen(
                    levelProgressMap = levelProgressMap,
                    overallBestScore = overallBestScore,
                    bestEndlessScore = bestEndlessScore,
                    settings = settings,
                    onPlayNextLevel = { levelId -> viewModel.startLevel(levelId) },
                    onPlayEndless = { viewModel.startEndless() },
                    onOpenLevelSelect = { viewModel.navigateToLevelSelect() },
                    onOpenScores = { showScoresSheet = true },
                    onOpenVoiceTranscribe = { showVoiceSheet = true },
                    onToggleSound = { viewModel.toggleSound() },
                    onToggleHaptics = { viewModel.toggleHaptics() },
                    onToggleSymbols = { viewModel.toggleColorblindSymbols() }
                )
            }

            AppDestination.LevelSelect -> {
                LevelSelectScreen(
                    levelProgressMap = levelProgressMap,
                    onSelectLevel = { levelId -> viewModel.startLevel(levelId) },
                    onBack = { viewModel.navigateHome() }
                )
            }

            is AppDestination.Playing -> {
                GamePlayScreen(
                    gameStateFlow = viewModel.gameState,
                    settings = settings,
                    hapticEvents = viewModel.hapticEvents,
                    onBoardResized = { w, h -> viewModel.updateBoardDimensions(w, h) },
                    onStepFrame = { dt -> viewModel.stepFrame(dt) },
                    onAimDrag = { x, y -> viewModel.onAimDrag(x, y) },
                    onAimRelease = { viewModel.onAimRelease() },
                    onCancelAim = { viewModel.cancelAim() },
                    onSwapBubbles = { viewModel.swapBubbles() },
                    onToggleBomb = { viewModel.toggleBombPowerUp() },
                    onToggleColorBomb = { viewModel.toggleColorBombPowerUp() },
                    onToggleRainbow = { viewModel.toggleRainbowPowerUp() },
                    onTogglePause = { viewModel.togglePause() },
                    onToggleSound = { viewModel.toggleSound() },
                    onOpenVoiceTranscribe = { showVoiceSheet = true },
                    onRestart = { viewModel.restartCurrentGame() },
                    onNextLevel = { nextId -> viewModel.startLevel(nextId) },
                    onExitHome = { viewModel.navigateHome() }
                )
            }
        }
    }

    if (showScoresSheet) {
        ScoresBottomSheet(
            topScores = topScores,
            overallBestScore = overallBestScore,
            bestEndlessScore = bestEndlessScore,
            onDismiss = { showScoresSheet = false }
        )
    }

    if (showVoiceSheet) {
        VoiceTranscribeSheet(
            uiState = transcribeState,
            onStartRecording = { transcriptionViewModel.startRecording() },
            onStopAndTranscribe = { transcriptionViewModel.stopAndTranscribe() },
            onReset = { transcriptionViewModel.reset() },
            onExecuteVoiceAction = { action ->
                when (action) {
                    VoiceGameAction.PLAY_ENDLESS -> viewModel.startEndless()
                    VoiceGameAction.ACTIVATE_BOMB -> viewModel.toggleBombPowerUp()
                    VoiceGameAction.ACTIVATE_COLOR_BOMB -> viewModel.toggleColorBombPowerUp()
                    VoiceGameAction.ACTIVATE_RAINBOW -> viewModel.toggleRainbowPowerUp()
                    VoiceGameAction.SWAP_BUBBLE -> viewModel.swapBubbles()
                }
            },
            onDismiss = { showVoiceSheet = false }
        )
    }
}
