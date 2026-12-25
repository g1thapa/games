package com.example.game

import com.example.audio.SoundEffect
import kotlin.random.Random

private data class TetrominoShape(
    val rotations: List<List<Pair<Int, Int>>>,
)

class BrickClassicEngine : BrickGameEngine {
    override val type: GameType = GameType.BRICK_CLASSIC

    private val classicShapes = listOf(
        // I
        TetrominoShape(
            listOf(
                listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1),
                listOf(2 to 0, 2 to 1, 2 to 2, 2 to 3),
            )
        ),
        // O
        TetrominoShape(
            listOf(
                listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            )
        ),
        // T
        TetrominoShape(
            listOf(
                listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1),
                listOf(1 to 0, 1 to 1, 2 to 1, 1 to 2),
                listOf(0 to 1, 1 to 1, 2 to 1, 1 to 2),
                listOf(1 to 0, 0 to 1, 1 to 1, 1 to 2),
            )
        ),
        // S
        TetrominoShape(
            listOf(
                listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1),
                listOf(1 to 0, 1 to 1, 2 to 1, 2 to 2),
            )
        ),
        // Z
        TetrominoShape(
            listOf(
                listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1),
                listOf(2 to 0, 1 to 1, 2 to 1, 1 to 2),
            )
        ),
        // J
        TetrominoShape(
            listOf(
                listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1),
                listOf(1 to 0, 2 to 0, 1 to 1, 1 to 2),
                listOf(0 to 1, 1 to 1, 2 to 1, 2 to 2),
                listOf(1 to 0, 1 to 1, 0 to 2, 1 to 2),
            )
        ),
        // L
        TetrominoShape(
            listOf(
                listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1),
                listOf(1 to 0, 1 to 1, 1 to 2, 2 to 2),
                listOf(0 to 1, 1 to 1, 2 to 1, 0 to 2),
                listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2),
            )
        ),
    )

    private val bonusShapes = listOf(
        // Tiny corner 3-block (authentic Brick Game variant)
        TetrominoShape(
            listOf(
                listOf(1 to 0, 1 to 1, 2 to 1),
                listOf(1 to 0, 2 to 0, 1 to 1),
                listOf(0 to 0, 1 to 0, 1 to 1),
                listOf(1 to 0, 0 to 1, 1 to 1),
            )
        ),
        // Classic single dot block
        TetrominoShape(
            listOf(
                listOf(1 to 1),
            )
        ),
    )

    private var activePool: List<TetrominoShape> = classicShapes
    private val board = Array(LCD_HEIGHT) { IntArray(LCD_WIDTH) }
    private val rng = Random(System.currentTimeMillis())

    private var curShapeIdx = 0
    private var curRot = 0
    private var curX = 3
    private var curY = 0
    private var nextShapeIdx = 0

    private var score = 0
    private var lines = 0
    private var level = 1
    private var speed = 1
    private var baseSpeed = 1
    private var isGameOver = false

    private var fallAccumMs = 0L
    private var clearingRows: List<Int> = emptyList()
    private var clearAnimMs = 0L
    private var clearBlinkPhase = false

    override fun start(level: Int, speed: Int, variant: Int): GameSnapshot {
        this.level = level.coerceIn(1, 10)
        this.baseSpeed = speed.coerceIn(1, 10)
        this.speed = this.baseSpeed
        this.activePool = if (variant % 2 == 0) classicShapes + bonusShapes else classicShapes
        this.score = 0
        this.lines = 0
        this.isGameOver = false
        this.fallAccumMs = 0L
        this.clearingRows = emptyList()
        this.clearAnimMs = 0L

        for (y in 0 until LCD_HEIGHT) {
            for (x in 0 until LCD_WIDTH) board[y][x] = 0
        }

        // Seed starting obstacle rows matching classic Brick Game LEVEL 2..10
        val seedRows = (this.level - 1).coerceIn(0, 9)
        for (i in 0 until seedRows) {
            val y = LCD_HEIGHT - 1 - i
            val filledCount = rng.nextInt(4, 8)
            val indices = (0 until LCD_WIDTH).shuffled(rng).take(filledCount)
            for (x in indices) {
                board[y][x] = 1
            }
        }

        nextShapeIdx = rng.nextInt(activePool.size)
        spawnPiece()
        return render()
    }

    override fun handleInput(input: GameInput): EngineStep {
        if (isGameOver || clearingRows.isNotEmpty()) {
            return EngineStep(render())
        }
        return when (input) {
            GameInput.LEFT -> {
                if (canPlace(curShapeIdx, curRot, curX - 1, curY)) {
                    curX--
                    EngineStep(render(), SoundEffect.TICK)
                } else {
                    EngineStep(render())
                }
            }
            GameInput.RIGHT -> {
                if (canPlace(curShapeIdx, curRot, curX + 1, curY)) {
                    curX++
                    EngineStep(render(), SoundEffect.TICK)
                } else {
                    EngineStep(render())
                }
            }
            GameInput.ROTATE, GameInput.UP -> {
                val shape = activePool[curShapeIdx]
                val nextRot = (curRot + 1) % shape.rotations.size
                val kicks = listOf(0, -1, 1, -2, 2)
                for (dx in kicks) {
                    if (canPlace(curShapeIdx, nextRot, curX + dx, curY)) {
                        curRot = nextRot
                        curX += dx
                        return EngineStep(render(), SoundEffect.ROTATE)
                    }
                }
                EngineStep(render())
            }
            GameInput.DOWN -> {
                if (canPlace(curShapeIdx, curRot, curX, curY + 1)) {
                    curY++
                    score += 1
                    fallAccumMs = 0L
                    EngineStep(render(), SoundEffect.SOFT_DROP)
                } else {
                    lockAndAdvance(hardDropped = false)
                }
            }
            GameInput.DROP -> {
                var dropped = 0
                while (canPlace(curShapeIdx, curRot, curX, curY + 1)) {
                    curY++
                    dropped++
                }
                score += dropped * 2
                lockAndAdvance(hardDropped = true)
            }
        }
    }

    override fun tick(dtMs: Long): EngineStep {
        if (isGameOver) return EngineStep(render())

        if (clearingRows.isNotEmpty()) {
            clearAnimMs += dtMs
            clearBlinkPhase = (clearAnimMs / 55L) % 2L == 0L
            if (clearAnimMs >= 260L) {
                finishLineClear()
                spawnPiece()
            }
            return EngineStep(render())
        }

        fallAccumMs += dtMs
        val intervalMs = (820L - (speed - 1) * 72L).coerceAtLeast(110L)
        if (fallAccumMs >= intervalMs) {
            fallAccumMs -= intervalMs
            return if (canPlace(curShapeIdx, curRot, curX, curY + 1)) {
                curY++
                EngineStep(render())
            } else {
                lockAndAdvance(hardDropped = false)
            }
        }
        return EngineStep(render())
    }

    private fun lockAndAdvance(hardDropped: Boolean): EngineStep {
        val cells = currentCells(curShapeIdx, curRot)
        for ((cx, cy) in cells) {
            val gx = curX + cx
            val gy = curY + cy
            if (gy in 0 until LCD_HEIGHT && gx in 0 until LCD_WIDTH) {
                board[gy][gx] = 1
            }
        }
        val fullRows = (0 until LCD_HEIGHT).filter { y -> board[y].all { it == 1 } }
        return if (fullRows.isNotEmpty()) {
            clearingRows = fullRows
            clearAnimMs = 0L
            clearBlinkPhase = true
            val snd = if (fullRows.size >= 4) SoundEffect.TETRIS_CLEAR else SoundEffect.LINE_CLEAR
            EngineStep(render(), snd)
        } else {
            spawnPiece()
            val snd = if (isGameOver) SoundEffect.GAME_OVER else if (hardDropped) SoundEffect.DROP else SoundEffect.SOFT_DROP
            EngineStep(render(), snd)
        }
    }

    private fun finishLineClear() {
        val count = clearingRows.size
        val remaining = (0 until LCD_HEIGHT)
            .filter { it !in clearingRows }
            .map { board[it].copyOf() }
        val clearedOffset = LCD_HEIGHT - remaining.size
        for (y in 0 until clearedOffset) {
            board[y] = IntArray(LCD_WIDTH)
        }
        for (i in remaining.indices) {
            board[clearedOffset + i] = remaining[i]
        }
        clearingRows = emptyList()
        lines += count
        val points = when (count) {
            1 -> 100
            2 -> 300
            3 -> 500
            else -> 800
        }
        score += points * speed
        val targetSpeed = (baseSpeed + lines / 10).coerceIn(1, 10)
        speed = maxOf(speed, targetSpeed)
    }

    private fun spawnPiece() {
        curShapeIdx = nextShapeIdx.coerceIn(0, activePool.lastIndex)
        nextShapeIdx = rng.nextInt(activePool.size)
        curRot = 0
        curX = 3
        curY = 0
        fallAccumMs = 0L
        if (!canPlace(curShapeIdx, curRot, curX, curY)) {
            isGameOver = true
        }
    }

    private fun currentCells(shapeIdx: Int, rot: Int): List<Pair<Int, Int>> {
        val shape = activePool[shapeIdx]
        return shape.rotations[rot % shape.rotations.size]
    }

    private fun canPlace(shapeIdx: Int, rot: Int, px: Int, py: Int): Boolean {
        for ((cx, cy) in currentCells(shapeIdx, rot)) {
            val gx = px + cx
            val gy = py + cy
            if (gx !in 0 until LCD_WIDTH || gy >= LCD_HEIGHT) return false
            if (gy >= 0 && board[gy][gx] != 0) return false
        }
        return true
    }

    private fun render(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        for (y in 0 until LCD_HEIGHT) {
            val rowIsClearing = y in clearingRows
            for (x in 0 until LCD_WIDTH) {
                if (rowIsClearing) {
                    grid.setPx(x, y, if (clearBlinkPhase) 1 else 2)
                } else if (board[y][x] != 0) {
                    grid.setPx(x, y, 1)
                }
            }
        }

        if (!isGameOver && clearingRows.isEmpty()) {
            // Draw ghost landing silhouette subtly
            var ghostY = curY
            while (canPlace(curShapeIdx, curRot, curX, ghostY + 1)) {
                ghostY++
            }
            if (ghostY != curY) {
                for ((cx, cy) in currentCells(curShapeIdx, curRot)) {
                    val gx = curX + cx
                    val gy = ghostY + cy
                    if (grid.getPx(gx, gy) == 0) {
                        grid.setPx(gx, gy, 2)
                    }
                }
            }
            // Active piece
            for ((cx, cy) in currentCells(curShapeIdx, curRot)) {
                grid.setPx(curX + cx, curY + cy, 1)
            }
        }

        val next = IntArray(NEXT_SIZE * NEXT_SIZE)
        for ((cx, cy) in activePool[nextShapeIdx.coerceIn(0, activePool.lastIndex)].rotations[0]) {
            next.setNextPx(cx, cy + 1, 1)
        }

        return GameSnapshot(
            grid = grid,
            nextGrid = next,
            score = score,
            metricValue = lines,
            level = level,
            speed = speed,
            lives = 1,
            isGameOver = isGameOver,
        )
    }
}
