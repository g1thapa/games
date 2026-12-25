package com.example.game

import com.example.audio.SoundEffect
import kotlin.math.roundToInt

class BreakerEngine : BrickGameEngine {
    override val type: GameType = GameType.BRICK_BREAKER

    private val bricks = Array(LCD_HEIGHT) { BooleanArray(LCD_WIDTH) }
    private var paddleX = 3
    private var paddleWidth = 4
    private var ballX = 4.5f
    private var ballY = 18.0f
    private var vx = 0.7f
    private var vy = -1.0f
    private var attached = true

    private var score = 0
    private var bricksBroken = 0
    private var lives = 3
    private var level = 1
    private var speed = 1
    private var isGameOver = false
    private var stepAccumMs = 0L

    override fun start(level: Int, speed: Int, variant: Int): GameSnapshot {
        this.level = level.coerceIn(1, 10)
        this.speed = speed.coerceIn(1, 10)
        paddleWidth = if (this.level <= 3) 4 else 3
        score = 0
        bricksBroken = 0
        lives = 3
        isGameOver = false
        stepAccumMs = 0L
        buildBrickWave(this.level)
        resetBall()
        return render()
    }

    private fun buildBrickWave(stage: Int) {
        for (y in 0 until LCD_HEIGHT) for (x in 0 until LCD_WIDTH) bricks[y][x] = false
        val rows = (3 + (stage % 4)).coerceIn(3, 6)
        for (y in 1..rows) {
            for (x in 0 until LCD_WIDTH) {
                val filled = when (stage % 3) {
                    0 -> (x + y) % 2 == 0
                    1 -> x in 1..8
                    else -> y == 1 || x % 2 == 0
                }
                bricks[y][x] = filled
            }
        }
    }

    private fun resetBall() {
        paddleX = (LCD_WIDTH - paddleWidth) / 2
        ballX = paddleX + paddleWidth / 2f - 0.5f
        ballY = 18f
        vx = 0.65f
        vy = -1.0f
        attached = true
    }

    override fun handleInput(input: GameInput): EngineStep {
        if (isGameOver) return EngineStep(render())
        return when (input) {
            GameInput.LEFT -> {
                if (paddleX > 0) {
                    paddleX--
                    if (attached) ballX = paddleX + paddleWidth / 2f - 0.5f
                    EngineStep(render(), SoundEffect.TICK)
                } else EngineStep(render())
            }
            GameInput.RIGHT -> {
                if (paddleX + paddleWidth < LCD_WIDTH) {
                    paddleX++
                    if (attached) ballX = paddleX + paddleWidth / 2f - 0.5f
                    EngineStep(render(), SoundEffect.TICK)
                } else EngineStep(render())
            }
            GameInput.ROTATE, GameInput.UP, GameInput.DROP -> {
                if (attached) {
                    attached = false
                    EngineStep(render(), SoundEffect.SHOOT)
                } else {
                    EngineStep(render())
                }
            }
            GameInput.DOWN -> EngineStep(render())
        }
    }

    override fun tick(dtMs: Long): EngineStep {
        if (isGameOver || attached) return EngineStep(render())

        stepAccumMs += dtMs
        val interval = (165L - (speed - 1) * 11L).coerceAtLeast(68L)
        if (stepAccumMs < interval) return EngineStep(render())
        stepAccumMs -= interval

        var sound: SoundEffect? = null
        var nextX = ballX + vx
        var nextY = ballY + vy

        if (nextX < 0f) {
            nextX = 0f
            vx = kotlin.math.abs(vx)
            sound = SoundEffect.TICK
        } else if (nextX > (LCD_WIDTH - 1).toFloat()) {
            nextX = (LCD_WIDTH - 1).toFloat()
            vx = -kotlin.math.abs(vx)
            sound = SoundEffect.TICK
        }

        if (nextY < 0f) {
            nextY = 0f
            vy = kotlin.math.abs(vy)
            sound = SoundEffect.TICK
        }

        val ix = nextX.roundToInt().coerceIn(0, LCD_WIDTH - 1)
        val iy = nextY.roundToInt().coerceIn(0, LCD_HEIGHT - 1)

        if (iy in 0 until LCD_HEIGHT && bricks[iy][ix]) {
            bricks[iy][ix] = false
            bricksBroken++
            score += 40 * speed
            vy = -vy
            sound = SoundEffect.HIT
            if (bricks.all { row -> row.none { it } }) {
                score += 300 * level
                level = (level % 10) + 1
                buildBrickWave(level)
                resetBall()
                sound = SoundEffect.TETRIS_CLEAR
                return EngineStep(render(), sound)
            }
        } else if (iy >= 19) {
            if (ix in paddleX until (paddleX + paddleWidth)) {
                val rel = (nextX - (paddleX + (paddleWidth - 1) / 2f)).coerceIn(-1.5f, 1.5f)
                vx = (rel * 0.65f).let { if (kotlin.math.abs(it) < 0.35f) if (vx >= 0f) 0.45f else -0.45f else it }
                vy = -1.0f
                nextY = 18f
                sound = SoundEffect.ROTATE
            } else {
                lives--
                if (lives <= 0) {
                    isGameOver = true
                    sound = SoundEffect.GAME_OVER
                } else {
                    resetBall()
                    sound = SoundEffect.EXPLOSION
                }
                return EngineStep(render(), sound)
            }
        }

        ballX = nextX
        ballY = nextY
        return EngineStep(render(), sound)
    }

    private fun render(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        for (y in 0 until LCD_HEIGHT) {
            for (x in 0 until LCD_WIDTH) {
                if (bricks[y][x]) grid.setPx(x, y, 1)
            }
        }
        for (dx in 0 until paddleWidth) {
            grid.setPx(paddleX + dx, 19, 1)
        }
        grid.setPx(
            ballX.roundToInt().coerceIn(0, LCD_WIDTH - 1),
            ballY.roundToInt().coerceIn(0, LCD_HEIGHT - 1),
            1,
        )

        return GameSnapshot(
            grid = grid,
            nextGrid = drawLivesInNextGrid(lives),
            score = score,
            metricValue = bricksBroken,
            level = level,
            speed = speed,
            lives = lives,
            isGameOver = isGameOver,
        )
    }
}
