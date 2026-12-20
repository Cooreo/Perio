package com.perio.app

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.perio.app.ui.calendar.CalendarScreen
import com.perio.app.ui.components.FloatingBottomNav
import com.perio.app.ui.components.GradientBackground
import com.perio.app.ui.components.PerioTab
import com.perio.app.ui.detail.DetailScreen
import com.perio.app.ui.home.HomeScreen
import com.perio.app.ui.log.LogScreen
import com.perio.app.ui.onboarding.OnboardingScreen
import com.perio.app.ui.prompt.PeriodPromptOverlay
import com.perio.app.ui.settings.SettingsScreen
import com.perio.app.ui.theme.PerioEasing
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioTheme
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion
import com.perio.app.ui.update.UpdateOverlay
import com.perio.app.ui.update.UpdateUiState

private enum class MainDestination {
    HOME,
    DETAIL,
    CALENDAR,
    LOG,
    SETTINGS,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PerioApp(
    viewModel: PerioViewModel,
    introGeneration: Int,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showPeriodPrompt by viewModel.showPeriodPrompt.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
    val updateCheckMessage by viewModel.updateCheckMessage.collectAsStateWithLifecycle()

    PerioTheme(themeMode = uiState.stored.themeMode) {
        val colors = PerioThemeTokens.colors
        val reducedMotion = rememberReducedMotion()
        var currentTab by rememberSaveable { mutableStateOf(PerioTab.HOME) }
        var showDetail by rememberSaveable { mutableStateOf(false) }

        val activeOverlay = showPeriodPrompt || updateUiState !is UpdateUiState.Hidden
        val isOnLightSurface = !colors.isDark &&
            !activeOverlay &&
            uiState.stored.isLoaded &&
            uiState.stored.onboardingCompleted &&
            (showDetail || currentTab != PerioTab.HOME)

        // Keep edge-to-edge status & nav bar icon contrast crisp on every screen
        val view = LocalView.current
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(activity.window, view)
            insetsController.isAppearanceLightStatusBars = isOnLightSurface
            insetsController.isAppearanceLightNavigationBars = !colors.isDark && !activeOverlay
        }

        if (!uiState.stored.isLoaded) {
            // Instant blue gradient matching the window launch background — zero flicker.
            GradientBackground {}
            return@PerioTheme
        }

        if (!uiState.stored.onboardingCompleted) {
            OnboardingScreen(
                today = uiState.today,
                onSkipAllWithDefaults = viewModel::skipOnboardingWithDefaults,
                onComplete = viewModel::completeOnboarding,
            )
            return@PerioTheme
        }

        val destination = when {
            showDetail -> MainDestination.DETAIL
            currentTab == PerioTab.HOME -> MainDestination.HOME
            currentTab == PerioTab.CALENDAR -> MainDestination.CALENDAR
            currentTab == PerioTab.LOG -> MainDestination.LOG
            else -> MainDestination.SETTINGS
        }

        BackHandler(enabled = showDetail || activeOverlay) {
            when {
                updateUiState !is UpdateUiState.Hidden && updateUiState !is UpdateUiState.Downloading -> {
                    viewModel.dismissUpdateOverlay()
                }
                showPeriodPrompt -> viewModel.dismissPeriodPrompt()
                showDetail -> showDetail = false
            }
        }

        val backdropBlurModifier = if (activeOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(18.dp)
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Main tabbed & shared-element shell
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropBlurModifier),
            ) {
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            val duration = if (reducedMotion) 0 else PerioMotion.MEDIUM_MS
                            fadeIn(tween(duration, easing = PerioEasing)) togetherWith
                                fadeOut(tween(duration / 2, easing = PerioEasing))
                        },
                        label = "mainDestination",
                    ) { target ->
                        when (target) {
                            MainDestination.HOME -> HomeScreen(
                                userName = uiState.stored.userName,
                                today = uiState.today,
                                records = uiState.stored.records,
                                prediction = uiState.prediction,
                                introGeneration = introGeneration,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent,
                                onIntroFinished = { viewModel.onHomeIntroFinished(introGeneration) },
                                onBubbleClick = { showDetail = true },
                                onCalendarIconClick = { currentTab = PerioTab.CALENDAR },
                                onToggleMainPeriodAction = viewModel::toggleMainPeriodAction,
                            )

                            MainDestination.DETAIL -> DetailScreen(
                                today = uiState.today,
                                prediction = uiState.prediction,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent,
                                onBack = { showDetail = false },
                            )

                            MainDestination.CALENDAR -> CalendarScreen(
                                today = uiState.today,
                                records = uiState.stored.records,
                                prediction = uiState.prediction,
                                onToggleDay = viewModel::toggleCalendarDay,
                            )

                            MainDestination.LOG -> LogScreen(
                                today = uiState.today,
                                records = uiState.stored.records,
                                prediction = uiState.prediction,
                                onLogPeriodStart = viewModel::logPeriodStart,
                                onLogPeriodEnd = viewModel::logPeriodEnd,
                                onToggleDay = viewModel::toggleCalendarDay,
                            )

                            MainDestination.SETTINGS -> SettingsScreen(
                                today = uiState.today,
                                records = uiState.stored.records,
                                manualCycleLength = uiState.stored.manualCycleLength,
                                computedCycleLength = uiState.prediction.averageCycleLength,
                                periodPromptEnabled = uiState.stored.periodPromptEnabled,
                                themeMode = uiState.stored.themeMode,
                                updateCheckMessage = updateCheckMessage,
                                isCheckingUpdates = isCheckingUpdates,
                                onSetManualCycleLength = viewModel::setManualCycleLength,
                                onSetPeriodPromptEnabled = viewModel::setPeriodPromptEnabled,
                                onSetThemeMode = viewModel::setThemeMode,
                                onUpsertRecord = viewModel::upsertRecord,
                                onDeleteRecord = viewModel::deleteRecord,
                                onExportJson = viewModel::exportDataJson,
                                onDeleteAllData = {
                                    showDetail = false
                                    currentTab = PerioTab.HOME
                                    viewModel.deleteAllData()
                                },
                                onCheckForUpdates = viewModel::manualCheckForUpdates,
                            )
                        }
                    }
                }

                // Floating black pill navigation (hidden on Detail screen)
                AnimatedVisibility(
                    visible = !showDetail,
                    enter = fadeIn(PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion)),
                    exit = fadeOut(PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion)),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    FloatingBottomNav(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            showDetail = false
                            currentTab = tab
                        },
                    )
                }
            }

            // "Are you on your period?" overlay
            AnimatedVisibility(
                visible = showPeriodPrompt,
                enter = fadeIn(PerioMotion.spec(PerioMotion.MEDIUM_MS, reducedMotion = reducedMotion)),
                exit = fadeOut(PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion)),
            ) {
                PeriodPromptOverlay(
                    today = uiState.today,
                    onStartedToday = viewModel::answerPromptStartedToday,
                    onStartedEarlier = viewModel::answerPromptStartedEarlier,
                    onNotRightNow = viewModel::dismissPeriodPrompt,
                    onDismiss = viewModel::dismissPeriodPrompt,
                )
            }

            // In-app auto-update overlay
            AnimatedVisibility(
                visible = updateUiState !is UpdateUiState.Hidden,
                enter = fadeIn(PerioMotion.spec(PerioMotion.MEDIUM_MS, reducedMotion = reducedMotion)),
                exit = fadeOut(PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion)),
            ) {
                UpdateOverlay(
                    state = updateUiState,
                    updateManager = viewModel.updateManager,
                    onConfirmUpdate = viewModel::confirmUpdate,
                    onPermissionResultReturned = viewModel::onInstallPermissionReturned,
                    onDismiss = viewModel::dismissUpdateOverlay,
                )
            }
        }
    }
}
