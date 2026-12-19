package com.slatecalc.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.withTabularNumerals

enum class CalcKeyRole {
    NUMERIC,
    OPERATOR,
    UTILITY,
    EQUALS,
}

enum class CalcMemoryAction {
    CLEAR,
    RECALL,
    ADD,
    SUBTRACT,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadGrid(
    isScientificExpanded: Boolean,
    isDegreeMode: Boolean,
    hasMemoryValue: Boolean,
    onDigitOrSymbol: (String) -> Unit,
    onScientificToken: (String) -> Unit,
    onToggleDegreeMode: () -> Unit,
    onClearClick: () -> Unit,
    onClearLongPress: () -> Unit,
    onBackspaceClick: () -> Unit,
    onParenthesisClick: () -> Unit,
    onPercentClick: () -> Unit,
    onEqualsClick: () -> Unit,
    onMemoryAction: (CalcMemoryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotionEnabled()

    val lightTick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = isScientificExpanded,
            enter = expandVertically(animationSpec = MotionSpecs.emphasizedEnter(reducedMotion)) +
                fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)),
            exit = shrinkVertically(animationSpec = MotionSpecs.emphasizedEnter(reducedMotion)) +
                fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScientificKeyPill(
                    label = if (isDegreeMode) "DEG" else "RAD",
                    isHighlighted = true,
                    onClick = {
                        lightTick()
                        onToggleDegreeMode()
                    },
                    testTag = "calc_key_deg_rad",
                )
                listOf("^", "sqrt", "sin", "cos", "tan", "log", "ln").forEach { fn ->
                    ScientificKeyPill(
                        label = fn,
                        isHighlighted = false,
                        onClick = {
                            lightTick()
                            onScientificToken(fn)
                        },
                        testTag = "calc_key_sci_$fn",
                    )
                }
            }
        }

        // Memory utility strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MemoryKeyPill(
                label = "MC",
                enabledHighlight = hasMemoryValue,
                onClick = {
                    lightTick()
                    onMemoryAction(CalcMemoryAction.CLEAR)
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_mc",
            )
            MemoryKeyPill(
                label = "MR",
                enabledHighlight = hasMemoryValue,
                onClick = {
                    lightTick()
                    onMemoryAction(CalcMemoryAction.RECALL)
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_mr",
            )
            MemoryKeyPill(
                label = "M+",
                enabledHighlight = false,
                onClick = {
                    lightTick()
                    onMemoryAction(CalcMemoryAction.ADD)
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_m_plus",
            )
            MemoryKeyPill(
                label = "M-",
                enabledHighlight = false,
                onClick = {
                    lightTick()
                    onMemoryAction(CalcMemoryAction.SUBTRACT)
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_m_minus",
            )
        }

        // Row 1: AC, (), %, ÷
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KeypadButton(
                label = "AC",
                role = CalcKeyRole.UTILITY,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onClearClick()
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClearLongPress()
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_clear",
                accessibilityLabel = "Clear all",
            )
            KeypadButton(
                label = "( )",
                role = CalcKeyRole.OPERATOR,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onParenthesisClick()
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_parens",
                accessibilityLabel = "Parentheses",
            )
            KeypadButton(
                label = "%",
                role = CalcKeyRole.OPERATOR,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onPercentClick()
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_percent",
                accessibilityLabel = "Percent",
            )
            KeypadButton(
                label = "÷",
                role = CalcKeyRole.OPERATOR,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("÷")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_divide",
                accessibilityLabel = "Divide",
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KeypadButton(
                label = "7",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("7")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_7",
            )
            KeypadButton(
                label = "8",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("8")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_8",
            )
            KeypadButton(
                label = "9",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("9")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_9",
            )
            KeypadButton(
                label = "×",
                role = CalcKeyRole.OPERATOR,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("×")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_multiply",
                accessibilityLabel = "Multiply",
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KeypadButton(
                label = "4",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("4")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_4",
            )
            KeypadButton(
                label = "5",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("5")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_5",
            )
            KeypadButton(
                label = "6",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("6")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_6",
            )
            KeypadButton(
                label = "−",
                role = CalcKeyRole.OPERATOR,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("−")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_subtract",
                accessibilityLabel = "Subtract",
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KeypadButton(
                label = "1",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("1")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_1",
            )
            KeypadButton(
                label = "2",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("2")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_2",
            )
            KeypadButton(
                label = "3",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("3")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_3",
            )
            KeypadButton(
                label = "+",
                role = CalcKeyRole.OPERATOR,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("+")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_add",
                accessibilityLabel = "Add",
            )
        }

        // Row 5: 0, ., ⌫, =
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KeypadButton(
                label = "0",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol("0")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_0",
            )
            KeypadButton(
                label = ".",
                role = CalcKeyRole.NUMERIC,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onDigitOrSymbol(".")
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_decimal",
                accessibilityLabel = "Decimal point",
            )
            KeypadIconButton(
                role = CalcKeyRole.UTILITY,
                reducedMotion = reducedMotion,
                onClick = {
                    lightTick()
                    onBackspaceClick()
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_backspace",
                accessibilityLabel = "Backspace",
            )
            KeypadButton(
                label = "=",
                role = CalcKeyRole.EQUALS,
                reducedMotion = reducedMotion,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onEqualsClick()
                },
                modifier = Modifier.weight(1f),
                testTag = "calc_key_equals",
                accessibilityLabel = "Equals",
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadButton(
    label: String,
    role: CalcKeyRole,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    testTag: String,
    accessibilityLabel: String = label,
) {
    val (containerColor, contentColor) = keyColorsForRole(role)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = MotionSpecs.tactileSpring(reducedMotion),
        label = "calc_key_scale",
    )

    Surface(
        shape = PillShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .height(62.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(PillShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag(testTag)
            .semantics { contentDescription = accessibilityLabel },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall.withTabularNumerals().copy(
                    fontWeight = if (role == CalcKeyRole.EQUALS) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = if (label.length > 2) 18.sp else 24.sp,
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    role: CalcKeyRole,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
    accessibilityLabel: String,
) {
    val (containerColor, contentColor) = keyColorsForRole(role)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = MotionSpecs.tactileSpring(reducedMotion),
        label = "calc_icon_key_scale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = PillShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .height(62.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = accessibilityLabel,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MemoryKeyPill(
    label: String,
    enabledHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = if (enabledHighlight) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (enabledHighlight) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.withTabularNumerals(),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun ScientificKeyPill(
    label: String,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (isHighlighted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.withTabularNumerals(),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun keyColorsForRole(role: CalcKeyRole): Pair<Color, Color> = when (role) {
    CalcKeyRole.NUMERIC ->
        MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurface
    CalcKeyRole.OPERATOR ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    CalcKeyRole.UTILITY ->
        MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    CalcKeyRole.EQUALS ->
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
}
