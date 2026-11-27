package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.PeaceBubblesViewModel
import com.example.ui.theme.DeepSlateInk
import com.example.ui.theme.MutedSlateInk
import com.example.ui.theme.SoftGlassBorder
import com.example.ui.theme.SoftGlassSurface

@Composable
fun PeaceBubblesScreen(
    viewModel: PeaceBubblesViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Drive smooth 60fps simulation loop while active
    LaunchedEffect(uiState.isAppInBackground, uiState.isUserPaused, uiState.isWelcomeScreen) {
        if (uiState.isAppInBackground) return@LaunchedEffect
        if (!uiState.isWelcomeScreen && uiState.isUserPaused) return@LaunchedEffect

        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.advanceFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Back button during play returns smoothly to welcome screen
    BackHandler(enabled = !uiState.isWelcomeScreen) {
        if (uiState.isSettingsOpen) {
            viewModel.setSettingsOpen(false)
        } else {
            viewModel.returnToWelcome()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Dreamy shifting pastel gradient backdrop
        DreamyBackground(
            themeStyle = uiState.settings.themeStyle,
            isPaused = uiState.isSimulationPaused,
            reducedMotion = uiState.effectiveReducedMotion,
        )

        // 2. Floating soap bubbles, trailing stardust, pop ripples, particles, and revealed words
        SoapBubbleCanvas(
            bubbles = uiState.bubbles,
            stardustParticles = uiState.stardustParticles,
            popEffects = if (uiState.isWelcomeScreen) emptyList() else uiState.popEffects,
            revealedWords = if (uiState.isWelcomeScreen) emptyList() else uiState.revealedWords,
            focusedBubbleId = uiState.focusedBubbleId,
            showWordsClearly = uiState.settings.showWordsClearly,
            reducedMotion = uiState.effectiveReducedMotion,
            isInteractive = !uiState.isWelcomeScreen && !uiState.isSimulationPaused,
            onCanvasSized = viewModel::updateCanvasSize,
            onPopBubble = viewModel::popBubble,
            onBubbleFocusChanged = viewModel::setFocusedBubble,
        )

        // 3. Play screen discreet controls & understated footer
        AnimatedVisibility(
            visible = !uiState.isWelcomeScreen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassControlButton(
                            onClick = viewModel::returnToWelcome,
                            testTag = "back_welcome_button",
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_welcome),
                                tint = DeepSlateInk,
                            )
                        }

                        GlassControlButton(
                            onClick = viewModel::toggleUserPause,
                            testTag = "pause_toggle_button",
                        ) {
                            Icon(
                                imageVector = if (uiState.isUserPaused) {
                                    Icons.Outlined.PlayArrow
                                } else {
                                    Icons.Outlined.Pause
                                },
                                contentDescription = stringResource(
                                    if (uiState.isUserPaused) R.string.cd_resume else R.string.cd_pause
                                ),
                                tint = DeepSlateInk,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DailyHeartBadge(
                            streakState = uiState.streakState,
                            reducedMotion = uiState.effectiveReducedMotion,
                        )

                        GlassControlButton(
                            onClick = { viewModel.setSettingsOpen(true) },
                            testTag = "play_settings_button",
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = DeepSlateInk,
                            )
                        }
                    }
                }

                // Gentle paused badge centered when paused
                AnimatedVisibility(
                    visible = uiState.isUserPaused,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Surface(
                        onClick = viewModel::toggleUserPause,
                        shape = RoundedCornerShape(28.dp),
                        color = SoftGlassSurface,
                        border = BorderStroke(1.dp, SoftGlassBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("paused_badge"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.paused_badge),
                                style = MaterialTheme.typography.headlineMedium,
                                color = DeepSlateInk,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.resume_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlateInk,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Understated PeaceGrooves footer
                Text(
                    text = stringResource(R.string.footer_brand),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlateInk.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp),
                )
            }
        }

        // 4. Welcome screen overlay
        AnimatedVisibility(
            visible = uiState.isWelcomeScreen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            WelcomeOverlay(
                dailyAffirmation = uiState.dailyAffirmation,
                streakState = uiState.streakState,
                reducedMotion = uiState.effectiveReducedMotion,
                onBegin = viewModel::beginSession,
                onOpenSettings = { viewModel.setSettingsOpen(true) },
            )
        }

        // 5. Settings bottom sheet
        if (uiState.isSettingsOpen) {
            SettingsSheet(
                settings = uiState.settings,
                systemReducedMotion = uiState.systemReducedMotion,
                onDismiss = { viewModel.setSettingsOpen(false) },
                onBubbleTonesChanged = viewModel::setBubbleTonesEnabled,
                onBubbleToneVolumeChanged = viewModel::setBubbleToneVolume,
                onAmbientSoundChanged = viewModel::setAmbientSoundEnabled,
                onAmbientVolumeChanged = viewModel::setAmbientVolume,
                onAmbientSoundscapeChanged = viewModel::setAmbientSoundscape,
                onBubbleSpeedChanged = viewModel::setBubbleSpeed,
                onShowWordsClearlyChanged = viewModel::setShowWordsClearly,
                onReducedMotionChanged = viewModel::setReducedMotion,
                onHapticFeedbackChanged = viewModel::setHapticFeedbackEnabled,
                onThemeStyleChanged = viewModel::setThemeStyle,
            )
        }
    }
}

@Composable
private fun GlassControlButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = SoftGlassSurface,
        border = BorderStroke(1.dp, SoftGlassBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
            content = content,
        )
    }
}
