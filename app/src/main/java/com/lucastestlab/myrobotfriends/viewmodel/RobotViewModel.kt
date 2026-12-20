package com.lucastestlab.myrobotfriends.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lucastestlab.myrobotfriends.audio.RobotSoundManager
import com.lucastestlab.myrobotfriends.model.BlockCommand
import com.lucastestlab.myrobotfriends.model.BlockCommandType
import com.lucastestlab.myrobotfriends.model.BlockRecipe
import com.lucastestlab.myrobotfriends.model.CubeColors
import com.lucastestlab.myrobotfriends.model.CubeState
import com.lucastestlab.myrobotfriends.model.GameState
import com.lucastestlab.myrobotfriends.model.GameType
import com.lucastestlab.myrobotfriends.model.RobotMood
import com.lucastestlab.myrobotfriends.model.RobotState
import com.lucastestlab.myrobotfriends.model.TabType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class RobotViewModel : ViewModel() {

    val soundManager = RobotSoundManager()

    private val _robotState = MutableStateFlow(RobotState())
    val robotState: StateFlow<RobotState> = _robotState.asStateFlow()

    private val _cubes = MutableStateFlow(
        listOf(
            CubeState(id = 1, x = 2.5f, y = 3.0f, symbol = "▶", glowColor = CubeColors.CYAN),
            CubeState(id = 2, x = 7.5f, y = 3.5f, symbol = "◆", glowColor = CubeColors.YELLOW),
            CubeState(id = 3, x = 5.0f, y = 8.0f, symbol = "■", glowColor = CubeColors.PURPLE)
        )
    )
    val cubes: StateFlow<List<CubeState>> = _cubes.asStateFlow()

    private val _currentTab = MutableStateFlow(TabType.ARENA)
    val currentTab: StateFlow<TabType> = _currentTab.asStateFlow()

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _programBlocks = MutableStateFlow<List<BlockCommand>>(
        listOf(
            BlockCommand(type = BlockCommandType.SET_MOOD, mood = RobotMood.EXCITED),
            BlockCommand(type = BlockCommandType.DRIVE_TO_CUBE, cubeId = 1),
            BlockCommand(type = BlockCommandType.GLOW_CUBE, cubeId = 1, colorHex = CubeColors.GREEN),
            BlockCommand(type = BlockCommandType.PLAY_SOUND, soundName = "squeak"),
            BlockCommand(type = BlockCommandType.VICTORY_DANCE)
        )
    )
    val programBlocks: StateFlow<List<BlockCommand>> = _programBlocks.asStateFlow()

    private val _isProgramRunning = MutableStateFlow(false)
    val isProgramRunning: StateFlow<Boolean> = _isProgramRunning.asStateFlow()

    private var programJob: Job? = null
    private var gameJob: Job? = null

    val recipes = listOf(
        BlockRecipe(
            title = "Cube Builder",
            description = "Drives to Cube 1, lifts it, stacks on Cube 2, and celebrates!",
            commands = listOf(
                BlockCommand(type = BlockCommandType.DRIVE_TO_CUBE, cubeId = 1),
                BlockCommand(type = BlockCommandType.STACK_CUBES, cubeId = 2),
                BlockCommand(type = BlockCommandType.VICTORY_DANCE)
            )
        ),
        BlockRecipe(
            title = "DIY Reflex Game",
            description = "Glows cubes in sequence and waits for reaction.",
            commands = listOf(
                BlockCommand(type = BlockCommandType.SET_MOOD, mood = RobotMood.EXCITED),
                BlockCommand(type = BlockCommandType.GLOW_CUBE, cubeId = 1, colorHex = CubeColors.RED),
                BlockCommand(type = BlockCommandType.WAIT, seconds = 1.0f),
                BlockCommand(type = BlockCommandType.GLOW_CUBE, cubeId = 2, colorHex = CubeColors.GREEN),
                BlockCommand(type = BlockCommandType.PLAY_SOUND, soundName = "happy"),
                BlockCommand(type = BlockCommandType.VICTORY_DANCE)
            )
        ),
        BlockRecipe(
            title = "Play Quick Tap",
            description = "Roko readies cubes and plays fanfare.",
            commands = listOf(
                BlockCommand(type = BlockCommandType.SET_MOOD, mood = RobotMood.PLAYFUL),
                BlockCommand(type = BlockCommandType.GLOW_CUBE, cubeId = 1, colorHex = CubeColors.CYAN),
                BlockCommand(type = BlockCommandType.GLOW_CUBE, cubeId = 2, colorHex = CubeColors.YELLOW),
                BlockCommand(type = BlockCommandType.GLOW_CUBE, cubeId = 3, colorHex = CubeColors.PURPLE),
                BlockCommand(type = BlockCommandType.PLAY_SOUND, soundName = "fanfare")
            )
        )
    )

    init {
        startMovementLoop()
        startBlinkAndAiLoop()
        startNeedsDecayLoop()
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }

    fun selectTab(tab: TabType) {
        _currentTab.value = tab
    }

    fun toggleSound() {
        val newState = !_robotState.value.soundEnabled
        soundManager.soundEnabled = newState
        _robotState.update { it.copy(soundEnabled = newState) }
    }

    fun toggleAutonomousAi() {
        _robotState.update { it.copy(autonomousAiEnabled = !it.autonomousAiEnabled) }
    }

    fun tapFloor(x: Float, y: Float) {
        val clampedX = x.coerceIn(0.5f, 9.5f)
        val clampedY = y.coerceIn(0.5f, 9.5f)
        _robotState.update {
            it.copy(
                targetX = clampedX,
                targetY = clampedY,
                statusText = "Heading to (${clampedX.toInt()}, ${clampedY.toInt()})...",
                mood = if (it.mood == RobotMood.SLEEPY) RobotMood.CURIOUS else it.mood
            )
        }
        soundManager.playBleep()
    }

    fun tapCube(cubeId: Int) {
        val cube = _cubes.value.find { it.id == cubeId } ?: return
        soundManager.playChime(440f + cubeId * 110f)

        // Glow the cube next color
        val nextColors = listOf(CubeColors.CYAN, CubeColors.YELLOW, CubeColors.PURPLE, CubeColors.GREEN, CubeColors.RED, CubeColors.OFF)
        val currentIndex = nextColors.indexOf(cube.glowColor)
        val nextColor = nextColors[(if (currentIndex == -1) 0 else currentIndex + 1) % nextColors.size]

        _cubes.update { list ->
            list.map { if (it.id == cubeId) it.copy(glowColor = nextColor) else it }
        }

        // Set robot destination to near cube
        val targetX = (cube.x - 0.7f).coerceIn(0.5f, 9.5f)
        val targetY = cube.y
        _robotState.update {
            it.copy(
                targetX = targetX,
                targetY = targetY,
                statusText = "Inspecting Cube #${cube.id} ${cube.symbol}...",
                mood = RobotMood.CURIOUS
            )
        }

        // If active game, notify game handler
        if (_gameState.value.activeGame != null) {
            tapCubeInGame(cubeId)
        }
    }

    fun petRobot() {
        _robotState.update {
            it.copy(
                play = (it.play + 15).coerceAtMost(100),
                energy = (it.energy + 5).coerceAtMost(100),
                mood = RobotMood.HAPPY,
                statusText = "Roko loves pets! ❤️",
                headTilt = 20.0f
            )
        }
        soundManager.playHappySqueak()
        viewModelScope.launch {
            delay(800)
            _robotState.update { it.copy(headTilt = 0.0f) }
        }
    }

    fun driveManual(dx: Float, dy: Float, speedMultiplier: Float = 1.0f) {
        val curr = _robotState.value
        val speed = 0.25f * speedMultiplier
        val newX = (curr.x + dx * speed).coerceIn(0.5f, 9.5f)
        val newY = (curr.y + dy * speed).coerceIn(0.5f, 9.5f)
        val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

        _robotState.update {
            it.copy(
                x = newX,
                y = newY,
                targetX = newX,
                targetY = newY,
                angle = if (dx != 0f || dy != 0f) angle else it.angle,
                isDriving = dx != 0f || dy != 0f,
                statusText = "Manual piloting via POV..."
            )
        }
        if (dx != 0f || dy != 0f) {
            soundManager.playMotorHum()
        } else {
            soundManager.stopMotorHum()
        }
    }

    fun setLiftHeight(height: Float) {
        _robotState.update { it.copy(liftHeight = height.coerceIn(0.0f, 1.0f)) }
        soundManager.playBleep()
    }

    fun liftArmDelta(delta: Float) {
        setLiftHeight(_robotState.value.liftHeight + delta)
    }

    fun grabCube() {
        val state = _robotState.value
        if (state.heldCubeId != null) {
            // Drop cube
            val dropId = state.heldCubeId
            _cubes.update { list ->
                list.map { if (it.id == dropId) it.copy(x = state.x + 0.5f, y = state.y, zIndex = 0) else it }
            }
            _robotState.update { it.copy(heldCubeId = null, liftHeight = 0.0f, statusText = "Released cube.") }
            soundManager.playBleep()
        } else {
            // Find nearest cube
            val nearest = _cubes.value.minByOrNull { hypot((it.x - state.x).toDouble(), (it.y - state.y).toDouble()) }
            if (nearest != null && hypot((nearest.x - state.x).toDouble(), (nearest.y - state.y).toDouble()) < 1.5) {
                _robotState.update {
                    it.copy(
                        heldCubeId = nearest.id,
                        liftHeight = 0.8f,
                        statusText = "Grabbed Cube #${nearest.id}!",
                        mood = RobotMood.EXCITED
                    )
                }
                soundManager.playHappySqueak()
            } else {
                _robotState.update { it.copy(statusText = "No cube nearby to grab!") }
            }
        }
    }

    fun dockRobot() {
        _robotState.update {
            it.copy(
                targetX = 8.5f,
                targetY = 0.8f,
                statusText = "Returning to Charging Dock... ⚡",
                mood = RobotMood.HAPPY
            )
        }
        soundManager.playBleep()
    }

    // --- Movement Coroutine Loop ---
    private fun startMovementLoop() {
        viewModelScope.launch {
            while (true) {
                delay(30) // ~33 fps movement update
                val state = _robotState.value
                val dx = state.targetX - state.x
                val dy = state.targetY - state.y
                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

                if (dist > 0.1f) {
                    val speed = 0.12f
                    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    val newX = state.x + (dx / dist) * speed
                    val newY = state.y + (dy / dist) * speed

                    _robotState.update {
                        it.copy(
                            x = newX,
                            y = newY,
                            angle = angle,
                            isDriving = true
                        )
                    }
                    soundManager.playMotorHum()

                    // Update held cube position
                    if (state.heldCubeId != null) {
                        val cubeId = state.heldCubeId
                        _cubes.update { list ->
                            list.map { if (it.id == cubeId) it.copy(x = newX + 0.3f, y = newY, zIndex = 1) else it }
                        }
                    }
                } else {
                    if (state.isDriving) {
                        val isAtDock = (state.targetX == 8.5f && state.targetY == 0.8f)
                        _robotState.update {
                            it.copy(
                                x = state.targetX,
                                y = state.targetY,
                                isDriving = false,
                                energy = if (isAtDock) 100 else it.energy,
                                statusText = if (isAtDock) "Docked & Charging... ⚡" else it.statusText,
                                mood = if (isAtDock) RobotMood.HAPPY else it.mood
                            )
                        }
                        soundManager.stopMotorHum()
                        if (isAtDock) {
                            soundManager.playFanfare()
                        }
                    }
                }
            }
        }
    }

    // --- Blink & Autonomous AI Loop ---
    private fun startBlinkAndAiLoop() {
        viewModelScope.launch {
            var timer = 0
            while (true) {
                delay(1000)
                timer++

                // Eye blink every 4 seconds
                if (timer % 4 == 0) {
                    _robotState.update { it.copy(isBlinking = true) }
                    delay(200)
                    _robotState.update { it.copy(isBlinking = false) }
                }

                // Autonomous AI wandering
                val state = _robotState.value
                if (state.autonomousAiEnabled &&
                    !state.isDriving &&
                    _gameState.value.activeGame == null &&
                    !_isProgramRunning.value &&
                    timer % 6 == 0
                ) {
                    val action = Random.nextInt(4)
                    when (action) {
                        0 -> { // Pick random spot to explore
                            val rx = Random.nextFloat() * 8.0f + 1.0f
                            val ry = Random.nextFloat() * 8.0f + 1.0f
                            _robotState.update {
                                it.copy(
                                    targetX = rx,
                                    targetY = ry,
                                    statusText = "Wandering around room...",
                                    mood = RobotMood.CURIOUS
                                )
                            }
                        }
                        1 -> { // Look up / head tilt
                            val tilt = if (Random.nextBoolean()) 20.0f else -10.0f
                            _robotState.update { it.copy(headTilt = tilt) }
                            delay(1200)
                            _robotState.update { it.copy(headTilt = 0.0f) }
                        }
                        2 -> { // Drive near random cube
                            val randomCube = _cubes.value.randomOrNull()
                            if (randomCube != null) {
                                _robotState.update {
                                    it.copy(
                                        targetX = (randomCube.x - 0.6f).coerceIn(0.5f, 9.5f),
                                        targetY = randomCube.y,
                                        statusText = "Approaching Cube #${randomCube.id}...",
                                        mood = RobotMood.PLAYFUL
                                    )
                                }
                            }
                        }
                        3 -> { // Squeak & happy dance
                            petRobot()
                        }
                    }
                }
            }
        }
    }

    // --- Needs Decay Loop ---
    private fun startNeedsDecayLoop() {
        viewModelScope.launch {
            while (true) {
                delay(5000) // Decay every 5s
                _robotState.update { curr ->
                    val newEnergy = (curr.energy - 1).coerceAtLeast(0)
                    val newPlay = (curr.play - 1).coerceAtLeast(0)
                    val newTune = (curr.tune - 1).coerceAtLeast(0)

                    val newMood = when {
                        newEnergy < 20 -> RobotMood.SLEEPY
                        newPlay < 30 -> RobotMood.SAD
                        newEnergy > 80 && newPlay > 80 -> RobotMood.EXCITED
                        else -> curr.mood
                    }
                    val newStatus = when {
                        newEnergy < 20 -> "Feeling tired... dock to recharge!"
                        newPlay < 30 -> "Bored... wants to play a game!"
                        else -> curr.statusText
                    }

                    curr.copy(
                        energy = newEnergy,
                        play = newPlay,
                        tune = newTune,
                        mood = newMood,
                        statusText = newStatus
                    )
                }
            }
        }
    }

    // --- Mini-Games Implementation ---
    fun startGame(gameType: GameType) {
        gameJob?.cancel()
        _gameState.value = GameState(
            activeGame = gameType,
            currentRound = 1,
            scorePlayer = 0,
            scoreRobot = 0,
            phase = "COUNTDOWN",
            message = "Get ready! Starting ${gameType.title}..."
        )
        _robotState.update { it.copy(mood = RobotMood.EXCITED, statusText = "Playing ${gameType.title}!") }
        soundManager.playFanfare()

        gameJob = viewModelScope.launch {
            delay(1500)
            runGameRound(gameType, 1)
        }
    }

    private suspend fun runGameRound(gameType: GameType, round: Int) {
        _gameState.update { it.copy(currentRound = round, phase = "PLAYING", message = "Round $round / 3 - Go!") }

        when (gameType) {
            GameType.QUICK_TAP -> {
                // Flash all cubes red first, then suddenly green
                _cubes.update { list -> list.map { it.copy(glowColor = CubeColors.RED, isFlashing = true) } }
                val randomWait = Random.nextLong(1500, 4000)
                delay(randomWait)
                _cubes.update { list -> list.map { it.copy(glowColor = CubeColors.GREEN, isFlashing = true) } }
                soundManager.playChime(880f)

                // Robot attempts to tap in 800ms to 1400ms
                val robotReactionTime = Random.nextLong(800, 1400)
                delay(robotReactionTime)
                if (_gameState.value.phase == "PLAYING") {
                    // Robot wins this round
                    soundManager.playHappySqueak()
                    _gameState.update {
                        val robotScore = it.scoreRobot + 1
                        it.copy(
                            scoreRobot = robotScore,
                            phase = "ROUND_WIN",
                            message = "Roko tapped first! (+1 Roko)"
                        )
                    }
                    _robotState.update { it.copy(mood = RobotMood.VICTORY) }
                    finishRoundOrGame(gameType, round)
                }
            }
            GameType.COLOR_PATTERN -> {
                // Robot generates 3-step color sequence
                val seq = listOf((1..3).random(), (1..3).random(), (1..3).random())
                _gameState.update { it.copy(sequence = seq, playerSequence = emptyList(), message = "Watch Roko's pattern!") }

                for (cubeId in seq) {
                    _cubes.update { list ->
                        list.map { if (it.id == cubeId) it.copy(glowColor = CubeColors.YELLOW, isFlashing = true) else it.copy(glowColor = CubeColors.OFF) }
                    }
                    soundManager.playChime(300f + cubeId * 150f)
                    delay(700)
                    _cubes.update { list -> list.map { it.copy(glowColor = CubeColors.OFF, isFlashing = false) } }
                    delay(300)
                }

                _gameState.update { it.copy(message = "Your turn! Tap the cubes in sequence.") }
            }
            GameType.COLOR_FREEZE -> {
                val targetColor = listOf(CubeColors.CYAN, CubeColors.YELLOW, CubeColors.PURPLE).random()
                _gameState.update { it.copy(targetColorHex = targetColor, message = "Tap when cube flashes target color!") }

                repeat(5) {
                    delay(600)
                    val randomColor = listOf(CubeColors.RED, CubeColors.GREEN, CubeColors.BLUE, targetColor).random()
                    _cubes.update { list -> list.map { it.copy(glowColor = randomColor) } }
                    soundManager.playBleep()
                }
            }
            GameType.KEEP_AWAY -> {
                val targetCube = _cubes.value.random()
                _gameState.update { it.copy(targetCubeId = targetCube.id, message = "Snatch Cube #${targetCube.id} before Roko gets it!") }
                _cubes.update { list -> list.map { if (it.id == targetCube.id) it.copy(glowColor = CubeColors.CYAN, isFlashing = true) else it } }

                _robotState.update {
                    it.copy(
                        targetX = targetCube.x,
                        targetY = targetCube.y,
                        statusText = "Dashing to grab Cube #${targetCube.id}!"
                    )
                }

                delay(2500)
                if (_gameState.value.phase == "PLAYING") {
                    soundManager.playHappySqueak()
                    _gameState.update {
                        it.copy(
                            scoreRobot = it.scoreRobot + 1,
                            phase = "ROUND_WIN",
                            message = "Roko grabbed the cube! (+1 Roko)"
                        )
                    }
                    _robotState.update { it.copy(mood = RobotMood.VICTORY) }
                    finishRoundOrGame(gameType, round)
                }
            }
        }
    }

    private fun tapCubeInGame(cubeId: Int) {
        val currState = _gameState.value
        if (currState.phase != "PLAYING") return

        val gameType = currState.activeGame ?: return

        when (gameType) {
            GameType.QUICK_TAP -> {
                soundManager.playChime(660f)
                _gameState.update {
                    it.copy(
                        scorePlayer = it.scorePlayer + 1,
                        phase = "ROUND_WIN",
                        message = "Awesome! You tapped first! (+1 You)"
                    )
                }
                _robotState.update { it.copy(mood = RobotMood.SAD, statusText = "Aw, Roko lost the tap!") }
                soundManager.playSadWhine()
                viewModelScope.launch { finishRoundOrGame(gameType, currState.currentRound) }
            }
            GameType.COLOR_PATTERN -> {
                val newPlayerSeq = currState.playerSequence + cubeId
                _gameState.update { it.copy(playerSequence = newPlayerSeq) }

                val index = newPlayerSeq.size - 1
                if (index < currState.sequence.size && newPlayerSeq[index] == currState.sequence[index]) {
                    soundManager.playChime(500f + cubeId * 100f)
                    if (newPlayerSeq.size == currState.sequence.size) {
                        _gameState.update {
                            it.copy(
                                scorePlayer = it.scorePlayer + 1,
                                phase = "ROUND_WIN",
                                message = "Perfect sequence matched! (+1 You)"
                            )
                        }
                        soundManager.playFanfare()
                        viewModelScope.launch { finishRoundOrGame(gameType, currState.currentRound) }
                    }
                } else {
                    soundManager.playSadWhine()
                    _gameState.update {
                        it.copy(
                            scoreRobot = it.scoreRobot + 1,
                            phase = "ROUND_WIN",
                            message = "Wrong order! (+1 Roko)"
                        )
                    }
                    viewModelScope.launch { finishRoundOrGame(gameType, currState.currentRound) }
                }
            }
            GameType.COLOR_FREEZE -> {
                val cube = _cubes.value.find { it.id == cubeId }
                if (cube?.glowColor == currState.targetColorHex) {
                    soundManager.playFanfare()
                    _gameState.update {
                        it.copy(
                            scorePlayer = it.scorePlayer + 1,
                            phase = "ROUND_WIN",
                            message = "Spot on! Right color frozen! (+1 You)"
                        )
                    }
                    viewModelScope.launch { finishRoundOrGame(gameType, currState.currentRound) }
                } else {
                    soundManager.playSadWhine()
                    _gameState.update {
                        it.copy(
                            scoreRobot = it.scoreRobot + 1,
                            phase = "ROUND_WIN",
                            message = "Missed timing! (+1 Roko)"
                        )
                    }
                    viewModelScope.launch { finishRoundOrGame(gameType, currState.currentRound) }
                }
            }
            GameType.KEEP_AWAY -> {
                if (cubeId == currState.targetCubeId) {
                    soundManager.playFanfare()
                    _gameState.update {
                        it.copy(
                            scorePlayer = it.scorePlayer + 1,
                            phase = "ROUND_WIN",
                            message = "Snatched! You beat Roko! (+1 You)"
                        )
                    }
                    _robotState.update { it.copy(mood = RobotMood.SAD, statusText = "Missed the cube!") }
                    viewModelScope.launch { finishRoundOrGame(gameType, currState.currentRound) }
                }
            }
        }
    }

    private suspend fun finishRoundOrGame(gameType: GameType, currentRound: Int) {
        _cubes.update { list -> list.map { it.copy(glowColor = CubeColors.OFF, isFlashing = false) } }
        delay(1800)

        if (currentRound < 3) {
            runGameRound(gameType, currentRound + 1)
        } else {
            val playerTotal = _gameState.value.scorePlayer
            val robotTotal = _gameState.value.scoreRobot
            val winnerMsg = when {
                playerTotal > robotTotal -> "Game Over! You won $playerTotal - $robotTotal 🎉"
                robotTotal > playerTotal -> "Game Over! Roko won $robotTotal - $playerTotal 🤖"
                else -> "Game Over! It's a Tie $playerTotal - $robotTotal 🤝"
            }
            _gameState.update { it.copy(phase = "GAME_OVER", message = winnerMsg) }
            _robotState.update {
                it.copy(
                    mood = if (playerTotal >= robotTotal) RobotMood.HAPPY else RobotMood.VICTORY,
                    play = (it.play + 20).coerceAtMost(100)
                )
            }
        }
    }

    fun quitGame() {
        gameJob?.cancel()
        _gameState.value = GameState()
        _cubes.update { list -> list.map { it.copy(glowColor = CubeColors.OFF, isFlashing = false) } }
        _robotState.update { it.copy(mood = RobotMood.HAPPY, statusText = "Exploring living room...") }
    }

    // --- Blockly Logic ---
    fun addBlock(type: BlockCommandType) {
        val newBlock = when (type) {
            BlockCommandType.SET_MOOD -> BlockCommand(type = type, mood = RobotMood.HAPPY)
            BlockCommandType.DRIVE_TO_CUBE -> BlockCommand(type = type, cubeId = 1)
            BlockCommandType.STACK_CUBES -> BlockCommand(type = type, cubeId = 2)
            BlockCommandType.PLAY_SOUND -> BlockCommand(type = type, soundName = "squeak")
            BlockCommandType.VICTORY_DANCE -> BlockCommand(type = type)
            BlockCommandType.GLOW_CUBE -> BlockCommand(type = type, cubeId = 1, colorHex = CubeColors.CYAN)
            BlockCommandType.WAIT -> BlockCommand(type = type, seconds = 1.0f)
        }
        _programBlocks.update { it + newBlock }
    }

    fun updateBlock(index: Int, updated: BlockCommand) {
        _programBlocks.update { list ->
            if (index in list.indices) {
                list.toMutableList().apply { set(index, updated) }
            } else list
        }
    }

    fun moveBlock(fromIndex: Int, toIndex: Int) {
        _programBlocks.update { list ->
            if (fromIndex in list.indices && toIndex in list.indices) {
                val mutable = list.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                mutable
            } else list
        }
    }

    fun removeBlock(index: Int) {
        _programBlocks.update { list ->
            if (index in list.indices) {
                list.toMutableList().apply { removeAt(index) }
            } else list
        }
    }

    fun duplicateBlock(index: Int) {
        _programBlocks.update { list ->
            if (index in list.indices) {
                val item = list[index]
                list.toMutableList().apply { add(index + 1, item) }
            } else list
        }
    }

    fun loadRecipe(recipe: BlockRecipe) {
        _programBlocks.value = recipe.commands
        soundManager.playBleep()
    }

    fun clearBlocks() {
        _programBlocks.value = emptyList()
    }

    fun runProgram() {
        if (_isProgramRunning.value) return
        programJob?.cancel()
        _isProgramRunning.value = true

        programJob = viewModelScope.launch {
            _robotState.update { it.copy(statusText = "Running Blockly program...") }

            for (block in _programBlocks.value) {
                if (!_isProgramRunning.value) break

                when (block.type) {
                    BlockCommandType.SET_MOOD -> {
                        _robotState.update { it.copy(mood = block.mood, statusText = "Set mood to ${block.mood.label}") }
                        soundManager.playBleep()
                        delay(600)
                    }
                    BlockCommandType.DRIVE_TO_CUBE -> {
                        val cube = _cubes.value.find { it.id == block.cubeId }
                        if (cube != null) {
                            _robotState.update {
                                it.copy(
                                    targetX = (cube.x - 0.7f).coerceIn(0.5f, 9.5f),
                                    targetY = cube.y,
                                    statusText = "Driving to Cube #${cube.id}..."
                                )
                            }
                            delay(2000)
                        }
                    }
                    BlockCommandType.STACK_CUBES -> {
                        val targetCube = _cubes.value.find { it.id == block.cubeId }
                        if (targetCube != null) {
                            _robotState.update {
                                it.copy(
                                    liftHeight = 1.0f,
                                    statusText = "Stacking cube onto #${targetCube.id}!",
                                    mood = RobotMood.EXCITED
                                )
                            }
                            soundManager.playHappySqueak()
                            delay(1200)
                            _robotState.update { it.copy(liftHeight = 0.0f) }
                        }
                    }
                    BlockCommandType.PLAY_SOUND -> {
                        when (block.soundName) {
                            "squeak", "happy" -> soundManager.playHappySqueak()
                            "sad", "whine" -> soundManager.playSadWhine()
                            "fanfare" -> soundManager.playFanfare()
                            else -> soundManager.playBleep()
                        }
                        delay(700)
                    }
                    BlockCommandType.VICTORY_DANCE -> {
                        _robotState.update { it.copy(mood = RobotMood.VICTORY, statusText = "Performing victory dance!", liftHeight = 0.8f) }
                        soundManager.playFanfare()
                        delay(800)
                        _robotState.update { it.copy(headTilt = 20.0f) }
                        delay(800)
                        _robotState.update { it.copy(headTilt = -10.0f, liftHeight = 0.0f) }
                        delay(800)
                        _robotState.update { it.copy(headTilt = 0.0f) }
                    }
                    BlockCommandType.GLOW_CUBE -> {
                        _cubes.update { list ->
                            list.map { if (it.id == block.cubeId) it.copy(glowColor = block.colorHex) else it }
                        }
                        soundManager.playChime(550f)
                        delay(600)
                    }
                    BlockCommandType.WAIT -> {
                        val waitMs = (block.seconds * 1000).toLong()
                        delay(waitMs)
                    }
                }
            }

            _isProgramRunning.value = false
            _robotState.update { it.copy(statusText = "Blockly execution complete! 🎉") }
        }
    }

    fun stopProgram() {
        programJob?.cancel()
        _isProgramRunning.value = false
        _robotState.update { it.copy(statusText = "Program stopped.") }
    }
}
