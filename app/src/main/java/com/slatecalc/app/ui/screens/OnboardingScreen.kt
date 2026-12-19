package com.slatecalc.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.slatecalc.app.R
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.withTabularNumerals

private enum class OnboardingStep(val index: Int) {
    WELCOME(0),
    CREATE_PRIMARY(1),
    CONFIRM_PRIMARY(2),
    OPTIONAL_DECOY(3),
    READY(4),
}

/**
 * Calm, Material 3 Expressive first-run onboarding guiding users through initial Primary PIN
 * creation, optional Decoy PIN setup, and unlocking instructions.
 */
@Composable
fun OnboardingScreen(
    onSavePins: (primaryPin: String, decoyPin: String?) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotionEnabled()

    var step by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
    var primaryPin by rememberSaveable { mutableStateOf("") }
    var currentInput by rememberSaveable { mutableStateOf("") }
    var configuredDecoy by rememberSaveable { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun navigateBack() {
        errorMessage = null
        currentInput = ""
        step = when (step) {
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
            OnboardingStep.CREATE_PRIMARY -> OnboardingStep.WELCOME
            OnboardingStep.CONFIRM_PRIMARY -> OnboardingStep.CREATE_PRIMARY
            OnboardingStep.OPTIONAL_DECOY -> OnboardingStep.CONFIRM_PRIMARY
            OnboardingStep.READY -> OnboardingStep.READY
        }
    }

    BackHandler(enabled = step == OnboardingStep.CREATE_PRIMARY ||
        step == OnboardingStep.CONFIRM_PRIMARY ||
        step == OnboardingStep.OPTIONAL_DECOY
    ) {
        navigateBack()
    }

    fun appendDigit(digit: String) {
        if (currentInput.length < 12) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentInput += digit
            errorMessage = null
        }
    }

    fun backspace() {
        if (currentInput.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentInput = currentInput.dropLast(1)
            errorMessage = null
        }
    }

    fun completeSetup(decoy: String?) {
        val savedPrimary = primaryPin
        configuredDecoy = !decoy.isNullOrEmpty()
        onSavePins(savedPrimary, decoy)
        primaryPin = ""
        currentInput = ""
        errorMessage = null
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        step = OnboardingStep.READY
    }

    fun submitStep() {
        when (step) {
            OnboardingStep.WELCOME -> {
                currentInput = ""
                errorMessage = null
                step = OnboardingStep.CREATE_PRIMARY
            }
            OnboardingStep.CREATE_PRIMARY -> {
                if (currentInput.length !in 4..12) {
                    errorMessage = "Enter between 4 and 12 digits."
                    return
                }
                primaryPin = currentInput
                currentInput = ""
                errorMessage = null
                step = OnboardingStep.CONFIRM_PRIMARY
            }
            OnboardingStep.CONFIRM_PRIMARY -> {
                if (currentInput != primaryPin) {
                    errorMessage = "PIN entries do not match. Try again."
                    currentInput = ""
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    return
                }
                currentInput = ""
                errorMessage = null
                step = OnboardingStep.OPTIONAL_DECOY
            }
            OnboardingStep.OPTIONAL_DECOY -> {
                if (currentInput.isEmpty()) {
                    completeSetup(decoy = null)
                    return
                }
                if (currentInput.length !in 4..12) {
                    errorMessage = "Decoy PIN must be 4 to 12 digits."
                    return
                }
                if (currentInput == primaryPin) {
                    errorMessage = "Decoy PIN must differ from primary PIN."
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    return
                }
                completeSetup(decoy = currentInput)
            }
            OnboardingStep.READY -> onFinish()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Lightweight inline header (zero TopAppBar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (step == OnboardingStep.CREATE_PRIMARY ||
                        step == OnboardingStep.CONFIRM_PRIMARY ||
                        step == OnboardingStep.OPTIONAL_DECOY
                    ) {
                        IconButton(
                            onClick = ::navigateBack,
                            modifier = Modifier.testTag("onboarding_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    OnboardingStepIndicator(
                        totalSteps = 5,
                        currentIndex = step.index,
                        reducedMotion = reducedMotion,
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(MotionSpecs.fastFade(true)) togetherWith
                                fadeOut(MotionSpecs.fastFade(true))
                        } else {
                            val forward = targetState.index >= initialState.index
                            (fadeIn(MotionSpecs.emphasizedEnter(false)) +
                                slideInHorizontally(MotionSpecs.emphasizedSlideOffset(false)) { w ->
                                    if (forward) w / 4 else -w / 4
                                }) togetherWith
                                (fadeOut(MotionSpecs.fastFade(false)) +
                                    slideOutHorizontally(MotionSpecs.emphasizedSlideOffset(false)) { w ->
                                        if (forward) -w / 5 else w / 5
                                    })
                        }
                    },
                    label = "onboarding_step_transition",
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { activeStep ->
                    when (activeStep) {
                        OnboardingStep.WELCOME -> WelcomeStepContent(
                            onGetStarted = ::submitStep,
                        )
                        OnboardingStep.CREATE_PRIMARY -> PinEntryStepContent(
                            title = "Create Primary PIN",
                            subtitle = "Choose 4 to 12 digits to unlock your private workspace from the calculator.",
                            enteredLength = currentInput.length,
                            errorMessage = errorMessage,
                            primaryButtonLabel = "Next",
                            showSkip = false,
                            confirmEnabled = currentInput.length in 4..12,
                            onDigit = ::appendDigit,
                            onBackspace = ::backspace,
                            onConfirm = ::submitStep,
                            onSkip = {},
                        )
                        OnboardingStep.CONFIRM_PRIMARY -> PinEntryStepContent(
                            title = "Confirm Primary PIN",
                            subtitle = "Re-enter the same digits to verify your code.",
                            enteredLength = currentInput.length,
                            errorMessage = errorMessage,
                            primaryButtonLabel = "Continue",
                            showSkip = false,
                            confirmEnabled = currentInput.length in 4..12,
                            onDigit = ::appendDigit,
                            onBackspace = ::backspace,
                            onConfirm = ::submitStep,
                            onSkip = {},
                        )
                        OnboardingStep.OPTIONAL_DECOY -> PinEntryStepContent(
                            title = "Optional Decoy PIN",
                            subtitle = "Set a second code to open an isolated guest workspace, or skip for now.",
                            enteredLength = currentInput.length,
                            errorMessage = errorMessage,
                            primaryButtonLabel = "Save PIN",
                            showSkip = true,
                            confirmEnabled = currentInput.isEmpty() || currentInput.length in 4..12,
                            onDigit = ::appendDigit,
                            onBackspace = ::backspace,
                            onConfirm = ::submitStep,
                            onSkip = { completeSetup(decoy = null) },
                        )
                        OnboardingStep.READY -> ReadyStepContent(
                            configuredDecoy = configuredDecoy,
                            onOpenCalculator = onFinish,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepIndicator(
    totalSteps: Int,
    currentIndex: Int,
    reducedMotion: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalSteps) { idx ->
            val isActive = idx == currentIndex
            val isCompleted = idx < currentIndex
            val width by animateDpAsState(
                targetValue = if (isActive) 24.dp else 8.dp,
                animationSpec = MotionSpecs.tactileSpring(reducedMotion),
                label = "onboarding_dot_width",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(PillShape)
                    .background(
                        when {
                            isActive -> MaterialTheme.colorScheme.primary
                            isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
            )
        }
    }
}

@Composable
private fun WelcomeStepContent(
    onGetStarted: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Glassmorphic adaptive emblem hero card mirroring the launcher icon
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(108.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Set up your Calculator",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Create a private PIN to unlock your discreet browser, content shield, and media player.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OnboardingFeatureRow(
                        icon = Icons.Rounded.Calculate,
                        title = "Minimalist Calculator",
                        description = "Always opens cleanly as a standard & scientific calculator.",
                    )
                    OnboardingFeatureRow(
                        icon = Icons.Rounded.SwitchAccount,
                        title = "Optional Decoy PIN",
                        description = "Route a second code to an isolated guest workspace.",
                    )
                    OnboardingFeatureRow(
                        icon = Icons.Rounded.Shield,
                        title = "Offline & Encrypted",
                        description = "PINs are salted and hashed locally with zero cloud sync.",
                    )
                }
            }
        }

        Button(
            onClick = onGetStarted,
            shape = PillShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp)
                .height(54.dp)
                .testTag("onboarding_get_started_button"),
        ) {
            Text(
                text = "Set Up PIN",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PinEntryStepContent(
    title: String,
    subtitle: String,
    enteredLength: Int,
    errorMessage: String?,
    primaryButtonLabel: String,
    showSkip: Boolean,
    confirmEnabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                val slots = enteredLength.coerceIn(4, 12)
                Row(
                    modifier = Modifier
                        .heightIn(min = 24.dp)
                        .testTag("onboarding_pin_dots"),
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

                Text(
                    text = "$enteredLength / 12 digits",
                    style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("onboarding_pin_error"),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OnboardingKeypad(
                confirmEnabled = confirmEnabled,
                onDigit = onDigit,
                onBackspace = onBackspace,
                onConfirm = onConfirm,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showSkip) {
                    FilledTonalButton(
                        onClick = onSkip,
                        shape = PillShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_skip_decoy_button"),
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
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    shape = PillShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("onboarding_next_button"),
                ) {
                    Text(
                        text = primaryButtonLabel,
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
private fun OnboardingKeypad(
    confirmEnabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit,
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
                            .height(56.dp)
                            .testTag("onboarding_digit_$digit"),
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
                    .height(56.dp)
                    .testTag("onboarding_backspace"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete digit",
                        modifier = Modifier.size(22.dp),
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
                    .height(56.dp)
                    .testTag("onboarding_digit_0"),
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
                    .height(56.dp)
                    .testTag("onboarding_keypad_confirm"),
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

@Composable
private fun ReadyStepContent(
    configuredDecoy: Boolean,
    onOpenCalculator: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(84.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "You're all set",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (configuredDecoy) {
                        "Your Primary and Decoy PINs are encrypted and saved on this device."
                    } else {
                        "Your Primary PIN is encrypted and saved on this device."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "How to unlock",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Type your PIN directly into the Calculator and tap = to enter your private workspace.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "You can also long-press AC or tap the readout 5 times, or update PINs anytime from Security & PIN inside your workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(
            onClick = onOpenCalculator,
            shape = PillShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp)
                .height(54.dp)
                .testTag("onboarding_finish_button"),
        ) {
            Text(
                text = "Open Calculator",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
