package com.slatecalc.app.ui.motion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals

/**
 * Instant, opaque privacy mask mirroring the neutral Calculator decoy readout ("0").
 * Shown immediately whenever window focus is lost or the app enters the background
 * while an unlocked workspace mode is active.
 */
@Composable
fun AppSwitcherPrivacyOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val maskKeys = listOf(
        listOf("AC", "()", "%", "\u00F7"),
        listOf("7", "8", "9", "\u00D7"),
        listOf("4", "5", "6", "\u2212"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "\u232B", "=")
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("app_switcher_privacy_overlay"),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.navigationBars)
                        .union(WindowInsets.displayCutout)
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Clean calculator readout showing neutral "0"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 20.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Text(
                        text = "0",
                        style = SlateNumericTextStyles.DisplayReadout,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Static visual silhouette matching the calculator keypad
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    maskKeys.forEachIndexed { rowIndex, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEachIndexed { colIndex, label ->
                                val isEquals = label == "="
                                val isOperator = colIndex == 3 && !isEquals
                                val isTopUtility = rowIndex == 0 && colIndex < 3
                                val containerColor = when {
                                    isEquals -> MaterialTheme.colorScheme.primary
                                    isOperator -> MaterialTheme.colorScheme.secondaryContainer
                                    isTopUtility -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                val contentColor = when {
                                    isEquals -> MaterialTheme.colorScheme.onPrimary
                                    isOperator -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.12f),
                                    shape = CircleShape,
                                    color = containerColor
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.headlineSmall.withTabularNumerals(),
                                            color = contentColor,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
