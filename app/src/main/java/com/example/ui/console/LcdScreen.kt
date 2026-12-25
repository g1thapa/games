package com.example.ui.console

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameSnapshot
import com.example.game.GameType
import com.example.game.LCD_HEIGHT
import com.example.game.LCD_WIDTH
import com.example.game.NEXT_SIZE
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LcdPalette
import com.example.ui.theme.ShellPalette
import com.example.ui.theme.SilkscreenFontFamily

enum class ConsoleMode {
    OFF,
    BOOT_TEST,
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

@Composable
fun LcdScreenUnit(
    snapshot: GameSnapshot,
    mode: ConsoleMode,
    gameType: GameType,
    highScore: Int,
    variant: Int,
    soundEnabled: Boolean,
    ghostGridEnabled: Boolean,
    backlightEnabled: Boolean,
    blinkOn: Boolean,
    shell: ShellPalette,
    lcd: LcdPalette,
    modifier: Modifier = Modifier,
) {
    // Outer molded dark bezel with printed decorative brick border matching the classic yellow console
    Box(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(shell.bezelInner, shell.bezelOuter, shell.bezelOuter)
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.5f))
                ),
                shape = RoundedCornerShape(18.dp),
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        // Printed decorative brick pattern running around bezel edges
        BezelBrickFrame(
            accentColor = shell.bodyMain.copy(alpha = 0.85f),
            dimColor = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.matchParentSize(),
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bezel legend ("SUPER • 9999 IN 1")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (mode == ConsoleMode.OFF) Color(0xFF3A3A3A) else shell.accentLed),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.console_brand_super),
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = shell.bodyMain.copy(alpha = 0.92f),
                    )
                }
                Text(
                    text = "${gameType.code}-${variant.toString().padStart(2, '0')} · ${stringResource(R.string.console_brand_subtitle)}",
                    fontFamily = SilkscreenFontFamily,
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Recessed olive-sage LCD glass cavity
            val lcdGradient = when {
                mode == ConsoleMode.OFF -> Brush.verticalGradient(
                    listOf(Color(0xFF4C5242), Color(0xFF424739))
                )
                backlightEnabled -> Brush.verticalGradient(
                    listOf(lcd.backlightGlow.copy(alpha = 0.92f), lcd.screenTop, lcd.screenBottom)
                )
                else -> Brush.verticalGradient(
                    listOf(lcd.screenTop, lcd.screenBottom)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(lcdGradient)
                    .border(
                        width = 2.5.dp,
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(7.dp),
                    ),
            ) {
                // Inner screen reflection & glass depth
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sheen = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.48f, 0f)
                        lineTo(size.width * 0.14f, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(sheen, color = Color.White.copy(alpha = if (backlightEnabled) 0.12f else 0.08f))
                    // Subtle top/left inner shadow from molded bezel
                    drawRect(
                        color = Color.Black.copy(alpha = 0.12f),
                        topLeft = Offset.Zero,
                        size = Size(size.width, 6f),
                    )
                    drawRect(
                        color = Color.Black.copy(alpha = 0.09f),
                        topLeft = Offset.Zero,
                        size = Size(5f, size.height),
                    )
                }

                if (mode != ConsoleMode.OFF) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left: Iconic 10x20 Dot-Matrix LCD Playfield
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(LCD_WIDTH.toFloat() / LCD_HEIGHT.toFloat())
                                .border(
                                    width = 1.5.dp,
                                    color = lcd.inkText.copy(alpha = 0.85f),
                                )
                                .padding(2.dp),
                        ) {
                            LcdBrickMatrixCanvas(
                                grid = snapshot.grid,
                                cols = LCD_WIDTH,
                                rows = LCD_HEIGHT,
                                lcd = lcd,
                                showGhost = ghostGridEnabled,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Thin divider rule matching physical LCD mask
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(lcd.inkText.copy(alpha = 0.25f)),
                        )
                        Spacer(modifier = Modifier.width(7.dp))

                        // Right: Authentic LCD Instrument Panel
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End,
                        ) {
                            // HI-SCORE
                            LcdReadoutBlock(
                                label = stringResource(R.string.lcd_hi_score),
                                value = if (mode == ConsoleMode.BOOT_TEST) "888888" else highScore.coerceAtMost(999999).toString().padStart(6, '0'),
                                lcd = lcd,
                            )

                            // SCORE
                            LcdReadoutBlock(
                                label = stringResource(R.string.lcd_score),
                                value = snapshot.score.coerceAtMost(999999).toString().padStart(6, '0'),
                                lcd = lcd,
                            )

                            // NEXT / LIVES 4x4 matrix
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End,
                            ) {
                                Text(
                                    text = if (gameType == GameType.BRICK_CLASSIC || mode == ConsoleMode.MENU) {
                                        stringResource(R.string.lcd_next)
                                    } else {
                                        "LIVES"
                                    },
                                    fontFamily = SilkscreenFontFamily,
                                    fontSize = 8.sp,
                                    color = lcd.inkText,
                                    letterSpacing = 0.4.sp,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .border(1.dp, lcd.inkText.copy(alpha = 0.45f))
                                        .padding(2.dp),
                                ) {
                                    LcdBrickMatrixCanvas(
                                        grid = snapshot.nextGrid,
                                        cols = NEXT_SIZE,
                                        rows = NEXT_SIZE,
                                        lcd = lcd,
                                        showGhost = ghostGridEnabled,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            // SPEED & LEVEL
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = stringResource(R.string.lcd_speed),
                                        fontFamily = SilkscreenFontFamily,
                                        fontSize = 7.sp,
                                        color = lcd.inkText.copy(alpha = 0.85f),
                                    )
                                    Text(
                                        text = snapshot.speed.toString().padStart(2, '0'),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = lcd.inkText,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = stringResource(R.string.lcd_level),
                                        fontFamily = SilkscreenFontFamily,
                                        fontSize = 7.sp,
                                        color = lcd.inkText.copy(alpha = 0.85f),
                                    )
                                    Text(
                                        text = snapshot.level.toString().padStart(2, '0'),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = lcd.inkText,
                                    )
                                }
                            }

                            // Mode label / metric
                            val statusText = when (mode) {
                                ConsoleMode.MENU -> "${gameType.code} · ${gameType.title.split(" ").first().uppercase()}"
                                ConsoleMode.PAUSED -> stringResource(R.string.lcd_paused)
                                ConsoleMode.GAME_OVER -> stringResource(R.string.lcd_game_over)
                                else -> "${gameType.metricLabel} ${snapshot.metricValue.toString().padStart(2, '0')}"
                            }
                            val statusVisible = when (mode) {
                                ConsoleMode.PAUSED, ConsoleMode.GAME_OVER -> blinkOn
                                else -> true
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (mode == ConsoleMode.GAME_OVER && blinkOn) {
                                            lcd.inkText
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = RoundedCornerShape(2.dp),
                                    )
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Text(
                                    text = statusText,
                                    fontFamily = SilkscreenFontFamily,
                                    fontSize = 8.sp,
                                    color = if (mode == ConsoleMode.GAME_OVER && blinkOn) {
                                        lcd.screenTop
                                    } else {
                                        lcd.inkText
                                    },
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    modifier = Modifier.alpha(if (statusVisible) 1f else 0.16f),
                                )
                            }

                            // Tiny bottom LCD icons (Speaker + Pause)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = lcd.inkText.copy(
                                        alpha = if (mode == ConsoleMode.PAUSED || mode == ConsoleMode.BOOT_TEST) 0.95f else 0.16f
                                    ),
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (soundEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = null,
                                    tint = lcd.inkText.copy(alpha = if (soundEnabled) 0.92f else 0.24f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                } else {
                    // Powered off LCD still faintly shows brand silhouette
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "OFF",
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 14.sp,
                            color = Color.Black.copy(alpha = 0.22f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Bottom bezel printed title
            Text(
                text = if (mode == ConsoleMode.MENU) {
                    "◄ ► GAME  ▲ LVL  ▼ SPD  ● START"
                } else {
                    gameType.controlsHint
                },
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.7.sp,
                color = shell.bodyMain.copy(alpha = 0.80f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LcdReadoutBlock(
    label: String,
    value: String,
    lcd: LcdPalette,
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            fontFamily = SilkscreenFontFamily,
            fontSize = 7.5.sp,
            color = lcd.inkText.copy(alpha = 0.85f),
            letterSpacing = 0.3.sp,
        )
        Box(contentAlignment = Alignment.CenterEnd) {
            // Faint ghost 888888 segments behind actual digits for real LCD authenticity
            Text(
                text = "888888",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.6.sp,
                color = lcd.pixelGhost.copy(alpha = 0.26f),
                maxLines = 1,
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.6.sp,
                color = lcd.inkText,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LcdBrickMatrixCanvas(
    grid: IntArray,
    cols: Int,
    rows: Int,
    lcd: LcdPalette,
    showGhost: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val gap = (size.minDimension / (maxOf(cols, rows) * 6f)).coerceIn(1f, 3.5f)
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val cell = minOf(cellW, cellH)
        val offsetX = (size.width - (cell * cols + gap * (cols - 1))) / 2f
        val offsetY = (size.height - (cell * rows + gap * (rows - 1))) / 2f

        for (y in 0 until rows) {
            for (x in 0 until cols) {
                val px = grid.getOrElse(y * cols + x) { 0 }
                val left = offsetX + x * (cell + gap)
                val top = offsetY + y * (cell + gap)
                when (px) {
                    1 -> drawLcdBrick(left, top, cell, lcd.pixelOn, alpha = 1f)
                    2 -> drawLcdBrick(left, top, cell, lcd.pixelSecondary, alpha = 0.85f)
                    else -> if (showGhost) {
                        drawLcdBrick(left, top, cell, lcd.pixelGhost, alpha = 0.22f)
                    }
                }
            }
        }
    }
}

/**
 * Draws the signature Brick Game hollow-frame LCD square pixel:
 * crisp outer bordered frame + centered filled core square.
 */
private fun DrawScope.drawLcdBrick(
    left: Float,
    top: Float,
    sizePx: Float,
    color: Color,
    alpha: Float,
) {
    val c = color.copy(alpha = alpha)
    val strokeW = (sizePx * 0.14f).coerceAtLeast(1f)
    val inset = strokeW * 0.5f
    drawRect(
        color = c,
        topLeft = Offset(left + inset, top + inset),
        size = Size(sizePx - strokeW, sizePx - strokeW),
        style = Stroke(width = strokeW),
    )
    val coreMargin = sizePx * 0.24f
    val coreSize = (sizePx - coreMargin * 2f).coerceAtLeast(1f)
    drawRect(
        color = c,
        topLeft = Offset(left + coreMargin, top + coreMargin),
        size = Size(coreSize, coreSize),
    )
}

@Composable
private fun BezelBrickFrame(
    accentColor: Color,
    dimColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val brickSize = 6.dp.toPx()
        val gap = 2.dp.toPx()
        val step = brickSize + gap
        // Draw tiny decorative brick blocks along the left & right bezel sides just like the yellow Daraz handheld
        val rows = ((size.height - 40.dp.toPx()) / step).toInt().coerceAtLeast(0)
        val topStart = 20.dp.toPx()
        for (i in 0 until rows) {
            if (i % 5 == 2) continue // subtle grouped clusters like the printed bezel art
            val y = topStart + i * step
            val col = if (i % 2 == 0) accentColor.copy(alpha = 0.45f) else dimColor
            // Left bezel edge dot
            drawRoundRect(
                color = col,
                topLeft = Offset(0f, y),
                size = Size(brickSize * 0.7f, brickSize * 0.7f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
            // Right bezel edge dot
            drawRoundRect(
                color = col,
                topLeft = Offset(size.width - brickSize * 0.7f, y),
                size = Size(brickSize * 0.7f, brickSize * 0.7f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}
