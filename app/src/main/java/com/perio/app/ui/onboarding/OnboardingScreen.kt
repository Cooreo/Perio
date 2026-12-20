package com.perio.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.DashedFeatureChip
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.DashedPillTextField
import com.perio.app.ui.components.GradientBackground
import com.perio.app.ui.components.PerioDatePickerDialog
import com.perio.app.ui.components.PerioIcons
import com.perio.app.ui.components.PrimaryButton
import com.perio.app.ui.components.SecondaryTextButton
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioEasing
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion
import com.perio.app.ui.theme.serifHeadline
import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private enum class OnboardingDatePickerTarget {
    PAST_START_0, PAST_END_0,
    PAST_START_1, PAST_END_1,
    PAST_START_2, PAST_END_2,
    ACTIVE_START,
}

@Composable
fun OnboardingScreen(
    today: LocalDate,
    onSkipAllWithDefaults: () -> Unit,
    onComplete: (
        userName: String,
        pastPeriods: List<Pair<LocalDate, LocalDate?>>,
        activePeriodStart: LocalDate?,
    ) -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    var step by remember { mutableIntStateOf(0) }
    var userName by remember { mutableStateOf("") }

    // 3 optional past periods: Pair(startDate, endDate)
    val pastStarts = remember { mutableStateListOf<LocalDate?>(null, null, null) }
    val pastEnds = remember { mutableStateListOf<LocalDate?>(null, null, null) }

    // Step 3: currently on period?
    var isOnPeriodNow by remember { mutableStateOf<Boolean?>(null) }
    var activeStartSelection by remember { mutableStateOf<LocalDate?>(null) }
    var activeStartChoice by remember { mutableStateOf<String?>(null) } // "today", "yesterday", "custom"

    var pickerTarget by remember { mutableStateOf<OnboardingDatePickerTarget?>(null) }

    val validation = remember(
        pastStarts[0], pastStarts[1], pastStarts[2],
        pastEnds[0], pastEnds[1], pastEnds[2],
        today,
    ) {
        CyclePredictor.validateOnboardingPeriods(
            entries = listOf(
                pastStarts[0] to pastEnds[0],
                pastStarts[1] to pastEnds[1],
                pastStarts[2] to pastEnds[2],
            ),
            today = today,
        )
    }

    if (step == 0) {
        WelcomeStep(
            reducedMotion = reducedMotion,
            onGetStarted = { step = 1 },
            onSkipAll = onSkipAllWithDefaults,
        )
    } else {
        GradientBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                SegmentedStepProgress(
                    currentStep = step,
                    totalSteps = 4,
                    onBack = { if (step > 1) step -= 1 else step = 0 },
                )

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        val forward = targetState > initialState
                        val duration = if (reducedMotion) 0 else PerioMotion.MEDIUM_MS
                        if (forward) {
                            (fadeIn(tween(duration, easing = PerioEasing)) +
                                slideInHorizontally(tween(duration, easing = PerioEasing)) { it / 8 }) togetherWith
                                (fadeOut(tween(duration / 2, easing = PerioEasing)) +
                                    slideOutHorizontally(tween(duration, easing = PerioEasing)) { -it / 8 })
                        } else {
                            (fadeIn(tween(duration, easing = PerioEasing)) +
                                slideInHorizontally(tween(duration, easing = PerioEasing)) { -it / 8 }) togetherWith
                                (fadeOut(tween(duration / 2, easing = PerioEasing)) +
                                    slideOutHorizontally(tween(duration, easing = PerioEasing)) { it / 8 })
                        }
                    },
                    label = "onboardingStep",
                ) { activeStep ->
                    when (activeStep) {
                        1 -> NameStep(
                            name = userName,
                            onNameChange = { userName = it.take(32) },
                            onContinue = { step = 2 },
                            onSkip = {
                                userName = ""
                                step = 2
                            },
                        )

                        3 -> PastPeriodsStep(
                            starts = pastStarts,
                            ends = pastEnds,
                            validationMessage = if (validation.isValid) null else validation.message,
                            today = today,
                            onSelectStart = { index, date ->
                                pastStarts[index] = date
                                pastEnds[index] = null
                            },
                            onSelectEnd = { index, date -> pastEnds[index] = date },
                            onClearIndex = { index ->
                                pastStarts[index] = null
                                pastEnds[index] = null
                            },
                            canContinue = validation.isValid,
                            onContinue = { step = 4 },
                            onSkip = {
                                for (i in 0..2) {
                                    pastStarts[i] = null
                                    pastEnds[i] = null
                                }
                                step = 4
                            },
                        )

                        2 -> RightNowStep(
                            isOnPeriod = isOnPeriodNow,
                            selectedChoice = activeStartChoice,
                            selectedDate = activeStartSelection,
                            reducedMotion = reducedMotion,
                            onSelectOnPeriod = { onPeriod ->
                                isOnPeriodNow = onPeriod
                                if (!onPeriod) {
                                    activeStartChoice = null
                                    activeStartSelection = null
                                }
                            },
                            onSelectStartChoice = { choice ->
                                activeStartChoice = choice
                                when (choice) {
                                    "today" -> activeStartSelection = today
                                    "yesterday" -> activeStartSelection = today.minusDays(1)
                                    "custom" -> pickerTarget = OnboardingDatePickerTarget.ACTIVE_START
                                }
                            },
                            onContinue = { step = 3 },
                        )

                        else -> {
                            val activeStart = if (isOnPeriodNow == true) activeStartSelection else null
                            val onboardingRecords = buildList {
                                pastStarts.forEachIndexed { index, start ->
                                    if (start != null) add(PeriodRecord(index + 1L, start, pastEnds[index]))
                                }
                                if (activeStart != null && none { it.startDate == activeStart }) add(PeriodRecord(10L, activeStart))
                            }
                            val nextEstimate = if (onboardingRecords.size >= 2) {
                                CyclePredictor.predict(onboardingRecords, today).predictedNextStart
                            } else null
                            AllSetStep(
                            reducedMotion = reducedMotion,
                            summaryText = nextEstimate?.let { "We'll predict your next period around ${DateFormatters.formatFullDate(it)}." },
                            onFinish = {
                                val collectedPast = (0..2).mapNotNull { idx ->
                                    pastStarts[idx]?.let { start -> start to pastEnds[idx] }
                                }
                                val activeStart = if (isOnPeriodNow == true) activeStartSelection else null
                                onComplete(userName.trim(), collectedPast, activeStart)
                            },
                            )
                        }
                    }
                }
            }
        }
    }

    // Shared clean Material 3 DatePickerDialog for Steps 2 & 3
    pickerTarget?.let { target ->
        val (initialDate, minDate, maxDate) = when (target) {
            OnboardingDatePickerTarget.PAST_START_0 -> Triple(pastStarts[0] ?: today.minusDays(28), null, today)
            OnboardingDatePickerTarget.PAST_START_1 -> Triple(
                pastStarts[1] ?: (pastStarts[0]?.minusDays(28) ?: today.minusDays(56)),
                null,
                today,
            )
            OnboardingDatePickerTarget.PAST_START_2 -> Triple(
                pastStarts[2] ?: (pastStarts[1]?.minusDays(28) ?: today.minusDays(84)),
                null,
                today,
            )
            OnboardingDatePickerTarget.PAST_END_0 -> Triple(
                pastEnds[0] ?: (pastStarts[0]?.plusDays(4)?.let { if (it.isAfter(today)) today else it } ?: today),
                pastStarts[0],
                today,
            )
            OnboardingDatePickerTarget.PAST_END_1 -> Triple(
                pastEnds[1] ?: (pastStarts[1]?.plusDays(4)?.let { if (it.isAfter(today)) today else it } ?: today),
                pastStarts[1],
                today,
            )
            OnboardingDatePickerTarget.PAST_END_2 -> Triple(
                pastEnds[2] ?: (pastStarts[2]?.plusDays(4)?.let { if (it.isAfter(today)) today else it } ?: today),
                pastStarts[2],
                today,
            )
            OnboardingDatePickerTarget.ACTIVE_START -> Triple(
                activeStartSelection ?: today.minusDays(2),
                today.minusDays(14),
                today,
            )
        }

        PerioDatePickerDialog(
            initialDate = initialDate,
            minDate = minDate,
            maxDate = maxDate,
            onDateSelected = { chosen ->
                when (target) {
                    OnboardingDatePickerTarget.PAST_START_0 -> {
                        pastStarts[0] = chosen
                        if (pastEnds[0]?.isBefore(chosen) == true) pastEnds[0] = null
                    }
                    OnboardingDatePickerTarget.PAST_START_1 -> {
                        pastStarts[1] = chosen
                        if (pastEnds[1]?.isBefore(chosen) == true) pastEnds[1] = null
                    }
                    OnboardingDatePickerTarget.PAST_START_2 -> {
                        pastStarts[2] = chosen
                        if (pastEnds[2]?.isBefore(chosen) == true) pastEnds[2] = null
                    }
                    OnboardingDatePickerTarget.PAST_END_0 -> pastEnds[0] = chosen
                    OnboardingDatePickerTarget.PAST_END_1 -> pastEnds[1] = chosen
                    OnboardingDatePickerTarget.PAST_END_2 -> pastEnds[2] = chosen
                    OnboardingDatePickerTarget.ACTIVE_START -> {
                        activeStartSelection = chosen
                        activeStartChoice = "custom"
                    }
                }
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null },
        )
    }
}

