package com.example.game

import com.example.audio.SoundEffect
import kotlin.random.Random

private data class EnemyCar(
    val lane: Int,
    var y: Int,
)

class RacingEngine : BrickGameEngine {
    override val type: GameType = GameType.FORMULA_RACE

    private val rng = Random(System.currentTimeMillis())
    private val lanes = listOf(2, 5) // Iconic symmetric Brick Game 2-lane highway
    private val enemies = mutableListOf<EnemyCar>()

    private var playerLane = 0
    private var roadOffset = 0
    private var score = 0
    private var carsPassed = 0
    private var lives = 3
    private var level = 1
    private var speed = 1
    private var baseSpeed = 1
    private var boostMs = 0L
    private var crashFlashMs = 0L
    private var isGameOver = false
    private var stepAccumMs = 0L
    private var ticksSinceSpawn = 0

    override fun start(level: Int, speed: Int, variant: Int): GameSnapshot {
        this.level = level.coerceIn(1, 10)
        this.baseSpeed = speed.coerceIn(1, 10)
        this.speed = this.baseSpeed
        playerLane = 0
        roadOffset = 0
        score = 0
        carsPassed = 0
        lives = 3
        boostMs = 0L
        crashFlashMs = 0L
        isGameOver = false
        stepAccumMs = 0L
        ticksSinceSpawn = 0
        enemies.clear()
        enemies.add(EnemyCar(lane = 1, y = 2))
        return render()
    }

    override fun handleInput(input: GameInput): EngineStep {
        if (isGameOver) return EngineStep(render())
        return when (input) {
            GameInput.LEFT -> {
                if (playerLane > 0) {
                    playerLane--
                    EngineStep(render(), SoundEffect.TICK)
                } else EngineStep(render())
            }
            GameInput.RIGHT -> {
                if (playerLane < lanes.lastIndex) {
                    playerLane++
                    EngineStep(render(), SoundEffect.TICK)
                } else EngineStep(render())
            }
            GameInput.UP, GameInput.ROTATE, GameInput.DROP -> {
                boostMs = 280L
                EngineStep(render(), SoundEffect.SOFT_DROP)
            }
            GameInput.DOWN -> {
                boostMs = 0L
                EngineStep(render())
            }
        }
    }

    override fun tick(dtMs: Long): EngineStep {
        if (isGameOver) return EngineStep(render())
        if (boostMs > 0L) boostMs = (boostMs - dtMs).coerceAtLeast(0L)
        if (crashFlashMs > 0L) crashFlashMs = (crashFlashMs - dtMs).coerceAtLeast(0L)

        stepAccumMs += dtMs
        val baseInterval = (230L - (speed - 1) * 18L).coerceAtLeast(62L)
        val interval = if (boostMs > 0L) (baseInterval * 0.55).toLong().coerceAtLeast(42L) else baseInterval
        if (stepAccumMs < interval) return EngineStep(render())
        stepAccumMs -= interval

        var sound: SoundEffect? = null
        roadOffset = (roadOffset + 1) % 4
        ticksSinceSpawn++

        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val car = iter.next()
            car.y++
            if (car.y > LCD_HEIGHT + 1) {
                iter.remove()
                carsPassed++
                score += if (boostMs > 0L) 20 else 10
                sound = SoundEffect.POINT
                val targetSpeed = (baseSpeed + carsPassed / 12).coerceIn(1, 10)
                if (targetSpeed > speed) speed = targetSpeed
            }
        }

        val minGap = (10 - (level / 3)).coerceAtLeast(7)
        if (ticksSinceSpawn >= minGap) {
            ticksSinceSpawn = 0
            enemies.add(EnemyCar(lane = rng.nextInt(lanes.size), y = -3))
        }

        // Collision check (player car occupies y 15..18)
        val hit = enemies.firstOrNull { car ->
            car.lane == playerLane && car.y + 3 >= 15 && car.y <= 18
        }
        if (hit != null && crashFlashMs == 0L) {
            enemies.remove(hit)
            lives--
            crashFlashMs = 700L
            sound = if (lives <= 0) {
                isGameOver = true
                SoundEffect.GAME_OVER
            } else {
                SoundEffect.EXPLOSION
            }
        }

        return EngineStep(render(), sound)
    }

    private fun drawCar(grid: IntArray, startX: Int, topY: Int, pxVal: Int) {
        // Classic 3x4 F1 brick car
        grid.setPx(startX + 1, topY, pxVal)
        grid.setPx(startX, topY + 1, pxVal)
        grid.setPx(startX + 1, topY + 1, pxVal)
        grid.setPx(startX + 2, topY + 1, pxVal)
        grid.setPx(startX + 1, topY + 2, pxVal)
        grid.setPx(startX, topY + 3, pxVal)
        grid.setPx(startX + 2, topY + 3, pxVal)
    }

    private fun render(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        // Scrolling dashed highway walls
        for (y in 0 until LCD_HEIGHT) {
            val isDash = ((y + LCD_HEIGHT - roadOffset) % 4) != 0
            if (isDash) {
                grid.setPx(0, y, 1)
                grid.setPx(LCD_WIDTH - 1, y, 1)
            }
        }
        // Subtle road center dash
        for (y in 0 until LCD_HEIGHT) {
            if (((y + LCD_HEIGHT - roadOffset) % 6) == 0) {
                grid.setPx(4, y, 2)
            }
        }

        for (car in enemies) {
            drawCar(grid, lanes[car.lane], car.y, 1)
        }
        val playerPx = if (crashFlashMs > 0L && (crashFlashMs / 80L) % 2L == 0L) 2 else 1
        drawCar(grid, lanes[playerLane], 15, playerPx)

        return GameSnapshot(
            grid = grid,
            nextGrid = drawLivesInNextGrid(lives),
            score = score,
            metricValue = carsPassed,
            level = level,
            speed = speed,
            lives = lives,
            isGameOver = isGameOver,
        )
    }
}
