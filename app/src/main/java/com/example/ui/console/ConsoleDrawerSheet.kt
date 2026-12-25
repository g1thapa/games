package com.example.ui.console

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConsolePrefs
import com.example.data.ScoreRecord
import com.example.game.GamePreviewArt
import com.example.game.GameType
import com.example.game.LCD_HEIGHT
import com.example.game.LCD_WIDTH
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LcdPalette
import com.example.ui.theme.LcdPalettes
import com.example.ui.theme.ShellPalette
import com.example.ui.theme.ShellPalettes
import com.example.ui.theme.SilkscreenFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleDrawerSheet(
    prefs: ConsolePrefs,
    shell: ShellPalette,
    lcd: LcdPalette,
    bestScoresByGame: Map<String, Int>,
    topScores: List<ScoreRecord>,
    onDismiss: () -> Unit,
    onSelectGameAndPlay: (GameType, Int, Int, Int) -> Unit,
    onUpdateShellColor: (String) -> Unit,
    onUpdateLcdTheme: (String) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleGhostGrid: (Boolean) -> Unit,
    onToggleBacklight: (Boolean) -> Unit,
    onClearScores: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var showClearConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1C19),
        contentColor = Color(0xFFF3F0E4),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "9999-IN-1 CONSOLE",
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 14.sp,
                        color = shell.bodyMain,
                    )
                    Text(
                        text = "Games, shell colors & high scores",
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-tab selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF262924))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SheetTabButton(
                    label = stringResource(R.string.tab_games),
                    icon = Icons.Default.SportsEsports,
                    selected = selectedTab == 0,
                    accent = shell.bodyMain,
                    testTag = "sheet_tab_games",
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                )
                SheetTabButton(
                    label = stringResource(R.string.tab_style),
                    icon = Icons.Default.Palette,
                    selected = selectedTab == 1,
                    accent = shell.bodyMain,
                    testTag = "sheet_tab_colors",
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                )
                SheetTabButton(
                    label = stringResource(R.string.tab_scores),
                    icon = Icons.Default.EmojiEvents,
                    selected = selectedTab == 2,
                    accent = shell.bodyMain,
                    testTag = "sheet_tab_scores",
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> GamesTabContent(
                    prefs = prefs,
                    shell = shell,
                    lcd = lcd,
                    bestScoresByGame = bestScoresByGame,
                    onPlay = { game, lvl, spd, variant ->
                        onSelectGameAndPlay(game, lvl, spd, variant)
                        onDismiss()
                    },
                )
                1 -> StyleTabContent(
                    prefs = prefs,
                    shell = shell,
                    onSelectShell = onUpdateShellColor,
                    onSelectLcd = onUpdateLcdTheme,
                    onToggleSound = onToggleSound,
                    onToggleHaptics = onToggleHaptics,
                    onToggleGhost = onToggleGhostGrid,
                    onToggleBacklight = onToggleBacklight,
                )
                else -> ScoresTabContent(
                    shell = shell,
                    bestScoresByGame = bestScoresByGame,
                    topScores = topScores,
                    onRequestClear = { showClearConfirm = true },
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color(0xFF232621),
            title = {
                Text(
                    text = "Clear High Scores?",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            },
            text = {
                Text(
                    text = "This resets all saved Brick 9999 records on this device.",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearScores()
                        showClearConfirm = false
                    },
                ) {
                    Text("CLEAR", color = shell.primaryBtnTop, fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("CANCEL", color = Color.White.copy(alpha = 0.8f), fontFamily = ChakraPetchFontFamily)
                }
            },
        )
    }
}