@Composable
private fun SegmentedStepProgress(
    currentStep: Int,
    totalSteps: Int,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = PerioIcons.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (segment in 1..totalSteps) {
                val active = segment <= currentStep
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) Color.White else Color.White.copy(alpha = 0.28f),
                        ),
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// Screen 0 — Welcome (white background)
// -------------------------------------------------------------------------

@Composable
private fun WelcomeStep(
    reducedMotion: Boolean,
    onGetStarted: () -> Unit,
    onSkipAll: () -> Unit,
) {
    val colors = PerioThemeTokens.colors

    val row1 = remember {
        listOf(
            "Private by design" to PerioIcons.Lock,
            "No accounts" to PerioIcons.Shield,
            "Works offline" to PerioIcons.DevicePhone,
            "Zero trackers" to PerioIcons.Check,
        )
    }
    val row2 = remember {
        listOf(
            "Smart predictions" to PerioIcons.Sparkles,
            "Gentle reminders" to PerioIcons.Bell,
            "Your data stays here" to PerioIcons.Lock,
            "Calm & uncluttered" to PerioIcons.Drop,
        )
    }
    val row3 = remember {
        listOf(
            "One-tap logging" to PerioIcons.Tap,
            "No ads ever" to PerioIcons.Shield,
            "Export anytime" to PerioIcons.Download,
            "Fast & lightweight" to PerioIcons.Sparkles,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier.padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = serifHeadline(
                    prefix = "Let's make ",
                    italicAccent = "your cycle",
                    suffix = " simple",
                ),
                color = colors.textPrimary,
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 46.sp,
                lineHeight = 50.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Private. On your device. Gentle predictions.",
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Three slowly auto-scrolling marquee rows in alternating directions with edge fades
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AutoScrollingChipRow(
                items = row1,
                reverseDirection = false,
                durationMillis = 28000,
                reducedMotion = reducedMotion,
            )
            AutoScrollingChipRow(
                items = row2,
                reverseDirection = true,
                durationMillis = 32000,
                reducedMotion = reducedMotion,
            )
            AutoScrollingChipRow(
                items = row3,
                reverseDirection = false,
                durationMillis = 26000,
                reducedMotion = reducedMotion,
            )
        }

        Spacer(modifier = Modifier.weight(1.2f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryButton(
                text = "Get Started",
                onClick = onGetStarted,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SecondaryTextButton(
                text = "I'll set it up later",
                onClick = onSkipAll,
                onGradient = false,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AutoScrollingChipRow(
    items: List<Pair<String, ImageVector>>,
    reverseDirection: Boolean,
    durationMillis: Int,
    reducedMotion: Boolean,
) {
    val colors = PerioThemeTokens.colors
    val infiniteTransition = rememberInfiniteTransition(label = "chipMarquee")
    val fraction by infiniteTransition.animateFloat(
        initialValue = if (reverseDirection) 1f else 0f,
        targetValue = if (reverseDirection) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "chipMarqueeFraction",
    )

    val scrollState = rememberScrollState()
    LaunchedEffect(fraction, reducedMotion) {
        if (!reducedMotion && scrollState.maxValue > 0) {
            val halfSpan = scrollState.maxValue / 2
            scrollState.scrollTo((halfSpan * fraction).toInt())
        }
    }

    val repeated = remember(items) { items + items + items }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState, enabled = false),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(modifier = Modifier.width(12.dp))
            repeated.forEach { (label, icon) ->
                DashedFeatureChip(text = label, icon = icon)
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        // Left & right soft edge fades matching the white/dark surface
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to colors.surface,
                        0.09f to Color.Transparent,
                        0.91f to Color.Transparent,
                        1.0f to colors.surface,
                    ),
                ),
        )
    }
}

// -------------------------------------------------------------------------
// Screen 1 — Name (gradient background, optional)
// -------------------------------------------------------------------------

@Composable
private fun NameStep(
    name: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(0.7f))

        Text(
            text = serifHeadline(prefix = "What should we ", italicAccent = "call you?"),
            color = Color.White,
            fontFamily = InstrumentSerifFontFamily,
            fontSize = 38.sp,
            lineHeight = 42.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Stored only on your device for your greeting.",
            color = Color.White.copy(alpha = 0.72f),
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(34.dp))

        DashedPillTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = "Your first name",
            onGradient = true,
            onDone = onContinue,
        )

        Spacer(modifier = Modifier.weight(1.2f))

        PrimaryButton(
            text = "Continue",
            onClick = onContinue,
        )
        Spacer(modifier = Modifier.height(6.dp))
        SecondaryTextButton(
            text = "Skip",
            onClick = onSkip,
            onGradient = true,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

// -------------------------------------------------------------------------
// Screen 2 — Your last 3 periods (gradient background)
// -------------------------------------------------------------------------

@Composable
private fun PastPeriodsStep(
    starts: List<LocalDate?>,
    ends: List<LocalDate?>,
    validationMessage: String?,
    today: LocalDate,
    onSelectStart: (Int, LocalDate) -> Unit,
    onSelectEnd: (Int, LocalDate) -> Unit,
    onClearIndex: (Int) -> Unit,
    canContinue: Boolean,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today).minusMonths(1)) }
    val selectedStart = starts.getOrNull(currentIndex)
    val selectedEnd = ends.getOrNull(currentIndex)
    val currentStepValid = canContinue && selectedStart != null && selectedEnd != null
    val labels = listOf("Period 1", "Period 2", "Period 3")

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = serifHeadline(prefix = "When did your ", italicAccent = "last period", suffix = " start?"),
                color = Color.White,
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text("Approximate is fine. Choose a start day, then an end day.", color = Color.White.copy(alpha = 0.90f), fontFamily = InterFontFamily, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    val range = if (starts[index] != null && ends[index] != null) {
                        "${DateFormatters.formatShortDate(starts[index]!!)} to ${DateFormatters.formatShortDate(ends[index]!!)}"
                    } else label
                    DashedPill(
                        text = range,
                        selected = currentIndex == index,
                        onGradient = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            currentIndex = index
                            visibleMonth = YearMonth.from(starts[index] ?: today.minusMonths(index.toLong() + 1))
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).clickable { visibleMonth = visibleMonth.minusMonths(1) }, contentAlignment = Alignment.Center) {
                        Text("‹", color = Color(0xFF0E0E10), fontSize = 24.sp)
                    }
                    Text(DateFormatters.formatMonthYear(visibleMonth), color = Color(0xFF0E0E10), fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).clickable { if (visibleMonth < YearMonth.from(today)) visibleMonth = visibleMonth.plusMonths(1) }, contentAlignment = Alignment.Center) {
                        Text("›", color = Color(0xFF0E0E10), fontSize = 24.sp)
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                        Text(label, color = Color(0xFF626A77), fontFamily = InterFontFamily, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val first = visibleMonth.atDay(1)
                val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
                val rows = (leading + visibleMonth.lengthOfMonth() + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(rows) { row ->
                        Row(Modifier.fillMaxWidth()) {
                            repeat(7) { col ->
                                val day = row * 7 + col - leading + 1
                                if (day in 1..visibleMonth.lengthOfMonth()) {
                                    val date = visibleMonth.atDay(day)
                                    val insideRange = selectedStart != null && selectedEnd != null && !date.isBefore(selectedStart) && !date.isAfter(selectedEnd)
                                    val selected = date == selectedStart || date == selectedEnd
                                    Box(
                                        modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape)
                                            .background(if (insideRange || selected) PerioThemeTokens.colors.periodRose else Color.Transparent)
                                            .clickable(enabled = !date.isAfter(today)) {
                                                if (selectedStart == null || selectedEnd != null || date.isBefore(selectedStart)) {
                                                    onSelectStart(currentIndex, date)
                                                } else {
                                                    val length = java.time.temporal.ChronoUnit.DAYS.between(selectedStart, date).toInt() + 1
                                                    if (length <= 15) {
                                                        onSelectEnd(currentIndex, date)
                                                        if (currentIndex < 2) {
                                                            currentIndex += 1
                                                            visibleMonth = visibleMonth.minusMonths(1)
                                                        }
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("$day", color = if (insideRange || selected) Color.White else Color(0xFF0E0E10), fontFamily = InterFontFamily, fontSize = 14.sp)
                                    }
                                } else Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (selectedStart != null) {
                val selectionText = if (selectedEnd != null) "Selected ${DateFormatters.formatDateRange(selectedStart, selectedEnd)}" else "Now choose the last day of this period."
                Text(selectionText, color = Color.White, fontFamily = InterFontFamily, fontSize = 14.sp)
                SecondaryTextButton("Clear this period", onClick = { onClearIndex(currentIndex) }, onGradient = true)
            }
            if (validationMessage != null) {
                Text(validationMessage, color = Color.White, fontFamily = InterFontFamily, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            }
        }
        PrimaryButton(text = "Continue", enabled = currentStepValid, onClick = onContinue)
        Spacer(Modifier.height(4.dp))
        SecondaryTextButton(text = "Skip, use averages", onClick = onSkip, onGradient = true)
        Spacer(Modifier.height(8.dp))
    }
}

// -------------------------------------------------------------------------
// Screen 3 — Right now (gradient background)
// -------------------------------------------------------------------------

@Composable
private fun RightNowStep(
    isOnPeriod: Boolean?,
    selectedChoice: String?,
    selectedDate: LocalDate?,
    reducedMotion: Boolean,
    onSelectOnPeriod: (Boolean) -> Unit,
    onSelectStartChoice: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val canContinue = isOnPeriod == false || (isOnPeriod == true && selectedDate != null)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(0.6f))

        Text(
            text = serifHeadline(prefix = "Are you on your ", italicAccent = "period", suffix = " right now?"),
            color = Color.White,
            fontFamily = InstrumentSerifFontFamily,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(30.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DashedPill(
                text = "Yes",
                selected = isOnPeriod == true,
                onGradient = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSelectOnPeriod(true) },
            )
            DashedPill(
                text = "Not right now",
                selected = isOnPeriod == false,
                onGradient = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSelectOnPeriod(false) },
            )
        }

        AnimatedVisibility(
            visible = isOnPeriod == true,
            enter = fadeIn(PerioMotion.spec(PerioMotion.MEDIUM_MS, reducedMotion = reducedMotion)) +
                expandVertically(PerioMotion.spec(PerioMotion.MEDIUM_MS, reducedMotion = reducedMotion)),
            exit = fadeOut(PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "When did it start?",
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = InstrumentSerifFontFamily,
                    fontSize = 24.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))

                val customLabel = if (selectedChoice == "custom" && selectedDate != null) {
                    DateFormatters.formatShortDate(selectedDate)
                } else {
                    "Pick a date"
                }

                val subOptions = listOf(
                    Triple("today", "Today", 0),
                    Triple("yesterday", "Yesterday", 1),
                    Triple("custom", customLabel, 2),
                )

                subOptions.forEach { (key, label, idx) ->
                    StaggeredReveal(index = idx, reducedMotion = reducedMotion) {
                        DashedPill(
                            text = label,
                            selected = selectedChoice == key,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectStartChoice(key) },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = "Continue",
            enabled = canContinue,
            onClick = onContinue,
        )
        Spacer(modifier = Modifier.height(22.dp))
    }
}

@Composable
private fun StaggeredReveal(
    index: Int,
    reducedMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val offsetYAnim = remember { Animatable(if (reducedMotion) 0f else 18f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay((index * PerioMotion.STAGGER_MS).toLong())
            alphaAnim.animateTo(1f, PerioMotion.spec(PerioMotion.MEDIUM_MS))
        }
    }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay((index * PerioMotion.STAGGER_MS).toLong())
            offsetYAnim.animateTo(0f, PerioMotion.spec(PerioMotion.MEDIUM_MS))
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value
        },
    ) {
        content()
    }
}

// -------------------------------------------------------------------------
// Screen 4 — All set (gradient background + glowing mint ring animation)
// -------------------------------------------------------------------------

@Composable
private fun AllSetStep(
    reducedMotion: Boolean,
    summaryText: String?,
    onFinish: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val drawProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1000, easing = PerioEasing),
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(0.7f))

        // Glowing mint ring + soft rising curve drawing itself over ~1 second
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val progress = drawProgress.value
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.39f
                val mint = colors.onboardingMint

                // Soft mint radial aura
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to mint.copy(alpha = 0.36f * progress),
                        0.62f to mint.copy(alpha = 0.14f * progress),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = size.minDimension * 0.50f,
                    ),
                    radius = size.minDimension * 0.50f,
                    center = center,
                )

                // Translucent core circle
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f * progress),
                    radius = radius,
                    center = center,
                )

                // Glowing outer mint ring drawing smoothly clockwise
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)
                val sweep = 360f * progress

                drawArc(
                    color = mint.copy(alpha = 0.32f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = mint,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )

                // Soft rising curve inside the ring
                val curveProgress = ((progress - 0.3f) / 0.7f).coerceIn(0f, 1f)
                if (curveProgress > 0f) {
                    val fullCurve = Path().apply {
                        moveTo(center.x - radius * 0.44f, center.y + radius * 0.18f)
                        cubicTo(
                            center.x - radius * 0.12f, center.y + radius * 0.22f,
                            center.x + radius * 0.04f, center.y - radius * 0.26f,
                            center.x + radius * 0.44f, center.y - radius * 0.22f,
                        )
                    }
                    val measure = PathMeasure()
                    measure.setPath(fullCurve, false)
                    val segment = Path()
                    measure.getSegment(0f, measure.length * curveProgress, segment, true)
                    drawPath(
                        path = segment,
                        color = Color.White,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = serifHeadline(prefix = "You're ", italicAccent = "all set"),
            color = Color.White,
            fontFamily = InstrumentSerifFontFamily,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(14.dp))
        summaryText?.let {
            Text(it, color = Color.White, fontFamily = InterFontFamily, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(modifier = Modifier.height(14.dp))
        }

        val highlights = listOf(
            "Predictions improve with every cycle" to PerioIcons.Sparkles,
            "Everything stays on this device" to PerioIcons.Lock,
            "Log a day in one tap" to PerioIcons.Tap,
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            highlights.forEachIndexed { idx, (text, icon) ->
                StaggeredReveal(index = idx, reducedMotion = reducedMotion) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = text,
                            color = Color.White,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = "Open my cycle",
            onClick = onFinish,
        )
        Spacer(modifier = Modifier.height(22.dp))
    }
}
