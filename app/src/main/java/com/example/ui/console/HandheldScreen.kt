package com.example.ui.console

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GameInput
import com.example.game.GameType
import com.example.ui.BrickGameViewModel
import com.example.ui.ConsoleUiState
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLcdPalette
import com.example.ui.theme.LocalShellPalette
import com.example.ui.theme.ShellPalettes
import com.example.ui.theme.SilkscreenFontFamily

@Composable
fun HandheldConsoleScreen(
    viewModel: BrickGameViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val shell = LocalShellPalette.current
    val lcd = LocalLcdPalette.current
    var showMenuSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(shell.backdropStart, shell.backdropEnd),
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            // Tablet / landscape canonical layout: sculpted handheld + subtle side quick-deck
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ConsoleBody(
                    state = state,
                    onPower = viewModel::onPowerPressed,
                    onStartPause = viewModel::onStartPausePressed,
                    onToggleSound = viewModel::onToggleSound,
                    onReset = viewModel::onResetPressed,
                    onOpenMenu = { showMenuSheet = true },
                    onInput = viewModel::onInput,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxHeight(),
                )
                Spacer(modifier = Modifier.width(24.dp))
                SideQuickPanel(
                    state = state,
                    onSelectGame = { game ->
                        viewModel.selectAndStart(
                            game,
                            state.prefs.selectedLevel,
                            state.prefs.selectedSpeed,
                            state.prefs.selectedVariant,
                        )
                    },
                    onSelectColor = viewModel::updateShellColor,
                    onOpenMenu = { showMenuSheet = true },
                    modifier = Modifier.width(230.dp),
                )
            }
        } else {
            // Phone portrait: full immersive tactile handheld console
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                ConsoleBody(
                    state = state,
                    onPower = viewModel::onPowerPressed,
                    onStartPause = viewModel::onStartPausePressed,
                    onToggleSound = viewModel::onToggleSound,
                    onReset = viewModel::onResetPressed,
                    onOpenMenu = { showMenuSheet = true },
                    onInput = viewModel::onInput,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp),
                )
            }
        }
    }

    if (showMenuSheet) {
        ConsoleDrawerSheet(
            prefs = state.prefs,
            shell = shell,
            lcd = lcd,
            bestScoresByGame = state.bestScoresByGame,
            topScores = state.topScores,
            onDismiss = { showMenuSheet = false },
            onSelectGameAndPlay = { game, lvl, spd, variant ->
                viewModel.selectAndStart(game, lvl, spd, variant)
            },
            onUpdateShellColor = viewModel::updateShellColor,
            onUpdateLcdTheme = viewModel::updateLcdTheme,
            onToggleSound = viewModel::setSoundEnabled,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleGhostGrid = viewModel::setGhostGridEnabled,
            onToggleBacklight = viewModel::setBacklightEnabled,
            onClearScores = viewModel::clearAllScores,
        )
    }
}

