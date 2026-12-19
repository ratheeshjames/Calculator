package com.slatecalc.app.ui.modals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.withTabularNumerals

private enum class PinSetupStep(val title: String, val subtitle: String) {
    PRIMARY(
        title = "Set Primary PIN",
        subtitle = "Enter 4 to 12 digits",
    ),
    CONFIRM_PRIMARY(
        title = "Confirm Primary PIN",
        subtitle = "Re-enter the same digits",
    ),
    DECOY(
        title = "Optional Decoy PIN",
        subtitle = "Must differ from primary PIN",
    ),
}

@Composable
fun PinSetupDialog(
    onDismiss: () -> Unit,
    onSavePins: (primaryPin: String, decoyPin: String?) -> Unit,
) {
    var step by remember { mutableStateOf(PinSetupStep.PRIMARY) }
    var currentInput by remember { mutableStateOf("") }
    var primaryPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun appendDigit(digit: String) {
        if (currentInput.length < 12) {
            currentInput += digit
            errorMessage = null
        }
    }

    fun backspace() {
        if (currentInput.isNotEmpty()) {
            currentInput = currentInput.dropLast(1)
            errorMessage = null
        }
    }

    fun advanceStep() {
        when (step) {
            PinSetupStep.PRIMARY -> {
                if (currentInput.length !in 4..12) {
                    errorMessage = "Enter between 4 and 12 digits."
                    return
                }
                primaryPin = currentInput
                currentInput = ""
                errorMessage = null
                step = PinSetupStep.CONFIRM_PRIMARY
            }
            PinSetupStep.CONFIRM_PRIMARY -> {
                if (currentInput != primaryPin) {
                    errorMessage = "PIN entries do not match."
                    currentInput = ""
                    return
                }
                currentInput = ""
                errorMessage = null
                step = PinSetupStep.DECOY
            }
            PinSetupStep.DECOY -> {
                if (currentInput.isEmpty()) {
                    val savedPrimary = primaryPin
                    primaryPin = ""
                    onSavePins(savedPrimary, null)
                    return
                }
                if (currentInput.length !in 4..12) {
                    errorMessage = "Decoy PIN must be 4 to 12 digits."
                    return
                }
                if (currentInput == primaryPin) {
                    errorMessage = "Decoy PIN must differ from primary PIN."
                    return
                }
                val savedPrimary = primaryPin
                val savedDecoy = currentInput
                primaryPin = ""
                currentInput = ""
                onSavePins(savedPrimary, savedDecoy)
            }
        }
    }

    Dialog(
        onDismissRequest = {
            primaryPin = ""
            currentInput = ""
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("pin_setup_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = step.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        MaskedPinDots(
                            enteredLength = currentInput.length,
                            maxVisibleSlots = 12,
                            testTag = "pin_setup_dots",
                        )
                        Text(
                            text = "${currentInput.length} / 12",
                            style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("pin_setup_error"),
                            )
                        }
                    }
                }

                PinNumericKeypad(
                    onDigit = ::appendDigit,
                    onBackspace = ::backspace,
                    onConfirm = ::advanceStep,
                    confirmEnabled = if (step == PinSetupStep.DECOY) {
                        currentInput.isEmpty() || currentInput.length in 4..12
                    } else {
                        currentInput.length in 4..12
                    },
                    testTagPrefix = "pin_setup",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            primaryPin = ""
                            currentInput = ""
                            onDismiss()
                        },
                        shape = PillShape,
                        modifier = Modifier.testTag("pin_setup_cancel_button"),
                    ) {
                        Text(
                            text = "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }

                    if (step == PinSetupStep.DECOY) {
                        FilledTonalButton(
                            onClick = {
                                val savedPrimary = primaryPin
                                primaryPin = ""
                                currentInput = ""
                                onSavePins(savedPrimary, null)
                            },
                            shape = PillShape,
                            modifier = Modifier.testTag("pin_setup_skip_decoy_button"),
                        ) {
                            Text(
                                text = "Skip",
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }

                    Button(
                        onClick = ::advanceStep,
                        enabled = if (step == PinSetupStep.DECOY) {
                            currentInput.isEmpty() || currentInput.length in 4..12
                        } else {
                            currentInput.length in 4..12
                        },
                        shape = PillShape,
                        modifier = Modifier.testTag("pin_setup_next_button"),
                    ) {
                        Text(
                            text = when (step) {
                                PinSetupStep.PRIMARY -> "Next"
                                PinSetupStep.CONFIRM_PRIMARY -> "Continue"
                                PinSetupStep.DECOY -> "Save"
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Neutral numeric entry overlay invoked by calculator backup gestures.
 * Intentionally avoids any mention of browsing, privacy storage, or alternate modes.
 */
@Composable
fun BackupGesturePinOverlay(
    onDismiss: () -> Unit,
    onSubmitCode: (code: String) -> Boolean,
) {
    var input by remember { mutableStateOf("") }
    var hasMismatch by remember { mutableStateOf(false) }

    fun submit() {
        if (input.length !in 4..12) {
            hasMismatch = true
            return
        }
        val accepted = onSubmitCode(input)
        input = ""
        if (accepted) {
            hasMismatch = false
        } else {
            hasMismatch = true
        }
    }

    Dialog(
        onDismissRequest = {
            input = ""
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("backup_pin_overlay"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Enter Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        MaskedPinDots(
                            enteredLength = input.length,
                            maxVisibleSlots = 12,
                            testTag = "backup_pin_dots",
                        )
                        if (hasMismatch) {
                            Text(
                                text = "Invalid code",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                PinNumericKeypad(
                    onDigit = { digit ->
                        if (input.length < 12) {
                            input += digit
                            hasMismatch = false
                        }
                    },
                    onBackspace = {
                        if (input.isNotEmpty()) {
                            input = input.dropLast(1)
                            hasMismatch = false
                        }
                    },
                    onConfirm = ::submit,
                    confirmEnabled = input.length in 4..12,
                    testTagPrefix = "backup_pin",
                )

                TextButton(
                    onClick = {
                        input = ""
                        onDismiss()
                    },
                    shape = PillShape,
                    modifier = Modifier.testTag("backup_pin_close_button"),
                ) {
                    Text(
                        text = "Close",
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MaskedPinDots(
    enteredLength: Int,
    maxVisibleSlots: Int,
    testTag: String,
) {
    val slots = enteredLength.coerceAtLeast(4).coerceAtMost(maxVisibleSlots)
    Row(
        modifier = Modifier
            .heightIn(min = 24.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(slots) { index ->
            val filled = index < enteredLength
            Surface(
                shape = CircleShape,
                color = if (filled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                modifier = Modifier.size(if (filled) 12.dp else 10.dp),
            ) {}
        }
    }
}

@Composable
private fun PinNumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean,
    testTagPrefix: String,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { digit ->
                    Surface(
                        onClick = { onDigit(digit) },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("${testTagPrefix}_digit_$digit"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit,
                                style = MaterialTheme.typography.titleLarge.withTabularNumerals(),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onBackspace,
                shape = PillShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("${testTagPrefix}_backspace"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete digit",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Surface(
                onClick = { onDigit("0") },
                shape = PillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("${testTagPrefix}_digit_0"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.titleLarge.withTabularNumerals(),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }

            Surface(
                onClick = onConfirm,
                enabled = confirmEnabled,
                shape = PillShape,
                color = if (confirmEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                contentColor = if (confirmEnabled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("${testTagPrefix}_confirm"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Confirm",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
