package com.example.game

import com.example.audio.SoundEffect
import kotlin.random.Random

internal enum class Dir(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0),
}

private data class Tank(
    var x: Int,
    var y: Int,
    var dir: Dir,
    val isPlayer: Boolean,
    var moveCooldownMs: Long = 0L,
    var fireCooldownMs: Long = 0L,
)

private data class Bullet(
    var x: Int,
    var y: Int,
    val dir: Dir,
    val fromPlayer: Boolean,
)

class TankEngine : BrickGameEngine {
    override val type: GameType = GameType.TANK_BATTLE

    private val rng = Random(System.currentTimeMillis())
    private val walls = Array(LCD_HEIGHT) { BooleanArray(LCD_WIDTH) }
    private lateinit var player: Tank
    private val enemies = mutableListOf<Tank>()
    private val bullets = mutableListOf<Bullet>()

    private var score = 0
    private var kills = 0
    private var lives = 3
    private var level = 1
    private var speed = 1
    private var isGameOver = false

    private var bulletAccumMs = 0L
    private var enemyAccumMs = 0L
    private var spawnAccumMs = 0L
    private var playerFireCdMs = 0L
    private var hitFlashMs = 0L

    override fun start(level: Int, speed: Int, variant: Int): GameSnapshot {
        this.level = level.coerceIn(1, 10)
        this.speed = speed.coerceIn(1, 10)
        score = 0
        kills = 0
        lives = 3
        isGameOver = false
        bulletAccumMs = 0L
        enemyAccumMs = 0L
        spawnAccumMs = 600L
        playerFireCdMs = 0L
        hitFlashMs = 0L
        enemies.clear()
        bullets.clear()

        for (y in 0 until LCD_HEIGHT) for (x in 0 until LCD_WIDTH) walls[y][x] = false
        // Seed destructible brick cover blocks based on level
        val wallClusters = 2 + (this.level % 4)
        for (c in 0 until wallClusters) {
            val wx = 1 + (c * 3) % (LCD_WIDTH - 2)
            val wy = 5 + (c * 4) % 9
            if (wy in 5..14) {
                walls[wy][wx] = true
                if (wx + 1 < LCD_WIDTH) walls[wy][wx + 1] = true
            }
        }

        player = Tank(x = 4, y = LCD_HEIGHT - 2, dir = Dir.UP, isPlayer = true)
        spawnEnemy(1)
        spawnEnemy(LCD_WIDTH - 2)
        return render()
    }

    override fun handleInput(input: GameInput): EngineStep {
        if (isGameOver) return EngineStep(render())
        return when (input) {
            GameInput.UP -> movePlayer(Dir.UP)
            GameInput.DOWN -> movePlayer(Dir.DOWN)
            GameInput.LEFT -> movePlayer(Dir.LEFT)
            GameInput.RIGHT -> movePlayer(Dir.RIGHT)
            GameInput.ROTATE, GameInput.DROP -> firePlayer()
        }
    }

    private fun movePlayer(dir: Dir): EngineStep {
        if (player.dir != dir) {
            player.dir = dir
            return EngineStep(render(), SoundEffect.TICK)
        }
        val nx = (player.x + dir.dx).coerceIn(1, LCD_WIDTH - 2)
        val ny = (player.y + dir.dy).coerceIn(1, LCD_HEIGHT - 2)
        if (!collidesTank(nx, ny, ignorePlayer = true)) {
            player.x = nx
            player.y = ny
            return EngineStep(render(), SoundEffect.TICK)
        }
        return EngineStep(render())
    }

    private fun firePlayer(): EngineStep {
        if (playerFireCdMs > 0L) return EngineStep(render())
        playerFireCdMs = 170L
        val bx = player.x + player.dir.dx
        val by = player.y + player.dir.dy
        bullets.add(Bullet(bx, by, player.dir, fromPlayer = true))
        return EngineStep(render(), SoundEffect.SHOOT)
    }

