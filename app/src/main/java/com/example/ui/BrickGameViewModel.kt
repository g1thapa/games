package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroSoundEngine
import com.example.audio.SoundEffect
import com.example.data.BrickDatabase
import com.example.data.BrickRepository
import com.example.data.ConsolePrefs
import com.example.data.ScoreRecord
import com.example.game.BrickGameEngine
import com.example.game.GameInput
import com.example.game.GamePreviewArt
import com.example.game.GameSnapshot
import com.example.game.GameType
import com.example.game.createEngine
import com.example.ui.console.ConsoleMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ConsoleUiState(
    val prefs: ConsolePrefs = ConsolePrefs(),
    val selectedGame: GameType = GameType.BRICK_CLASSIC,
    val mode: ConsoleMode = ConsoleMode.BOOT_TEST,
    val snapshot: GameSnapshot = GameSnapshot(),
    val blinkOn: Boolean = true,
    val bestScoresByGame: Map<String, Int> = emptyMap(),
    val topScores: List<ScoreRecord> = emptyList(),
)

private data class LiveConsoleState(
    val selectedGame: GameType = GameType.BRICK_CLASSIC,
    val mode: ConsoleMode = ConsoleMode.BOOT_TEST,
    val snapshot: GameSnapshot = GamePreviewArt.allSegmentsOn(),
    val blinkOn: Boolean = true,
)

class BrickGameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrickRepository(BrickDatabase.getInstance(application).brickDao())
    private val soundEngine = RetroSoundEngine()

    private val liveState = MutableStateFlow(LiveConsoleState())
    private var currentPrefs = ConsolePrefs()
    private var engine: BrickGameEngine = createEngine(GameType.BRICK_CLASSIC)
    private var gameLoopJob: Job? = null
    private var menuAnimJob: Job? = null
    private var bootJob: Job? = null
    private var scoreSavedForRound = false

    val uiState: StateFlow<ConsoleUiState> = combine(
        repository.prefs,
        repository.bestScoresByGame,
        repository.topScores,
        liveState,
    ) { prefs, bestMap, topList, live ->
        currentPrefs = prefs
        soundEngine.enabled = prefs.soundEnabled
        ConsoleUiState(
            prefs = prefs,
            selectedGame = live.selectedGame,
            mode = live.mode,
            snapshot = live.snapshot,
            blinkOn = live.blinkOn,
            bestScoresByGame = bestMap,
            topScores = topList,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ConsoleUiState(),
    )

    init {
        viewModelScope.launch {
            val saved = repository.prefs.first()
            currentPrefs = saved
            soundEngine.enabled = saved.soundEnabled
            val game = GameType.fromCode(saved.selectedGameCode)
            liveState.value = liveState.value.copy(selectedGame = game)
            engine = createEngine(game)
            runBootSequence(game)
        }
    }

    private fun runBootSequence(game: GameType) {
        stopLoops()
        liveState.value = LiveConsoleState(
            selectedGame = game,
            mode = ConsoleMode.BOOT_TEST,
            snapshot = GamePreviewArt.allSegmentsOn(),
            blinkOn = true,
        )
        soundEngine.play(SoundEffect.BOOT)
        bootJob = viewModelScope.launch {
            delay(460L)
            enterMenu(game)
        }
    }

    private fun enterMenu(game: GameType) {
        stopLoops()
        liveState.value = LiveConsoleState(
            selectedGame = game,
            mode = ConsoleMode.MENU,
            snapshot = GamePreviewArt.frameFor(game, 0).copy(
                level = currentPrefs.selectedLevel,
                speed = currentPrefs.selectedSpeed,
            ),
            blinkOn = true,
        )
        menuAnimJob = viewModelScope.launch {
            var frame = 0
            while (true) {
                delay(280L)
                frame++
                val s = liveState.value
                if (s.mode == ConsoleMode.MENU) {
                    liveState.value = s.copy(
                        snapshot = GamePreviewArt.frameFor(s.selectedGame, frame).copy(
                            level = currentPrefs.selectedLevel,
                            speed = currentPrefs.selectedSpeed,
                        ),
                        blinkOn = (frame % 2 == 0),
                    )
                } else if (s.mode == ConsoleMode.PAUSED || s.mode == ConsoleMode.GAME_OVER) {
                    liveState.value = s.copy(blinkOn = !s.blinkOn)
                }
            }
        }
    }

    fun onPowerPressed() {
        val current = liveState.value
        if (current.mode == ConsoleMode.OFF) {
            runBootSequence(current.selectedGame)
        } else {
            stopLoops()
            soundEngine.play(SoundEffect.POWER_OFF)
            liveState.value = current.copy(
                mode = ConsoleMode.OFF,
                snapshot = GameSnapshot(),
            )
        }
    }

    fun onStartPausePressed() {
        val current = liveState.value
        when (current.mode) {
            ConsoleMode.OFF -> runBootSequence(current.selectedGame)
            ConsoleMode.BOOT_TEST -> enterMenu(current.selectedGame)
            ConsoleMode.MENU, ConsoleMode.GAME_OVER -> {
                startGame(
                    current.selectedGame,
                    currentPrefs.selectedLevel,
                    currentPrefs.selectedSpeed,
                    currentPrefs.selectedVariant,
                )
            }
            ConsoleMode.PLAYING -> {
                gameLoopJob?.cancel()
                soundEngine.play(SoundEffect.PAUSE)
                liveState.value = current.copy(mode = ConsoleMode.PAUSED, blinkOn = true)
                startBlinkLoop()
            }
            ConsoleMode.PAUSED -> {
                menuAnimJob?.cancel()
                soundEngine.play(SoundEffect.TICK)
                liveState.value = current.copy(mode = ConsoleMode.PLAYING, blinkOn = true)
                startGameLoop()
            }
        }
    }

    fun onResetPressed() {
        val current = liveState.value
        if (current.mode == ConsoleMode.OFF) return
        soundEngine.play(SoundEffect.TICK)
        enterMenu(current.selectedGame)
    }

    fun onToggleSound() {
        val next = !currentPrefs.soundEnabled
        setSoundEnabled(next)
        if (next) soundEngine.play(SoundEffect.TICK)
    }

    fun selectAndStart(game: GameType, level: Int, speed: Int, variant: Int) {
        val updated = currentPrefs.copy(
            selectedGameCode = game.code,
            selectedLevel = level.coerceIn(1, 10),
            selectedSpeed = speed.coerceIn(1, 10),
            selectedVariant = variant.coerceIn(1, 99),
        )
        persistPrefs(updated)
        startGame(game, updated.selectedLevel, updated.selectedSpeed, updated.selectedVariant)
    }

    private fun startGame(game: GameType, level: Int, speed: Int, variant: Int) {
        stopLoops()
        engine = createEngine(game)
        scoreSavedForRound = false
        val startSnap = engine.start(level, speed, variant)
        liveState.value = LiveConsoleState(
            selectedGame = game,
            mode = ConsoleMode.PLAYING,
            snapshot = startSnap,
            blinkOn = true,
        )
        soundEngine.play(SoundEffect.START)
        startGameLoop()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastMs = System.currentTimeMillis()
            while (true) {
                delay(32L)
                val now = System.currentTimeMillis()
                val dt = (now - lastMs).coerceIn(1L, 120L)
                lastMs = now

                val step = engine.tick(dt)
                step.sound?.let { soundEngine.play(it) }

                val current = liveState.value
                if (step.snapshot.isGameOver) {
                    handleGameOver(current.selectedGame, step.snapshot)
                    break
                } else {
                    liveState.value = current.copy(snapshot = step.snapshot)
                }
            }
        }
    }

    private fun startBlinkLoop() {
        menuAnimJob?.cancel()
        menuAnimJob = viewModelScope.launch {
            while (true) {
                delay(420L)
                val s = liveState.value
                if (s.mode == ConsoleMode.PAUSED || s.mode == ConsoleMode.GAME_OVER) {
                    liveState.value = s.copy(blinkOn = !s.blinkOn)
                } else break
            }
        }
    }

    fun onInput(input: GameInput) {
        val current = liveState.value
        when (current.mode) {
            ConsoleMode.OFF, ConsoleMode.BOOT_TEST -> return
            ConsoleMode.MENU -> handleMenuInput(input, current.selectedGame)
            ConsoleMode.GAME_OVER -> {
                if (input == GameInput.ROTATE || input == GameInput.DROP) {
                    startGame(
                        current.selectedGame,
                        currentPrefs.selectedLevel,
                        currentPrefs.selectedSpeed,
                        currentPrefs.selectedVariant,
                    )
                } else if (input == GameInput.LEFT || input == GameInput.RIGHT) {
                    handleMenuInput(input, current.selectedGame)
                }
            }
            ConsoleMode.PAUSED -> {
                if (input == GameInput.ROTATE) {
                    onStartPausePressed()
                }
            }
            ConsoleMode.PLAYING -> {
                val step = engine.handleInput(input)
                step.sound?.let { soundEngine.play(it) }
                if (step.snapshot.isGameOver) {
                    handleGameOver(current.selectedGame, step.snapshot)
                } else {
                    liveState.value = current.copy(snapshot = step.snapshot)
                }
            }
        }
    }

    private fun handleMenuInput(input: GameInput, currentGame: GameType) {
        val games = GameType.entries
        val idx = games.indexOf(currentGame)
        when (input) {
            GameInput.RIGHT -> {
                val next = games[(idx + 1) % games.size]
                soundEngine.play(SoundEffect.TICK)
                persistPrefs(currentPrefs.copy(selectedGameCode = next.code))
                liveState.value = liveState.value.copy(
                    selectedGame = next,
                    mode = ConsoleMode.MENU,
                    snapshot = GamePreviewArt.frameFor(next, 0).copy(
                        level = currentPrefs.selectedLevel,
                        speed = currentPrefs.selectedSpeed,
                    ),
                )
            }
            GameInput.LEFT -> {
                val prev = games[(idx - 1 + games.size) % games.size]
                soundEngine.play(SoundEffect.TICK)
                persistPrefs(currentPrefs.copy(selectedGameCode = prev.code))
                liveState.value = liveState.value.copy(
                    selectedGame = prev,
                    mode = ConsoleMode.MENU,
                    snapshot = GamePreviewArt.frameFor(prev, 0).copy(
                        level = currentPrefs.selectedLevel,
                        speed = currentPrefs.selectedSpeed,
                    ),
                )
            }
            GameInput.UP -> {
                val nextLvl = (currentPrefs.selectedLevel % 10) + 1
                soundEngine.play(SoundEffect.TICK)
                persistPrefs(currentPrefs.copy(selectedLevel = nextLvl))
                liveState.value = liveState.value.copy(
                    snapshot = liveState.value.snapshot.copy(level = nextLvl),
                )
            }
            GameInput.DOWN -> {
                val nextSpd = (currentPrefs.selectedSpeed % 10) + 1
                soundEngine.play(SoundEffect.TICK)
                persistPrefs(currentPrefs.copy(selectedSpeed = nextSpd))
                liveState.value = liveState.value.copy(
                    snapshot = liveState.value.snapshot.copy(speed = nextSpd),
                )
            }
            GameInput.ROTATE, GameInput.DROP -> {
                startGame(
                    currentGame,
                    currentPrefs.selectedLevel,
                    currentPrefs.selectedSpeed,
                    currentPrefs.selectedVariant,
                )
            }
        }
    }

    private fun handleGameOver(game: GameType, finalSnapshot: GameSnapshot) {
        gameLoopJob?.cancel()
        liveState.value = liveState.value.copy(
            mode = ConsoleMode.GAME_OVER,
            snapshot = finalSnapshot,
            blinkOn = true,
        )
        soundEngine.play(SoundEffect.GAME_OVER)
        if (!scoreSavedForRound && finalSnapshot.score > 0) {
            scoreSavedForRound = true
            viewModelScope.launch {
                repository.recordScore(
                    ScoreRecord(
                        gameCode = game.code,
                        gameTitle = game.title,
                        score = finalSnapshot.score,
                        level = finalSnapshot.level,
                        speed = finalSnapshot.speed,
                        metricValue = finalSnapshot.metricValue,
                        metricLabel = game.metricLabel,
                    )
                )
            }
        }
        startBlinkLoop()
    }

    fun updateShellColor(id: String) = persistPrefs(currentPrefs.copy(shellColorId = id))
    fun updateLcdTheme(id: String) = persistPrefs(currentPrefs.copy(lcdThemeId = id))
    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        persistPrefs(currentPrefs.copy(soundEnabled = enabled))
    }
    fun setHapticsEnabled(enabled: Boolean) = persistPrefs(currentPrefs.copy(hapticsEnabled = enabled))
    fun setGhostGridEnabled(enabled: Boolean) = persistPrefs(currentPrefs.copy(ghostGridEnabled = enabled))
    fun setBacklightEnabled(enabled: Boolean) = persistPrefs(currentPrefs.copy(backlightEnabled = enabled))

    fun clearAllScores() {
        viewModelScope.launch { repository.clearAllScores() }
    }

    private fun persistPrefs(updated: ConsolePrefs) {
        currentPrefs = updated
        viewModelScope.launch { repository.savePrefs(updated) }
    }

    private fun stopLoops() {
        bootJob?.cancel()
        gameLoopJob?.cancel()
        menuAnimJob?.cancel()
    }

    override fun onCleared() {
        stopLoops()
        soundEngine.release()
        super.onCleared()
    }
}
