package com.example.ui.console

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameInput
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ShellPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UtilityButtonRow(
    shell: ShellPalette,
    soundEnabled: Boolean,
    isPoweredOn: Boolean,
    hapticsEnabled: Boolean,
    onPower: () -> Unit,
    onStartPause: () -> Unit,
    onToggleSound: () -> Unit,
    onReset: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UtilityPillButton(
            label = stringResource(R.string.btn_power),
            contentDesc = stringResource(R.string.cd_power),
            testTag = "power_button",
            icon = Icons.Default.PowerSettingsNew,
            bgColor = if (isPoweredOn) shell.utilityBtn else shell.primaryBtnMain,
            tintColor = shell.utilityBtnText,
            labelColor = shell.labelColor,
            hapticsEnabled = hapticsEnabled,
            onClick = onPower,
        )
        UtilityPillButton(
            label = stringResource(R.string.btn_start_pause),
            contentDesc = stringResource(R.string.cd_start_pause),
            testTag = "start_pause_button",
            icon = Icons.Default.PlayArrow,
            bgColor = shell.secondaryBtnMain,
            tintColor = Color.White,
            labelColor = shell.labelColor,
            hapticsEnabled = hapticsEnabled,
            onClick = onStartPause,
        )
        UtilityPillButton(
            label = stringResource(R.string.btn_sound),
            contentDesc = stringResource(R.string.cd_sound),
            testTag = "sound_button",
            icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            bgColor = shell.utilityBtn,
            tintColor = if (soundEnabled) shell.accentLed else shell.utilityBtnText.copy(alpha = 0.5f),
            labelColor = shell.labelColor,
            hapticsEnabled = hapticsEnabled,
            onClick = onToggleSound,
        )
        UtilityPillButton(
            label = stringResource(R.string.btn_reset),
            contentDesc = stringResource(R.string.cd_reset),
            testTag = "reset_button",
            icon = Icons.Default.Refresh,
            bgColor = shell.utilityBtn,
            tintColor = shell.utilityBtnText,
            labelColor = shell.labelColor,
            hapticsEnabled = hapticsEnabled,
            onClick = onReset,
        )
        UtilityPillButton(
            label = stringResource(R.string.btn_menu),
            contentDesc = stringResource(R.string.cd_menu),
            testTag = "menu_button",
            icon = Icons.Default.Tune,
            bgColor = shell.primaryBtnMain,
            tintColor = shell.primaryBtnText,
            labelColor = shell.labelColor,
            hapticsEnabled = hapticsEnabled,
            onClick = onOpenMenu,
        )
    }
}

@Composable
private fun UtilityPillButton(
    label: String,
    contentDesc: String,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    tintColor: Color,
    labelColor: Color,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 28.dp),
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(y = if (pressed) 1.5.dp else 0.dp)
                .shadow(elevation = if (pressed) 1.dp else 4.dp, shape = RoundedCornerShape(50))
                .size(width = 44.dp, height = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(bgColor.copy(alpha = 0.92f), bgColor)
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(50),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp,
            color = labelColor.copy(alpha = 0.90f),
            maxLines = 1,
        )
    }
}

@Composable
fun HandheldControlDeck(
    shell: ShellPalette,
    hapticsEnabled: Boolean,
    onInput: (GameInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // LEFT: Classic 4-way tactile dome button cluster
        DirectionalPad(
            shell = shell,
            hapticsEnabled = hapticsEnabled,
            onInput = onInput,
        )

        // CENTER: Slanted molded speaker vent slots matching the classic pocket console
        SpeakerGrille(
            shell = shell,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .offset(y = 26.dp),
        )

        // RIGHT: Iconic big chunky ROTATE action dome + DROP mini dome
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Secondary DROP / BOOST button angled slightly right/top for thumb reach
            Row(
                modifier = Modifier.padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.width(24.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DomeActionButton(
                        size = 54.dp,
                        topColor = shell.secondaryBtnTop,
                        mainColor = shell.secondaryBtnMain,
                        shadowColor = shell.secondaryBtnShadow,
                        contentDesc = stringResource(R.string.cd_drop),
                        testTag = "drop_button",
                        hapticsEnabled = hapticsEnabled,
                        repeatOnHold = false,
                        onPress = { onInput(GameInput.DROP) },
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.btn_drop),
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = shell.labelColor,
                    )
                }
            }

            // Primary iconic giant ROTATE / FIRE button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DomeActionButton(
                    size = 90.dp,
                    topColor = shell.primaryBtnTop,
                    mainColor = shell.primaryBtnMain,
                    shadowColor = shell.primaryBtnShadow,
                    contentDesc = stringResource(R.string.cd_rotate),
                    testTag = "rotate_button",
                    hapticsEnabled = hapticsEnabled,
                    repeatOnHold = false,
                    onPress = { onInput(GameInput.ROTATE) },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.RotateRight,
                            contentDescription = null,
                            tint = shell.primaryBtnText,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.btn_rotate),
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp,
                    color = shell.labelColor,
                )
            }
        }
    }
}