    override fun tick(dtMs: Long): EngineStep {
        if (isGameOver) return EngineStep(render())
        if (playerFireCdMs > 0L) playerFireCdMs = (playerFireCdMs - dtMs).coerceAtLeast(0L)
        if (hitFlashMs > 0L) hitFlashMs = (hitFlashMs - dtMs).coerceAtLeast(0L)

        var sound: SoundEffect? = null
        bulletAccumMs += dtMs
        val bulletInterval = (75L - speed * 3L).coerceAtLeast(35L)
        if (bulletAccumMs >= bulletInterval) {
            bulletAccumMs -= bulletInterval
            val snd = updateBullets()
            if (snd != null) sound = snd
        }

        enemyAccumMs += dtMs
        val enemyInterval = (560L - speed * 38L).coerceAtLeast(160L)
        if (enemyAccumMs >= enemyInterval) {
            enemyAccumMs -= enemyInterval
            updateEnemies()
        }

        spawnAccumMs += dtMs
        val maxEnemies = (3 + level / 3).coerceAtMost(5)
        if (spawnAccumMs >= 3200L && enemies.size < maxEnemies) {
            spawnAccumMs = 0L
            spawnEnemy(if (rng.nextBoolean()) 1 else LCD_WIDTH - 2)
        }

        return EngineStep(render(), sound)
    }

    private fun updateBullets(): SoundEffect? {
        var eventSound: SoundEffect? = null
        val toRemove = mutableSetOf<Bullet>()
        for (b in bullets) {
            b.x += b.dir.dx
            b.y += b.dir.dy
            if (b.x !in 0 until LCD_WIDTH || b.y !in 0 until LCD_HEIGHT) {
                toRemove.add(b)
                continue
            }
            if (walls[b.y][b.x]) {
                walls[b.y][b.x] = false
                toRemove.add(b)
                if (b.fromPlayer) score += 10
                eventSound = SoundEffect.HIT
                continue
            }
            if (b.fromPlayer) {
                val hitEnemy = enemies.firstOrNull {
                    kotlin.math.abs(it.x - b.x) <= 1 && kotlin.math.abs(it.y - b.y) <= 1
                }
                if (hitEnemy != null) {
                    enemies.remove(hitEnemy)
                    toRemove.add(b)
                    kills++
                    score += 100 * speed
                    eventSound = SoundEffect.EXPLOSION
                    if (kills % 6 == 0 && speed < 10) speed++
                }
            } else {
                if (kotlin.math.abs(player.x - b.x) <= 1 && kotlin.math.abs(player.y - b.y) <= 1) {
                    toRemove.add(b)
                    lives--
                    hitFlashMs = 350L
                    if (lives <= 0) {
                        isGameOver = true
                        eventSound = SoundEffect.GAME_OVER
                    } else {
                        player.x = 4
                        player.y = LCD_HEIGHT - 2
                        player.dir = Dir.UP
                        eventSound = SoundEffect.EXPLOSION
                    }
                }
            }
        }
        bullets.removeAll(toRemove)
        return eventSound
    }

    private fun updateEnemies() {
        for (enemy in enemies) {
            if (rng.nextInt(4) == 0) {
                enemy.dir = Dir.entries[rng.nextInt(Dir.entries.size)]
            } else if (rng.nextInt(3) == 0) {
                // Slight bias toward player
                enemy.dir = when {
                    kotlin.math.abs(player.x - enemy.x) > kotlin.math.abs(player.y - enemy.y) ->
                        if (player.x > enemy.x) Dir.RIGHT else Dir.LEFT
                    else -> if (player.y > enemy.y) Dir.DOWN else Dir.UP
                }
            }
            val nx = (enemy.x + enemy.dir.dx).coerceIn(1, LCD_WIDTH - 2)
            val ny = (enemy.y + enemy.dir.dy).coerceIn(1, LCD_HEIGHT - 2)
            if (!collidesTank(nx, ny, ignoreTank = enemy)) {
                enemy.x = nx
                enemy.y = ny
            }
            if (rng.nextInt(4) == 0 && bullets.count { !it.fromPlayer } < 4) {
                bullets.add(Bullet(enemy.x + enemy.dir.dx, enemy.y + enemy.dir.dy, enemy.dir, fromPlayer = false))
            }
        }
    }

