package com.example.game

import com.example.audio.SoundEffect
import kotlin.random.Random

class SnakeEngine : BrickGameEngine {
    override val type: GameType = GameType.PIXEL_SNAKE

    private val rng = Random(System.currentTimeMillis())
    private val body = ArrayDeque<Pair<Int, Int>>()
    private val obstacles = mutableSetOf<Pair<Int, Int>>()
    private var dir = Dir.RIGHT
    private var pendingDir = Dir.RIGHT
    private var apple = 5 to 10
    private var wrapWalls = true

    private var score = 0
    private var applesEaten = 0
    private var level = 1
    private var speed = 1
    private var baseSpeed = 1
    private var isGameOver = false

    private var stepAccumMs = 0L
    private var blinkMs = 0L
    private var boostMs = 0L

    override fun start(level: Int, speed: Int, variant: Int): GameSnapshot {
        this.level = level.coerceIn(1, 10)
        this.baseSpeed = speed.coerceIn(1, 10)
        this.speed = this.baseSpeed
        this.wrapWalls = (variant % 2 == 1)
        score = 0
        applesEaten = 0
        isGameOver = false
        stepAccumMs = 0L
        boostMs = 0L
        dir = Dir.RIGHT
        pendingDir = Dir.RIGHT

        body.clear()
        body.addLast(5 to 10)
        body.addLast(4 to 10)
        body.addLast(3 to 10)

        obstacles.clear()
        if (this.level >= 3) {
            for (x in 2..7) {
                obstacles.add(x to 5)
                obstacles.add(x to 14)
            }
        }
        if (this.level >= 6) {
            for (y in 8..11) {
                obstacles.add(2 to y)
                obstacles.add(7 to y)
            }
        }

        spawnApple()
        return render()
    }

    override fun handleInput(input: GameInput): EngineStep {
        if (isGameOver) return EngineStep(render())
        val requested = when (input) {
            GameInput.UP -> Dir.UP
            GameInput.DOWN -> Dir.DOWN
            GameInput.LEFT -> Dir.LEFT
            GameInput.RIGHT -> Dir.RIGHT
            GameInput.ROTATE, GameInput.DROP -> {
                boostMs = 240L
                return EngineStep(render(), SoundEffect.SOFT_DROP)
            }
        }
        val opposite = (dir.dx + requested.dx == 0 && dir.dy + requested.dy == 0)
        if (!opposite) {
            pendingDir = requested
            return EngineStep(render(), SoundEffect.TICK)
        }
        return EngineStep(render())
    }

    override fun tick(dtMs: Long): EngineStep {
        if (isGameOver) return EngineStep(render())
        blinkMs += dtMs
        if (boostMs > 0L) boostMs = (boostMs - dtMs).coerceAtLeast(0L)

        stepAccumMs += dtMs
        val baseInterval = (310L - (speed - 1) * 24L).coerceAtLeast(85L)
        val interval = if (boostMs > 0L) (baseInterval * 0.55).toLong().coerceAtLeast(58L) else baseInterval
        if (stepAccumMs < interval) return EngineStep(render())
        stepAccumMs -= interval

        dir = pendingDir
        val head = body.first()
        var nx = head.first + dir.dx
        var ny = head.second + dir.dy

        if (wrapWalls) {
            nx = (nx + LCD_WIDTH) % LCD_WIDTH
            ny = (ny + LCD_HEIGHT) % LCD_HEIGHT
        } else if (nx !in 0 until LCD_WIDTH || ny !in 0 until LCD_HEIGHT) {
            isGameOver = true
            return EngineStep(render(), SoundEffect.GAME_OVER)
        }

        val nextHead = nx to ny
        val isEating = nextHead == apple
        val hitSelf = body.anyIndexed { idx, part -> part == nextHead && (isEating || idx < body.size - 1) }
        if (hitSelf || nextHead in obstacles) {
            isGameOver = true
            return EngineStep(render(), SoundEffect.GAME_OVER)
        }

        body.addFirst(nextHead)
        if (isEating) {
            applesEaten++
            score += 50 * speed
            speed = maxOf(speed, (baseSpeed + applesEaten / 5).coerceIn(1, 10))
            spawnApple()
            return EngineStep(render(), SoundEffect.POINT)
        } else {
            body.removeLast()
        }
        return EngineStep(render())
    }

    private fun spawnApple() {
        val occupied = body.toSet() + obstacles
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (y in 0 until LCD_HEIGHT) {
            for (x in 0 until LCD_WIDTH) {
                val p = x to y
                if (p !in occupied) candidates.add(p)
            }
        }
        if (candidates.isNotEmpty()) {
            apple = candidates[rng.nextInt(candidates.size)]
        }
    }

    private fun render(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        obstacles.forEach { (x, y) -> grid.setPx(x, y, 2) }
        body.forEach { (x, y) -> grid.setPx(x, y, 1) }
        val appleBlink = (blinkMs / 170L) % 2L == 0L
        grid.setPx(apple.first, apple.second, if (appleBlink) 1 else 2)

        val next = IntArray(NEXT_SIZE * NEXT_SIZE)
        // Show tiny apple icon inside NEXT matrix
        next.setNextPx(1, 1, 1)
        next.setNextPx(2, 1, 1)
        next.setNextPx(1, 2, 1)
        next.setNextPx(2, 2, 1)
        next.setNextPx(2, 0, 2)

        return GameSnapshot(
            grid = grid,
            nextGrid = next,
            score = score,
            metricValue = applesEaten,
            level = level,
            speed = speed,
            lives = 1,
            isGameOver = isGameOver,
        )
    }

    private inline fun <T> Collection<T>.anyIndexed(predicate: (Int, T) -> Boolean): Boolean {
        var i = 0
        for (item in this) {
            if (predicate(i++, item)) return true
        }
        return false
    }
}
