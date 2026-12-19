package com.slatecalc.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slatecalc.app.R
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.domain.model.CalculatorState
import com.slatecalc.app.ui.components.CalcMemoryAction
import com.slatecalc.app.ui.components.KeypadGrid
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FIVE_TAP_WINDOW_MS = 1800L
private const val MAX_HISTORY_VISIBLE = 50

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorScreen(
    state: CalculatorState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onDigitOrSymbol: (String) -> Unit = {},
    onScientificToken: (String) -> Unit = {},
    onToggleDegreeMode: () -> Unit = {},
    onClearClick: () -> Unit = {},
    onClearLongPress: () -> Unit = {},
    onBackspaceClick: () -> Unit = {},
    onParenthesisClick: () -> Unit = {},
    onPercentClick: () -> Unit = {},
    onEqualsClick: () -> Unit = {},
    onMemoryAction: (CalcMemoryAction) -> Unit = {},
    onToggleScientific: () -> Unit = {},
    onSelectHistoryEntry: (CalcHistoryEntry) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onFiveTapResult: () -> Unit = {},
    onPanicReset: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotionEnabled()

    var isHistoryVisible by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }
    var firstTapTimestamp by remember { mutableLongStateOf(0L) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("calculator_screen"),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Subtle inline top action row (no TopAppBar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.wrapContentWidth(),
            ) {
                IconButton(
                    onClick = { isHistoryVisible = !isHistoryVisible },
                    modifier = Modifier.testTag("calc_history_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Calculation history",
                        tint = if (isHistoryVisible) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                FilterChip(
                    selected = state.isScientificExpanded,
                    onClick = onToggleScientific,
                    shape = PillShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Functions,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        Text(
                            text = "Scientific",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    },
                    modifier = Modifier.testTag("calc_scientific_toggle"),
                )

                if (state.memoryValue != null) {
                    Surface(
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.testTag("calc_memory_chip"),
                    ) {
                        Text(
                            text = "M ${state.memoryValue}",
                            style = SlateNumericTextStyles.CounterBadge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Quiet invisible corner long-press panic reset trigger
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPanicReset()
                        },
                    )
                    .testTag("calc_corner_reset_zone"),
            )
        }

        // Collapsible FIFO History Panel
        AnimatedVisibility(
            visible = isHistoryVisible,
            enter = expandVertically(animationSpec = MotionSpecs.emphasizedEnter(reducedMotion)) +
                fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)),
            exit = shrinkVertically(animationSpec = MotionSpecs.emphasizedEnter(reducedMotion)) +
                fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)),
        ) {
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 210.dp)
                    .padding(vertical = 8.dp)
                    .testTag("calc_history_panel"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        if (state.history.isNotEmpty()) {
                            IconButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("calc_clear_history_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear calculation history",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    val entries = state.history.take(MAX_HISTORY_VISIBLE)
                    if (entries.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_empty_history),
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                            )
                            Text(
                                text = "No recent calculations",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(entries, key = { it.id }) { entry ->
                                CalcHistoryRow(
                                    entry = entry,
                                    onClick = {
                                        onSelectHistoryEntry(entry)
                                        isHistoryVisible = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expression buffer + Auto-scaling tabular numeral readout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End,
        ) {
            if (state.expression.isNotEmpty()) {
                Text(
                    text = state.expression,
                    style = SlateNumericTextStyles.ExpressionReadout,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.StartEllipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calculator_expression_readout"),
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            val readoutText = state.displayResult.ifEmpty { "0" }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            val now = System.currentTimeMillis()
                            if (tapCount == 0 || now - firstTapTimestamp > FIVE_TAP_WINDOW_MS) {
                                tapCount = 1
                                firstTapTimestamp = now
                            } else {
                                tapCount += 1
                                if (tapCount >= 5) {
                                    tapCount = 0
                                    firstTapTimestamp = 0L
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onFiveTapResult()
                                }
                            }
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Result", readoutText))
                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        },
                    )
                    .testTag("calculator_display_readout")
                    .semantics { contentDescription = "Calculator display: $readoutText" },
                contentAlignment = Alignment.CenterEnd,
            ) {
                val baseFontSize = when {
                    readoutText.length <= 8 -> 64.sp
                    readoutText.length <= 11 -> 52.sp
                    readoutText.length <= 15 -> 40.sp
                    else -> 32.sp
                }
                Text(
                    text = readoutText,
                    style = SlateNumericTextStyles.DisplayReadout.copy(
                        fontSize = baseFontSize,
                        lineHeight = (baseFontSize.value * 1.12f).sp,
                        fontWeight = FontWeight.Light,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.StartEllipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Tactile Pill Keypad anchored cleanly at bottom
        KeypadGrid(
            isScientificExpanded = state.isScientificExpanded,
            isDegreeMode = state.isDegreeMode,
            hasMemoryValue = state.memoryValue != null,
            onDigitOrSymbol = onDigitOrSymbol,
            onScientificToken = onScientificToken,
            onToggleDegreeMode = onToggleDegreeMode,
            onClearClick = onClearClick,
            onClearLongPress = onClearLongPress,
            onBackspaceClick = onBackspaceClick,
            onParenthesisClick = onParenthesisClick,
            onPercentClick = onPercentClick,
            onEqualsClick = onEqualsClick,
            onMemoryAction = onMemoryAction,
        )
    }
}

@Composable
private fun CalcHistoryRow(
    entry: CalcHistoryEntry,
    onClick: () -> Unit,
) {
    val timeFormatted = remember(entry.timestampEpochMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestampEpochMs))
    }

    Surface(
        onClick = onClick,
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = timeFormatted,
                style = SlateNumericTextStyles.Timestamp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = entry.expression,
                    style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.StartEllipsis,
                )
                Text(
                    text = "= ${entry.result}",
                    style = MaterialTheme.typography.titleMedium.withTabularNumerals(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