@Composable
private fun ConsoleBody(
    state: ConsoleUiState,
    onPower: () -> Unit,
    onStartPause: () -> Unit,
    onToggleSound: () -> Unit,
    onReset: () -> Unit,
    onOpenMenu: () -> Unit,
    onInput: (GameInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shell = LocalShellPalette.current
    val lcd = LocalLcdPalette.current
    val uriHandler = LocalUriHandler.current
    val footerUrl = stringResource(R.string.console_footer_url)
    val currentHighScore = state.bestScoresByGame[state.selectedGame.code] ?: 0
    val displayHighScore = maxOf(currentHighScore, state.snapshot.score)

    // Authentic molded plastic rounded pocket console shell (matching classic yellow Daraz photo)
    Box(
        modifier = modifier
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(36.dp))
            .clip(RoundedCornerShape(36.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(shell.bodyTop, shell.bodyMain, shell.bodyShadow),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 1800f),
                )
            )
            .drawBehind {
                // Soft upper-left glossy ABS plastic highlight
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            shell.bodyHighlight.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.14f,
                    )
                )
            }
            .border(
                width = 3.dp,
                brush = Brush.verticalGradient(
                    listOf(shell.bodyHighlight.copy(alpha = 0.85f), shell.bodyShadow)
                ),
                shape = RoundedCornerShape(36.dp),
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top molded badge strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.console_brand_title),
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.6.sp,
                    color = shell.labelColor,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(shell.bezelOuter)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.console_brand_subtitle),
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 9.sp,
                        color = shell.bodyMain,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Iconic recessed LCD screen bezel takes the upper ~56% of the handheld
            LcdScreenUnit(
                snapshot = state.snapshot,
                mode = state.mode,
                gameType = state.selectedGame,
                highScore = displayHighScore,
                variant = state.prefs.selectedVariant,
                soundEnabled = state.prefs.soundEnabled,
                ghostGridEnabled = state.prefs.ghostGridEnabled,
                backlightEnabled = state.prefs.backlightEnabled,
                blinkOn = state.blinkOn,
                shell = shell,
                lcd = lcd,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.08f),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Slim utility control strip: ON/OFF, S/P, SOUND, RESET, MENU
            UtilityButtonRow(
                shell = shell,
                soundEnabled = state.prefs.soundEnabled,
                isPoweredOn = state.mode != ConsoleMode.OFF,
                hapticsEnabled = state.prefs.hapticsEnabled,
                onPower = onPower,
                onStartPause = onStartPause,
                onToggleSound = onToggleSound,
                onReset = onReset,
                onOpenMenu = onOpenMenu,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Lower chunky tactile game deck: D-Pad + Speaker + Rotate/Drop domes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.62f),
                contentAlignment = Alignment.Center,
            ) {
                HandheldControlDeck(
                    shell = shell,
                    hapticsEnabled = state.prefs.hapticsEnabled,
                    onInput = onInput,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val footerPrefix = stringResource(R.string.console_footer_prefix)
            val companyName = stringResource(R.string.console_company_name)
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = shell.labelColor.copy(alpha = 0.78f),
                        )
                    ) {
                        append("$footerPrefix ")
                    }
                    withStyle(
                        SpanStyle(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 0.6.sp,
                            color = shell.labelColor,
                            textDecoration = TextDecoration.Underline,
                        )
                    ) {
                        append(companyName)
                    }
                },
                maxLines = 1,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("footer_credit_link")
                    .clickable(role = Role.Button) {
                        runCatching { uriHandler.openUri(footerUrl) }
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SideQuickPanel(
    state: ConsoleUiState,
    onSelectGame: (GameType) -> Unit,
    onSelectColor: (String) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shell = LocalShellPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, shell.bodyMain.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "QUICK SELECT",
            fontFamily = SilkscreenFontFamily,
            fontSize = 9.sp,
            color = shell.bodyMain,
        )
        GameType.entries.forEach { game ->
            val active = game == state.selectedGame
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) shell.bodyMain else Color.White.copy(alpha = 0.06f))
                    .clickable { onSelectGame(game) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${game.code} · ${game.title}",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (active) Color(0xFF1A1600) else Color.White,
                )
                Text(
                    text = (state.bestScoresByGame[game.code] ?: 0).toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (active) Color(0xFF1A1600).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.55f),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "SHELL COLORS",
            fontFamily = SilkscreenFontFamily,
            fontSize = 8.sp,
            color = Color.White.copy(alpha = 0.65f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShellPalettes.forEach { p ->
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(p.bodyMain)
                        .border(
                            width = if (p.id == state.prefs.shellColorId) 2.dp else 1.dp,
                            color = if (p.id == state.prefs.shellColorId) Color.White else Color.Black.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(7.dp),
                        )
                        .clickable { onSelectColor(p.id) },
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(shell.primaryBtnMain)
                .clickable(onClick = onOpenMenu),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "SCORES & OPTIONS",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = shell.primaryBtnText,
            )
        }
    }
}
