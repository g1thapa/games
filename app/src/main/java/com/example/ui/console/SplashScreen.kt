package com.example.ui.console

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.LocalLcdPalette
import com.example.ui.theme.LocalShellPalette
import com.example.ui.theme.SilkscreenFontFamily
import kotlinx.coroutines.delay

@Composable
fun BrickSplashScreen(
    onFinished: () -> Unit,
) {
    val shell = LocalShellPalette.current
    val lcd = LocalLcdPalette.current
    val uriHandler = LocalUriHandler.current
    val footerUrl = stringResource(R.string.console_footer_url)

    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        delay(1300L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(shell.backdropStart, shell.backdropEnd),
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                onClick = onFinished,
            ),
    ) {
        // Center brand emblem
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Iconic mini yellow handheld bezel badge
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .shadow(elevation = 18.dp, shape = RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(shell.bodyTop, shell.bodyMain, shell.bodyShadow),
                        )
                    )
                    .border(
                        width = 2.5.dp,
                        color = shell.bodyHighlight.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(shell.bezelOuter)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.verticalGradient(listOf(lcd.screenTop, lcd.screenBottom))
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Crisp 3x3 tetromino brick mark inside the mini LCD
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cells = listOf(
                                1 to 0,
                                0 to 1, 1 to 1, 2 to 1,
                                0 to 2, 1 to 2,
                            )
                            val cols = 3
                            val rows = 3
                            val gap = 3.dp.toPx()
                            val cell = minOf(
                                (size.width - gap * (cols - 1)) / cols,
                                (size.height - gap * (rows - 1)) / rows,
                            )
                            val ox = (size.width - (cell * cols + gap * (cols - 1))) / 2f
                            val oy = (size.height - (cell * rows + gap * (rows - 1))) / 2f
                            for ((cx, cy) in cells) {
                                val lx = ox + cx * (cell + gap)
                                val ly = oy + cy * (cell + gap)
                                val stroke = (cell * 0.14f).coerceAtLeast(1.2f)
                                drawRect(
                                    color = lcd.pixelOn,
                                    topLeft = Offset(lx + stroke / 2f, ly + stroke / 2f),
                                    size = Size(cell - stroke, cell - stroke),
                                    style = Stroke(width = stroke),
                                )
                                val inner = cell * 0.25f
                                drawRect(
                                    color = lcd.pixelOn,
                                    topLeft = Offset(lx + inner, ly + inner),
                                    size = Size(cell - inner * 2f, cell - inner * 2f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "BRICK 9999",
                fontFamily = SilkscreenFontFamily,
                fontSize = 26.sp,
                letterSpacing = 2.sp,
                color = shell.bodyMain,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, shell.bodyMain.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "9999-IN-1 RETRO CONSOLE",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }

        // Bottom bold company credit lockup
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .alpha(alpha.value)
                .padding(bottom = 32.dp)
                .minimumInteractiveComponentSize()
                .testTag("splash_company_credit")
                .clickable(role = Role.Button) {
                    runCatching { uriHandler.openUri(footerUrl) }
                }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 2.dp)
                    .clip(CircleShape)
                    .background(shell.bodyMain.copy(alpha = 0.7f)),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    ) {
                        append("GAME BY  ")
                    }
                    withStyle(
                        SpanStyle(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 0.6.sp,
                            color = Color.White,
                            textDecoration = TextDecoration.Underline,
                        )
                    ) {
                        append(stringResource(R.string.console_company_name))
                    }
                },
                maxLines = 1,
            )
        }
    }
}