@Composable
private fun SheetTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) accent else Color.Transparent
    val fg = if (selected) Color(0xFF1A1600) else Color.White.copy(alpha = 0.72f)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun GamesTabContent(
    prefs: ConsolePrefs,
    shell: ShellPalette,
    lcd: LcdPalette,
    bestScoresByGame: Map<String, Int>,
    onPlay: (GameType, Int, Int, Int) -> Unit,
) {
    var level by remember(prefs.selectedLevel) { mutableIntStateOf(prefs.selectedLevel.coerceIn(1, 10)) }
    var speed by remember(prefs.selectedSpeed) { mutableIntStateOf(prefs.selectedSpeed.coerceIn(1, 10)) }
    var variant by remember(prefs.selectedVariant) { mutableIntStateOf(prefs.selectedVariant.coerceIn(1, 99)) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Quick Level / Speed / Variant steppers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF242722))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactStepper("LVL", level, 1, 10, shell.bodyMain) { level = it }
            CompactStepper("SPD", speed, 1, 10, shell.bodyMain) { speed = it }
            CompactStepper("VAR", variant, 1, 99, shell.bodyMain) { variant = it }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(GameType.entries, key = { it.code }) { game ->
                val isCurrent = prefs.selectedGameCode == game.code
                val best = bestScoresByGame[game.code] ?: 0
                val preview = remember(game) { GamePreviewArt.frameFor(game, frame = 2) }

                Surface(
                    color = if (isCurrent) Color(0xFF2E332B) else Color(0xFF232621),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) shell.bodyMain else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .testTag("game_item_${game.code}")
                        .clickable { onPlay(game, level, speed, variant) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Mini live LCD preview card
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 62.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(lcd.screenTop)
                                .border(1.dp, Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(2.dp),
                        ) {
                            LcdBrickMatrixCanvas(
                                grid = preview.grid,
                                cols = LCD_WIDTH,
                                rows = LCD_HEIGHT,
                                lcd = lcd,
                                showGhost = false,
                                modifier = Modifier.matchParentSize(),
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(shell.bodyMain)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = game.code,
                                        fontFamily = SilkscreenFontFamily,
                                        fontSize = 10.sp,
                                        color = Color(0xFF1A1600),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = game.title,
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = game.subtitle,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${game.variantRangeLabel}  ·  BEST ${best.toString().padStart(5, '0')}",
                                fontFamily = SilkscreenFontFamily,
                                fontSize = 8.sp,
                                color = shell.bodyMain.copy(alpha = 0.9f),
                            )
                        }

                        Button(
                            onClick = { onPlay(game, level, speed, variant) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = shell.primaryBtnMain,
                                contentColor = shell.primaryBtnText,
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play ${game.title}",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    accent: Color,
    onChange: (Int) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = SilkscreenFontFamily,
            fontSize = 8.sp,
            color = Color.White.copy(alpha = 0.65f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((value - 1).coerceAtLeast(min)) },
                modifier = Modifier.semantics { contentDescription = "Decrease $label" },
            ) {
                Icon(Icons.Default.Remove, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text(
                text = value.toString().padStart(2, '0'),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = accent,
            )
            IconButton(
                onClick = { onChange((value + 1).coerceAtMost(max)) },
                modifier = Modifier.semantics { contentDescription = "Increase $label" },
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun StyleTabContent(
    prefs: ConsolePrefs,
    shell: ShellPalette,
    onSelectShell: (String) -> Unit,
    onSelectLcd: (String) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleGhost: (Boolean) -> Unit,
    onToggleBacklight: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(370.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        item {
            Text(
                text = "CONSOLE SHELL COLOR",
                fontFamily = SilkscreenFontFamily,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ShellPalettes, key = { it.id }) { palette ->
                    val selected = prefs.shellColorId == palette.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .testTag("shell_color_${palette.id}")
                            .clickable { onSelectShell(palette.id) }
                            .padding(vertical = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.bodyMain)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = palette.labelColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryBtnMain),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = palette.name.split(" ").first(),
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 11.sp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "LCD SCREEN TINT",
                fontFamily = SilkscreenFontFamily,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LcdPalettes.forEach { palette ->
                    val selected = prefs.lcdThemeId == palette.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.screenTop)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.Black.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .testTag("lcd_theme_${palette.id}")
                            .clickable { onSelectLcd(palette.id) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(palette.pixelOn),
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = palette.name.split(" ").last(),
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 8.sp,
                            color = palette.inkText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF232621))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                ConsoleToggleRow(
                    title = "Retro Chiptune Sound",
                    subtitle = "Authentic 8-bit square wave bleeps",
                    checked = prefs.soundEnabled,
                    accent = shell.bodyMain,
                    onCheckedChange = onToggleSound,
                )
                ConsoleToggleRow(
                    title = "Button Haptics",
                    subtitle = "Tactile click feedback on presses",
                    checked = prefs.hapticsEnabled,
                    accent = shell.bodyMain,
                    onCheckedChange = onToggleHaptics,
                )
                ConsoleToggleRow(
                    title = "LCD Ghost Matrix",
                    subtitle = "Faint inactive segments behind bricks",
                    checked = prefs.ghostGridEnabled,
                    accent = shell.bodyMain,
                    onCheckedChange = onToggleGhost,
                )
                ConsoleToggleRow(
                    title = "LCD Backlight Glow",
                    subtitle = "Bright illuminated night play screen",
                    checked = prefs.backlightEnabled,
                    accent = shell.bodyMain,
                    onCheckedChange = onToggleBacklight,
                )
            }
        }
    }
}

@Composable
private fun ConsoleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White,
            )
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.62f),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1A1600),
                checkedTrackColor = accent,
            ),
        )
    }
}

@Composable
private fun ScoresTabContent(
    shell: ShellPalette,
    bestScoresByGame: Map<String, Int>,
    topScores: List<ScoreRecord>,
    onRequestClear: () -> Unit,
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(370.dp),
    ) {
        // Best per game chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(GameType.entries, key = { it.code }) { game ->
                val best = bestScoresByGame[game.code] ?: 0
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF252923))
                        .border(1.dp, shell.bodyMain.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = game.code,
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 10.sp,
                        color = shell.bodyMain,
                    )
                    Text(
                        text = best.toString().padStart(5, '0'),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ALL-TIME TOP SCORES",
                fontFamily = SilkscreenFontFamily,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.72f),
            )
            if (topScores.isNotEmpty()) {
                IconButton(
                    onClick = onRequestClear,
                    modifier = Modifier.semantics { contentDescription = "Clear all scores" },
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (topScores.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = shell.bodyMain.copy(alpha = 0.45f),
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No records yet",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Text(
                        text = "Start a game and chase the high score!",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(topScores, key = { it.id }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF232621))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shell.bodyMain),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = row.gameCode,
                                    fontFamily = SilkscreenFontFamily,
                                    fontSize = 11.sp,
                                    color = Color(0xFF1A1600),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = row.gameTitle,
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                )
                                Text(
                                    text = "LVL ${row.level} · SPD ${row.speed} · ${dateFmt.format(Date(row.playedAtMs))}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.58f),
                                )
                            }
                        }
                        Text(
                            text = row.score.toString().padStart(6, '0'),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = shell.bodyMain,
                        )
                    }
                }
            }
        }
    }
}
