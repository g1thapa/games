package com.example.game

/**
 * Generates crisp animated attract-mode pixel art inside the 10x20 LCD matrix
 * when the console is on the classic game-selector title screen.
 */
object GamePreviewArt {
    fun frameFor(type: GameType, frame: Int): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        val next = IntArray(NEXT_SIZE * NEXT_SIZE)
        when (type) {
            GameType.BRICK_CLASSIC -> {
                // Iconic falling T-piece above a classic stack
                val fallY = (frame % 11) + 2
                grid.setPx(4, fallY, 1)
                grid.setPx(3, fallY + 1, 1)
                grid.setPx(4, fallY + 1, 1)
                grid.setPx(5, fallY + 1, 1)

                // Stack foundation
                val bottom = listOf(
                    0 to 19, 1 to 19, 2 to 19, 3 to 19, 5 to 19, 6 to 19, 7 to 19, 8 to 19, 9 to 19,
                    0 to 18, 1 to 18, 2 to 18, 6 to 18, 7 to 18, 8 to 18,
                    1 to 17, 7 to 17, 8 to 17, 9 to 17,
                    7 to 16, 8 to 16,
                )
                bottom.forEach { (x, y) -> grid.setPx(x, y, 1) }
                // Next L-piece preview
                next.setNextPx(2, 1, 1)
                next.setNextPx(0, 2, 1)
                next.setNextPx(1, 2, 1)
                next.setNextPx(2, 2, 1)
            }
            GameType.TANK_BATTLE -> {
                val shift = (frame % 4) - 1
                // Enemy tank at top
                drawMiniTank(grid, 2 + shift, 3, facingDown = true)
                drawMiniTank(grid, 7 - shift, 6, facingDown = true)
                // Player tank firing upward
                drawMiniTank(grid, 5, 16, facingDown = false)
                val by = 14 - (frame % 6)
                grid.setPx(5, by, 2)
                // Brick barricade
                for (x in 1..8) if (x != 4 && x != 5) grid.setPx(x, 11, 2)
                next.setNextPx(0, 1, 1); next.setNextPx(1, 1, 1); next.setNextPx(2, 1, 1)
                next.setNextPx(0, 2, 1); next.setNextPx(1, 2, 1); next.setNextPx(2, 2, 1)
            }
            GameType.FORMULA_RACE -> {
                val offset = frame % 4
                for (y in 0 until LCD_HEIGHT) {
                    if (((y + LCD_HEIGHT - offset) % 4) != 0) {
                        grid.setPx(0, y, 1)
                        grid.setPx(9, y, 1)
                    }
                }
                val ey = (frame * 2) % 16
                drawMiniCar(grid, 2, ey)
                drawMiniCar(grid, 5, (ey + 9) % 16)
                drawMiniCar(grid, if (frame % 8 < 4) 2 else 5, 15)
                next.setNextPx(1, 1, 1); next.setNextPx(2, 1, 1)
                next.setNextPx(1, 2, 1); next.setNextPx(2, 2, 1)
            }
            GameType.PIXEL_SNAKE -> {
                val step = frame % 12
                val trail = listOf(
                    2 to 10, 3 to 10, 4 to 10, 5 to 10, 6 to 10,
                    6 to 9, 6 to 8, 5 to 8, 4 to 8, 4 to 7, 4 to 6, 5 to 6,
                )
                for (i in 0 until 6) {
                    val p = trail[(step + i) % trail.size]
                    grid.setPx(p.first, p.second, 1)
                }
                val blink = frame % 2 == 0
                grid.setPx(7, 13, if (blink) 1 else 2)
                next.setNextPx(1, 1, 1); next.setNextPx(2, 1, 1)
                next.setNextPx(1, 2, 1); next.setNextPx(2, 2, 1)
            }
            GameType.BRICK_BREAKER -> {
                for (y in 2..4) for (x in 1..8) if ((x + y) % 2 == 0) grid.setPx(x, y, 1)
                val px = (frame % 6) + 1
                for (dx in 0..3) grid.setPx(px + dx, 18, 1)
                val bx = 2 + (frame % 6)
                val by = 16 - (frame % 9)
                grid.setPx(bx, by, 1)
                next.setNextPx(0, 1, 1); next.setNextPx(1, 1, 1); next.setNextPx(2, 1, 1)
            }
            GameType.SPACE_SHOOTER -> {
                for (y in 1..4) for (x in 1..8) if ((x + y + frame) % 3 != 0) grid.setPx(x, y, 1)
                val cx = 2 + (frame % 6)
                grid.setPx(cx, 17, 1); grid.setPx(cx, 18, 1)
                grid.setPx(cx - 1, 18, 1); grid.setPx(cx + 1, 18, 1)
                grid.setPx(cx, 14 - (frame % 7), 2)
                next.setNextPx(1, 1, 1); next.setNextPx(2, 1, 1)
                next.setNextPx(0, 2, 1); next.setNextPx(3, 2, 1)
            }
        }
        return GameSnapshot(grid = grid, nextGrid = next)
    }

    /**
     * Quick authentic LCD boot-test: illuminates all 200 segments briefly!
     */
    fun allSegmentsOn(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT) { 1 }
        val next = IntArray(NEXT_SIZE * NEXT_SIZE) { 1 }
        return GameSnapshot(grid = grid, nextGrid = next, score = 888888, level = 88, speed = 88)
    }

    private fun drawMiniTank(grid: IntArray, cx: Int, cy: Int, facingDown: Boolean) {
        grid.setPx(cx, cy, 1)
        grid.setPx(cx - 1, cy, 1)
        grid.setPx(cx + 1, cy, 1)
        if (facingDown) {
            grid.setPx(cx, cy + 1, 1)
            grid.setPx(cx - 1, cy - 1, 1)
            grid.setPx(cx + 1, cy - 1, 1)
        } else {
            grid.setPx(cx, cy - 1, 1)
            grid.setPx(cx - 1, cy + 1, 1)
            grid.setPx(cx + 1, cy + 1, 1)
        }
    }

    private fun drawMiniCar(grid: IntArray, startX: Int, topY: Int) {
        grid.setPx(startX + 1, topY, 1)
        grid.setPx(startX, topY + 1, 1)
        grid.setPx(startX + 1, topY + 1, 1)
        grid.setPx(startX + 2, topY + 1, 1)
        grid.setPx(startX + 1, topY + 2, 1)
        grid.setPx(startX, topY + 3, 1)
        grid.setPx(startX + 2, topY + 3, 1)
    }
}
