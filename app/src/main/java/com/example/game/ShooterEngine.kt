package com.example.game

import com.example.audio.SoundEffect
import kotlin.random.Random

class ShooterEngine : BrickGameEngine {
    override val type: GameType = GameType.SPACE_SHOOTER

    private val rng = Random(System.currentTimeMillis())
    private val aliens = Array(LCD_HEIGHT) { BooleanArray(LCD_WIDTH) }
    private val missiles = mutableListOf<Pair<Int, Int>>()

    private var cannonX = 4
    private var score = 0
    private var hits = 0
    private var level = 1
    private var speed = 1
    private var isGameOver = false

    private var fireCooldownMs = 0L
    private var missileAccumMs = 0L
    private var marchAccumMs = 0L

    override fun start(level: Int, speed: Int, variant: Int): GameSnapshot {
        this.level = level.coerceIn(1, 10)
        this.speed = speed.coerceIn(1, 10)
        cannonX = 4
        score = 0
        hits = 0
        isGameOver = false
        fireCooldownMs = 0L
        missileAccumMs = 0L
        marchAccumMs = 0L
        missiles.clear()

        for (y in 0 until LCD_HEIGHT) for (x in 0 until LCD_WIDTH) aliens[y][x] = false
        val startRows = (2 + this.level / 3).coerceIn(2, 5)
        for (y in 0 until startRows) {
            seedAlienRow(y)
        }
        return render()
    }

    private fun seedAlienRow(y: Int) {
        val count = rng.nextInt(4, 9)
        val cols = (0 until LCD_WIDTH).shuffled(rng).take(count)
        for (x in cols) aliens[y][x] = true
    }

    override fun handleInput(input: GameInput): EngineStep {
        if (isGameOver) return EngineStep(render())
        return when (input) {
            GameInput.LEFT -> {
                if (cannonX > 0) {
                    cannonX--
                    EngineStep(render(), SoundEffect.TICK)
                } else EngineStep(render())
            }
            GameInput.RIGHT -> {
                if (cannonX < LCD_WIDTH - 1) {
                    cannonX++
                    EngineStep(render(), SoundEffect.TICK)
                } else EngineStep(render())
            }
            GameInput.ROTATE, GameInput.UP, GameInput.DROP -> {
                if (fireCooldownMs == 0L) {
                    fireCooldownMs = 110L
                    missiles.add(cannonX to 17)
                    EngineStep(render(), SoundEffect.SHOOT)
                } else EngineStep(render())
            }
            GameInput.DOWN -> EngineStep(render())
        }
    }

    override fun tick(dtMs: Long): EngineStep {
        if (isGameOver) return EngineStep(render())
        if (fireCooldownMs > 0L) fireCooldownMs = (fireCooldownMs - dtMs).coerceAtLeast(0L)

        var sound: SoundEffect? = null
        missileAccumMs += dtMs
        if (missileAccumMs >= 58L) {
            missileAccumMs -= 58L
            val nextMissiles = mutableListOf<Pair<Int, Int>>()
            for ((mx, my) in missiles) {
                val ny = my - 1
                if (ny < 0) continue
                if (aliens[ny][mx]) {
                    aliens[ny][mx] = false
                    hits++
                    score += 25 * speed
                    sound = SoundEffect.HIT
                    if (hits % 20 == 0 && speed < 10) speed++
                } else {
                    nextMissiles.add(mx to ny)
                }
            }
            missiles.clear()
            missiles.addAll(nextMissiles)
        }

        marchAccumMs += dtMs
        val marchInterval = (1800L - (speed - 1) * 145L).coerceAtLeast(360L)
        if (marchAccumMs >= marchInterval) {
            marchAccumMs -= marchInterval
            for (y in LCD_HEIGHT - 1 downTo 1) {
                aliens[y] = aliens[y - 1].copyOf()
            }
            aliens[0] = BooleanArray(LCD_WIDTH)
            seedAlienRow(0)
            // Check breach against cannon line (row 18)
            if (aliens[18].any { it } || aliens[19].any { it }) {
                isGameOver = true
                sound = SoundEffect.GAME_OVER
            }
        }

        return EngineStep(render(), sound)
    }

    private fun render(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        for (y in 0 until LCD_HEIGHT) {
            for (x in 0 until LCD_WIDTH) {
                if (aliens[y][x]) grid.setPx(x, y, 1)
            }
        }
        missiles.forEach { (mx, my) -> grid.setPx(mx, my, 2) }

        // Iconic cannon turret at bottom
        grid.setPx(cannonX, 18, 1)
        grid.setPx(cannonX, 19, 1)
        if (cannonX - 1 >= 0) grid.setPx(cannonX - 1, 19, 1)
        if (cannonX + 1 < LCD_WIDTH) grid.setPx(cannonX + 1, 19, 1)

        val next = IntArray(NEXT_SIZE * NEXT_SIZE)
        next.setNextPx(1, 1, 1)
        next.setNextPx(2, 1, 1)
        next.setNextPx(0, 2, 1)
        next.setNextPx(3, 2, 1)

        return GameSnapshot(
            grid = grid,
            nextGrid = next,
            score = score,
            metricValue = hits,
            level = level,
            speed = speed,
            lives = 1,
            isGameOver = isGameOver,
        )
    }
}