    private fun spawnEnemy(x: Int) {
        if (!collidesTank(x, 1)) {
            enemies.add(Tank(x = x, y = 1, dir = Dir.DOWN, isPlayer = false))
        }
    }

    private fun collidesTank(cx: Int, cy: Int, ignorePlayer: Boolean = false, ignoreTank: Tank? = null): Boolean {
        for (dy in -1..1) {
            for (dx in -1..1) {
                val tx = cx + dx
                val ty = cy + dy
                if (tx in 0 until LCD_WIDTH && ty in 0 until LCD_HEIGHT && walls[ty][tx]) {
                    if (dx == 0 && dy == 0) return true
                }
            }
        }
        if (!ignorePlayer && kotlin.math.abs(player.x - cx) <= 1 && kotlin.math.abs(player.y - cy) <= 1) {
            return true
        }
        return enemies.any { it !== ignoreTank && kotlin.math.abs(it.x - cx) <= 1 && kotlin.math.abs(it.y - cy) <= 1 }
    }

    private fun drawTank(grid: IntArray, tank: Tank, pxVal: Int) {
        // Classic 3x3 cross/hull + turret barrel in facing direction
        grid.setPx(tank.x, tank.y, pxVal)
        when (tank.dir) {
            Dir.UP -> {
                grid.setPx(tank.x, tank.y - 1, pxVal)
                grid.setPx(tank.x - 1, tank.y, pxVal)
                grid.setPx(tank.x + 1, tank.y, pxVal)
                grid.setPx(tank.x - 1, tank.y + 1, pxVal)
                grid.setPx(tank.x + 1, tank.y + 1, pxVal)
            }
            Dir.DOWN -> {
                grid.setPx(tank.x, tank.y + 1, pxVal)
                grid.setPx(tank.x - 1, tank.y, pxVal)
                grid.setPx(tank.x + 1, tank.y, pxVal)
                grid.setPx(tank.x - 1, tank.y - 1, pxVal)
                grid.setPx(tank.x + 1, tank.y - 1, pxVal)
            }
            Dir.LEFT -> {
                grid.setPx(tank.x - 1, tank.y, pxVal)
                grid.setPx(tank.x, tank.y - 1, pxVal)
                grid.setPx(tank.x, tank.y + 1, pxVal)
                grid.setPx(tank.x + 1, tank.y - 1, pxVal)
                grid.setPx(tank.x + 1, tank.y + 1, pxVal)
            }
            Dir.RIGHT -> {
                grid.setPx(tank.x + 1, tank.y, pxVal)
                grid.setPx(tank.x, tank.y - 1, pxVal)
                grid.setPx(tank.x, tank.y + 1, pxVal)
                grid.setPx(tank.x - 1, tank.y - 1, pxVal)
                grid.setPx(tank.x - 1, tank.y + 1, pxVal)
            }
        }
    }

    private fun render(): GameSnapshot {
        val grid = IntArray(LCD_WIDTH * LCD_HEIGHT)
        for (y in 0 until LCD_HEIGHT) {
            for (x in 0 until LCD_WIDTH) {
                if (walls[y][x]) grid.setPx(x, y, 2)
            }
        }
        enemies.forEach { drawTank(grid, it, 1) }
        val playerPx = if (hitFlashMs > 0L && (hitFlashMs / 60L) % 2L == 0L) 2 else 1
        drawTank(grid, player, playerPx)
        bullets.forEach { grid.setPx(it.x, it.y, 1) }

        return GameSnapshot(
            grid = grid,
            nextGrid = drawLivesInNextGrid(lives),
            score = score,
            metricValue = kills,
            level = level,
            speed = speed,
            lives = lives,
            isGameOver = isGameOver,
        )
    }
}
