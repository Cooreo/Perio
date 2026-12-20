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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.perio.app.ui.log.QuickLogSheet
import com.perio.domain.model.BubbleStatus
import kotlinx.coroutines.launch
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
        LaunchedEffect(uiState.stored.isLoaded, uiState.today, uiState.prediction.averagePeriodLength) {
            if (uiState.stored.isLoaded) viewModel.reconcilePeriods(uiState.today, uiState.prediction.averagePeriodLength)
        }
        val colors = PerioThemeTokens.colors
        val reducedMotion = rememberReducedMotion()
        val snackbarHostState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        val showLogUndo: (String) -> Unit = { message ->
            coroutineScope.launch {
                if (snackbarHostState.showSnackbar(message, actionLabel = "Undo") == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastPeriodChange()
                }
            }
        }
        var currentTab by rememberSaveable { mutableStateOf(PerioTab.HOME) }
        var showDetail by rememberSaveable { mutableStateOf(false) }
        var showQuickLog by rememberSaveable { mutableStateOf(false) }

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
            currentTab == PerioTab.LOG -> MainDestination.HOME
            else -> MainDestination.SETTINGS
        }

        BackHandler(enabled = showDetail || activeOverlay || showQuickLog) {
            when {
                updateUiState !is UpdateUiState.Hidden && updateUiState !is UpdateUiState.Downloading -> {
                    viewModel.dismissUpdateOverlay()
                }
                showPeriodPrompt -> viewModel.dismissPeriodPrompt()
                showQuickLog -> {
                    showQuickLog = false
                    if (currentTab == PerioTab.LOG) currentTab = PerioTab.HOME
                }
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
                                onBubbleClick = {
                                    if (uiState.prediction.status is BubbleStatus.NoData) showQuickLog = true else showDetail = true
                                },
                                onCalendarIconClick = { currentTab = PerioTab.CALENDAR },
                                onToggleMainPeriodAction = {
                                    val message = if (uiState.prediction.isCurrentlyOnPeriod) "Period ended" else "Period started"
                                    viewModel.toggleMainPeriodAction()
                                    showLogUndo(message)
                                },
                                onShowQuickLog = { showQuickLog = true },
                                onToggleCalendarDay = { date ->
                                    viewModel.toggleCalendarDay(date)
                                    showLogUndo("Period day updated")
                                },
                            )

                            MainDestination.DETAIL -> DetailScreen(
                                today = uiState.today,
                                prediction = uiState.prediction,
                                records = uiState.stored.records,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent,
                                onBack = { showDetail = false },
                                onQuickLog = { showDetail = false; showQuickLog = true },
                            )

                            MainDestination.CALENDAR -> CalendarScreen(
                                today = uiState.today,
                                records = uiState.stored.records,
                                prediction = uiState.prediction,
                                onToggleDay = viewModel::toggleCalendarDay,
                                onAddPeriod = viewModel::addPeriodRange,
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
                            if (tab == PerioTab.LOG) {
                                currentTab = PerioTab.LOG
                                showQuickLog = true
                            } else {
                                showQuickLog = false
                                currentTab = tab
                            }
                        },
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 104.dp),
            )

            if (showQuickLog) {
                QuickLogSheet(
                    today = uiState.today,
                    records = uiState.stored.records,
                    dayLogs = uiState.stored.dayLogs,
                    predictedNextDate = uiState.prediction.predictedNextStart,
                    predictedEndDate = uiState.prediction.activePeriod?.startDate?.plusDays((uiState.prediction.averagePeriodLength - 1).toLong()),
                    onStart = viewModel::logPeriodStart,
                    onEnd = viewModel::logPeriodEnd,
                    onFlow = viewModel::setDayFlow,
                    onLogMessage = showLogUndo,
                    onDismiss = {
                        showQuickLog = false
                        if (currentTab == PerioTab.LOG) currentTab = PerioTab.HOME
                    },
                )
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
                    ongoingDay = uiState.prediction.activePeriod?.let {
                        java.time.temporal.ChronoUnit.DAYS.between(it.startDate, uiState.today).toInt() + 1
                    },
                    averagePeriodLength = uiState.prediction.averagePeriodLength,
                    missedDays = uiState.prediction.activePeriod?.let { active ->
                        val lastAsked = uiState.stored.lastPromptDate ?: active.startDate
                        java.time.temporal.ChronoUnit.DAYS.between(lastAsked, uiState.today).toInt()
                    } ?: 0,
                    onStillGoing = viewModel::answerPromptContinued,
                    onEnded = viewModel::answerPromptEnded,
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