@Composable
private fun DirectionalPad(
    shell: ShellPalette,
    hapticsEnabled: Boolean,
    onInput: (GameInput) -> Unit,
) {
    Box(
        modifier = Modifier.size(168.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle recessed molded circular tray beneath the D-pad
        Box(
            modifier = Modifier
                .size(152.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(shell.bodyShadow.copy(alpha = 0.45f), Color.Transparent)
                    )
                ),
        )

        // Subtle embossed center cross symbol
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(shell.bodyShadow.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.GridView,
                contentDescription = null,
                tint = shell.labelColor.copy(alpha = 0.35f),
                modifier = Modifier.size(11.dp),
            )
        }

        // UP
        Box(modifier = Modifier.align(Alignment.TopCenter)) {
            DomeActionButton(
                size = 54.dp,
                topColor = shell.secondaryBtnTop,
                mainColor = shell.secondaryBtnMain,
                shadowColor = shell.secondaryBtnShadow,
                contentDesc = stringResource(R.string.cd_dpad_up),
                testTag = "dpad_up_button",
                hapticsEnabled = hapticsEnabled,
                repeatOnHold = true,
                onPress = { onInput(GameInput.UP) },
            ) {
                DirectionTriangle(rotationDegrees = 0f, color = Color.White.copy(alpha = 0.92f))
            }
        }

        // DOWN
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            DomeActionButton(
                size = 54.dp,
                topColor = shell.secondaryBtnTop,
                mainColor = shell.secondaryBtnMain,
                shadowColor = shell.secondaryBtnShadow,
                contentDesc = stringResource(R.string.cd_dpad_down),
                testTag = "dpad_down_button",
                hapticsEnabled = hapticsEnabled,
                repeatOnHold = true,
                repeatIntervalMs = 58L,
                onPress = { onInput(GameInput.DOWN) },
            ) {
                DirectionTriangle(rotationDegrees = 180f, color = Color.White.copy(alpha = 0.92f))
            }
        }

        // LEFT
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            DomeActionButton(
                size = 54.dp,
                topColor = shell.secondaryBtnTop,
                mainColor = shell.secondaryBtnMain,
                shadowColor = shell.secondaryBtnShadow,
                contentDesc = stringResource(R.string.cd_dpad_left),
                testTag = "dpad_left_button",
                hapticsEnabled = hapticsEnabled,
                repeatOnHold = true,
                onPress = { onInput(GameInput.LEFT) },
            ) {
                DirectionTriangle(rotationDegrees = 270f, color = Color.White.copy(alpha = 0.92f))
            }
        }

        // RIGHT
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            DomeActionButton(
                size = 54.dp,
                topColor = shell.secondaryBtnTop,
                mainColor = shell.secondaryBtnMain,
                shadowColor = shell.secondaryBtnShadow,
                contentDesc = stringResource(R.string.cd_dpad_right),
                testTag = "dpad_right_button",
                hapticsEnabled = hapticsEnabled,
                repeatOnHold = true,
                onPress = { onInput(GameInput.RIGHT) },
            ) {
                DirectionTriangle(rotationDegrees = 90f, color = Color.White.copy(alpha = 0.92f))
            }
        }
    }
}

@Composable
private fun DirectionTriangle(
    rotationDegrees: Float,
    color: Color,
) {
    Canvas(
        modifier = Modifier
            .size(16.dp)
            .rotate(rotationDegrees),
    ) {
        val path = Path().apply {
            moveTo(size.width / 2f, size.height * 0.14f)
            lineTo(size.width * 0.88f, size.height * 0.82f)
            lineTo(size.width * 0.12f, size.height * 0.82f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
private fun DomeActionButton(
    size: Dp,
    topColor: Color,
    mainColor: Color,
    shadowColor: Color,
    contentDesc: String,
    testTag: String,
    hapticsEnabled: Boolean,
    repeatOnHold: Boolean,
    initialDelayMs: Long = 185L,
    repeatIntervalMs: Long = 78L,
    onPress: () -> Unit,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnPress by rememberUpdatedState(onPress)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    var isPressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .testTag(testTag)
            .semantics { contentDescription = contentDesc }
            .pointerInput(repeatOnHold, initialDelayMs, repeatIntervalMs) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (currentHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnPress()

                    val repeatJob = if (repeatOnHold) {
                        scope.launch {
                            delay(initialDelayMs)
                            while (true) {
                                currentOnPress()
                                delay(repeatIntervalMs)
                            }
                        }
                    } else null

                    waitForUpOrCancellation()
                    repeatJob?.cancel()
                    isPressed = false
                }
            },
    ) {
        // Hard molded plastic base shadow skirt
        Box(
            modifier = Modifier
                .size(size)
                .offset(y = 3.dp)
                .clip(CircleShape)
                .background(shadowColor.copy(alpha = 0.88f)),
        )
        // Tactile rubber dome cap
        Box(
            modifier = Modifier
                .size(size - 2.dp)
                .offset(y = if (isPressed) 2.5.dp else 0.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(topColor, mainColor, shadowColor),
                        center = Offset(0.32f * size.value, 0.28f * size.value),
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.35f))
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun SpeakerGrille(
    shell: ShellPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = 48.dp, height = 34.dp)) {
        val slots = 5
        val slotW = 4.dp.toPx()
        val gap = (size.width - slots * slotW) / (slots - 1)
        for (i in 0 until slots) {
            val h = size.height * (0.48f + (i * 0.11f)).coerceAtMost(0.95f)
            val x = i * (slotW + gap)
            val y = size.height - h
            drawRoundRect(
                color = shell.bodyShadow.copy(alpha = 0.72f),
                topLeft = Offset(x, y),
                size = Size(slotW, h),
                cornerRadius = CornerRadius(slotW / 2f, slotW / 2f),
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.48f),
                topLeft = Offset(x + 0.6.dp.toPx(), y + 1.dp.toPx()),
                size = Size((slotW - 1.2.dp.toPx()).coerceAtLeast(1f), (h - 2.dp.toPx()).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(slotW / 2f, slotW / 2f),
            )
        }
    }
}
