package com.example.game

import com.example.audio.SoundEffect

const val LCD_WIDTH = 10
const val LCD_HEIGHT = 20
const val NEXT_SIZE = 4

enum class GameType(
    val code: String,
    val title: String,
    val subtitle: String,
    val metricLabel: String,
    val controlsHint: String,
    val variantRangeLabel: String,
) {
    BRICK_CLASSIC(
        code = "A",
        title = "Brick Classic",
        subtitle = "Falling blocks & line clears",
        metricLabel = "LINES",
        controlsHint = "L/R Move · ROTATE Turn · DOWN Soft · DROP Hard",
        variantRangeLabel = "A01–A1666",
    ),
    TANK_BATTLE(
        code = "B",
        title = "Tank Battle",
        subtitle = "Armored grid combat",
        metricLabel = "TANKS",
        controlsHint = "D-Pad Drive & Aim · ROTATE/DROP Fire",
        variantRangeLabel = "B01–B1666",
    ),
    FORMULA_RACE(
        code = "C",
        title = "Formula Race",
        subtitle = "Dodge traffic at speed",
        metricLabel = "CARS",
        controlsHint = "L/R Switch Lane · UP/DROP Turbo Boost",
        variantRangeLabel = "C01–C1666",
    ),
    PIXEL_SNAKE(
        code = "D",
        title = "Pixel Snake",
        subtitle = "Eat apples & grow long",
        metricLabel = "APPLES",
        controlsHint = "D-Pad Steer · ROTATE/DROP Boost",
        variantRangeLabel = "D01–D1666",
    ),
    BRICK_BREAKER(
        code = "E",
        title = "Brick Breaker",
        subtitle = "Bounce ball, smash walls",
        metricLabel = "BRICKS",
        controlsHint = "L/R Paddle · ROTATE Launch Ball",
        variantRangeLabel = "E01–E1666",
    ),
    SPACE_SHOOTER(
        code = "F",
        title = "Space Shooter",
        subtitle = "Blast advancing waves",
        metricLabel = "HITS",
        controlsHint = "L/R Aim Cannon · ROTATE/DROP Fire",
        variantRangeLabel = "F01–F1669",
    );

    companion object {
        fun fromCode(code: String): GameType = entries.firstOrNull { it.code == code } ?: BRICK_CLASSIC
    }
}

enum class GameInput {
    LEFT,
    RIGHT,
    UP,
    DOWN,
    ROTATE,
    DROP,
}

/**
 * Pixel values in [grid] and [nextGrid]:
 * 0 = off (shows ghost matrix segment if enabled)
 * 1 = solid active LCD brick
 * 2 = secondary / dim / blinking LCD brick (ghost piece, bullet, apple blink)
 */
data class GameSnapshot(
    val grid: IntArray = IntArray(LCD_WIDTH * LCD_HEIGHT),
    val nextGrid: IntArray = IntArray(NEXT_SIZE * NEXT_SIZE),
    val score: Int = 0,
    val metricValue: Int = 0,
    val level: Int = 1,
    val speed: Int = 1,
    val lives: Int = 1,
    val isGameOver: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GameSnapshot) return false
        return score == other.score &&
            metricValue == other.metricValue &&
            level == other.level &&
            speed == other.speed &&
            lives == other.lives &&
            isGameOver == other.isGameOver &&
            grid.contentEquals(other.grid) &&
            nextGrid.contentEquals(other.nextGrid)
    }

    override fun hashCode(): Int {
        var result = grid.contentHashCode()
        result = 31 * result + nextGrid.contentHashCode()
        result = 31 * result + score
        result = 31 * result + metricValue
        result = 31 * result + level
        result = 31 * result + speed
        result = 31 * result + lives
        result = 31 * result + isGameOver.hashCode()
        return result
    }
}

data class EngineStep(
    val snapshot: GameSnapshot,
    val sound: SoundEffect? = null,
)

interface BrickGameEngine {
    val type: GameType
    fun start(level: Int, speed: Int, variant: Int = 1): GameSnapshot
    fun handleInput(input: GameInput): EngineStep
    fun tick(dtMs: Long): EngineStep
}

internal fun IntArray.setPx(x: Int, y: Int, value: Int = 1) {
    if (x in 0 until LCD_WIDTH && y in 0 until LCD_HEIGHT) {
        this[y * LCD_WIDTH + x] = value
    }
}

internal fun IntArray.getPx(x: Int, y: Int): Int {
    if (x !in 0 until LCD_WIDTH || y !in 0 until LCD_HEIGHT) return 0
    return this[y * LCD_WIDTH + x]
}

internal fun IntArray.setNextPx(x: Int, y: Int, value: Int = 1) {
    if (x in 0 until NEXT_SIZE && y in 0 until NEXT_SIZE) {
        this[y * NEXT_SIZE + x] = value
    }
}

internal fun drawLivesInNextGrid(lives: Int): IntArray {
    val next = IntArray(NEXT_SIZE * NEXT_SIZE)
    val capped = lives.coerceIn(0, 4)
    for (i in 0 until capped) {
        next.setNextPx(i, 1, 1)
        next.setNextPx(i, 2, 1)
    }
    return next
}

fun createEngine(type: GameType): BrickGameEngine = when (type) {
    GameType.BRICK_CLASSIC -> BrickClassicEngine()
    GameType.TANK_BATTLE -> TankEngine()
    GameType.FORMULA_RACE -> RacingEngine()
    GameType.PIXEL_SNAKE -> SnakeEngine()
    GameType.BRICK_BREAKER -> BreakerEngine()
    GameType.SPACE_SHOOTER -> ShooterEngine()
}
