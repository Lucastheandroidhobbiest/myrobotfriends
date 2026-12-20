package com.lucastestlab.myrobotfriends.model

enum class RobotMood(val label: String, val emoji: String) {
    HAPPY("Happy", "😊"),
    CURIOUS("Curious", "🧐"),
    PLAYFUL("Playful", "😜"),
    EXCITED("Excited", "⚡"),
    SLEEPY("Sleepy", "😴"),
    SAD("Sad", "🥺"),
    VICTORY("Victory", "🏆")
}

data class RobotState(
    val x: Float = 5.0f,
    val y: Float = 5.0f,
    val targetX: Float = 5.0f,
    val targetY: Float = 5.0f,
    val angle: Float = 0.0f,
    val liftHeight: Float = 0.0f, // 0.0=down, 1.0=up
    val headTilt: Float = 0.0f,   // -15 to +30 deg
    val mood: RobotMood = RobotMood.HAPPY,
    val statusText: String = "Exploring living room...",
    val energy: Int = 93,
    val play: Int = 85,
    val tune: Int = 90,
    val heldCubeId: Int? = null,
    val isDriving: Boolean = false,
    val isBlinking: Boolean = false,
    val autonomousAiEnabled: Boolean = true,
    val soundEnabled: Boolean = true
)

object CubeColors {
    const val OFF: Long = 0x00000000L
    const val RED: Long = 0xFFFF1744L
    const val GREEN: Long = 0xFF00E676L
    const val BLUE: Long = 0xFF2979FFL
    const val YELLOW: Long = 0xFFFFD600L
    const val CYAN: Long = 0xFF00E5FFL
    const val PURPLE: Long = 0xFFD500F9L
}

data class CubeState(
    val id: Int,
    val x: Float,
    val y: Float,
    val zIndex: Int = 0, // 0 for ground, 1 for stacked
    val symbol: String,  // "▶", "◆", "■"
    val glowColor: Long = CubeColors.OFF,
    val isFlashing: Boolean = false,
    val stackedOnCubeId: Int? = null
)

enum class TabType {
    ARENA, GAMES, EXPLORER, BLOCKLY
}

enum class GameType(val title: String, val description: String) {
    QUICK_TAP("Quick Tap", "Tap your cube when all 3 flash green before Roko taps his!"),
    COLOR_PATTERN("Color Pattern", "Watch Roko's musical color sequence, then repeat it by tapping cubes."),
    COLOR_FREEZE("Color Freeze", "Cubes rapidly cycle colors. Tap the target color first when it appears!"),
    KEEP_AWAY("Keep Away", "Snatch the glowing cube by tapping it before Roko drives over to grab it!")
}

data class GameState(
    val activeGame: GameType? = null,
    val currentRound: Int = 1,
    val scorePlayer: Int = 0,
    val scoreRobot: Int = 0,
    val message: String = "",
    val phase: String = "COUNTDOWN", // COUNTDOWN, PLAYING, ROUND_WIN, GAME_OVER
    val sequence: List<Int> = emptyList(),
    val playerSequence: List<Int> = emptyList(),
    val targetCubeId: Int? = null,
    val targetColorHex: Long? = null
)

enum class BlockCommandType(val displayName: String) {
    SET_MOOD("Set Mood"),
    DRIVE_TO_CUBE("Drive to Cube"),
    STACK_CUBES("Stack Cubes"),
    PLAY_SOUND("Play Sound"),
    VICTORY_DANCE("Victory Dance"),
    GLOW_CUBE("Glow Cube"),
    WAIT("Wait")
}

data class BlockCommand(
    val type: BlockCommandType,
    val mood: RobotMood = RobotMood.HAPPY,
    val cubeId: Int = 1,
    val soundName: String = "bleep",
    val colorHex: Long = CubeColors.CYAN,
    val seconds: Float = 1.0f
)

data class BlockRecipe(
    val title: String,
    val description: String,
    val commands: List<BlockCommand>
)
