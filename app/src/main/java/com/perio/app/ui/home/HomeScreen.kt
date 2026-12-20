package com.perio.app.ui.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.GlassBubble
import com.perio.app.ui.components.GradientBackground
import com.perio.app.ui.components.PerioIcons
import com.perio.app.ui.components.PerioListRow
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioEasing
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion
import com.perio.app.ui.theme.serifHeadline
import com.perio.domain.model.CyclePrediction
import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    userName: String,
    today: LocalDate,
    records: List<PeriodRecord>,
    prediction: CyclePrediction,
    introGeneration: Int,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onIntroFinished: () -> Unit,
    onBubbleClick: () -> Unit,
    onCalendarIconClick: () -> Unit,
    onToggleMainPeriodAction: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val reducedMotion = rememberReducedMotion()

    // Intro animation state (re-runs only when introGeneration increments on fresh cold/warm open)
    val bubbleScale = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0.85f) }
    val bubbleAlpha = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0f) }
    val ringDraw = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0f) }
    val countFraction = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0f) }
    val headerReveal = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0f) }
    val weekReveal = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0f) }
    val sheetReveal = remember(introGeneration) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(introGeneration, reducedMotion) {
        if (reducedMotion) {
            bubbleScale.snapTo(1f)
            bubbleAlpha.snapTo(1f)
            ringDraw.snapTo(1f)
            countFraction.snapTo(1f)
            headerReveal.snapTo(1f)
            weekReveal.snapTo(1f)
            sheetReveal.snapTo(1f)
            onIntroFinished()
        } else {
            val bubbleJob = launch {
                launch {
                    bubbleAlpha.animateTo(1f, tween(450, easing = PerioEasing))
                }
                launch {
                    bubbleScale.animateTo(1f, tween(680, easing = PerioEasing))
                }
                launch {
                    delay(120)
                    ringDraw.animateTo(1f, tween(820, easing = PerioEasing))
                }
                launch {
                    delay(140)
                    countFraction.animateTo(1f, tween(780, easing = PerioEasing))
                }
            }
            launch {
                delay(180)
                headerReveal.animateTo(1f, tween(380, easing = PerioEasing))
            }
            launch {
                delay(240)
                weekReveal.animateTo(1f, tween(380, easing = PerioEasing))
            }
            launch {
                delay(300)
                sheetReveal.animateTo(1f, tween(420, easing = PerioEasing))
            }
            bubbleJob.join()
            onIntroFinished()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = prediction.progress * ringDraw.value,
        animationSpec = PerioMotion.spec(PerioMotion.MEDIUM_MS, reducedMotion = reducedMotion),
        label = "bubbleProgress",
    )

    val bubblePages = remember(prediction) {
        listOf(
            BubbleContentMapper.primaryBubbleContent(prediction),
            BubbleContentMapper.cycleDayBubbleContent(prediction),
            BubbleContentMapper.windowBubbleContent(prediction),
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { bubblePages.size })

    GradientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val bubbleSize = (maxWidth * 0.62f).coerceIn(212.dp, 286.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp)
                        .graphicsLayer {
                            alpha = headerReveal.value
                            translationY = (1f - headerReveal.value) * 14.dp.toPx()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val greeting = if (userName.isNotBlank()) {
                            serifHeadline(prefix = "Hello, ", italicAccent = userName)
                        } else {
                            serifHeadline(prefix = "Hello")
                        }
                        Text(
                            text = greeting,
                            color = colors.onGradientPrimary,
                            fontFamily = InstrumentSerifFontFamily,
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = BubbleContentMapper.greetingSubline(prediction),
                            color = colors.onGradientSecondary,
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable(role = Role.Button, onClick = onBubbleClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = PerioIcons.Chart,
                            contentDescription = "Cycle details",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Signature Glass Bubble Pager (62% screen width)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth(),
                ) { pageIndex ->
                    val pageContent = bubblePages[pageIndex]
                    val countedValue = if (pageIndex == 0 && pageContent.numericCountTarget != null && countFraction.value < 0.999f) {
                        (pageContent.numericCountTarget * countFraction.value).roundToInt().toString()
                    } else {
                        pageContent.primaryValue
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val sharedModifier = if (pageIndex == 0) {
                            with(sharedTransitionScope) {
                                Modifier.sharedElement(
                                    state = rememberSharedContentState(key = "cycle_orb"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                )
                            }
                        } else {
                            Modifier
                        }

                        GlassBubble(
                            content = pageContent,
                            progress = prediction.progress,
                            animatedProgress = animatedProgress,
                            displayValueOverride = countedValue,
                            onBlueBackdrop = true,
                            onClick = onBubbleClick,
                            modifier = sharedModifier
                                .size(bubbleSize)
                                .graphicsLayer {
                                    scaleX = bubbleScale.value
                                    scaleY = bubbleScale.value
                                    alpha = bubbleAlpha.value
                                },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Page indicator dots under the bubble
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = bubbleAlpha.value },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(bubblePages.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (active) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.42f),
                                ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Week strip (M T W T F S S)
                WeekStrip(
                    today = today,
                    records = records,
                    prediction = prediction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .graphicsLayer {
                            alpha = weekReveal.value
                            translationY = (1f - weekReveal.value) * 16.dp.toPx()
                        },
                )

                Spacer(modifier = Modifier.height(22.dp))

                // White bottom sheet with large rounded top corners
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = sheetReveal.value
                            translationY = (1f - sheetReveal.value) * 28.dp.toPx()
                        }
                        .clip(sheetShape)
                        .background(colors.surface)
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 96.dp),
                ) {
                    // Sheet header: Today's real date + small calendar icon button + cycle day caption
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today, ${DateFormatters.formatFullDate(today)}",
                                color = colors.textPrimary,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val caption = if (prediction.currentCycleDay != null) {
                                "Cycle day ${prediction.currentCycleDay} of about ${prediction.averageCycleLength}"
                            } else {
                                "About ${prediction.averageCycleLength}-day cycle"
                            }
                            Text(
                                text = caption,
                                color = colors.textSecondary,
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.rowBackground)
                                .clickable(role = Role.Button, onClick = onCalendarIconClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = PerioIcons.Calendar,
                                contentDescription = "Open calendar",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Row 1: Single main log action ("Log period start" or "Log period end")
                    val isOnPeriod = prediction.isCurrentlyOnPeriod
                    PerioListRow(
                        title = if (isOnPeriod) "Log period end" else "Log period start",
                        subtitle = if (isOnPeriod) {
                            "Period active · tap when finished"
                        } else {
                            "Tap to mark today as day 1"
                        },
                        checked = isOnPeriod,
                        onClick = onToggleMainPeriodAction,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 2: Next period
                    PerioListRow(
                        title = "Next period",
                        subtitle = BubbleContentMapper.nextPeriodRowDetail(prediction),
                        onClick = onBubbleClick,
                    )

                    // Row 3: Predicted end (ONLY while on a period)
                    val predictedEndDetail = BubbleContentMapper.predictedEndRowDetail(prediction)
                    if (isOnPeriod && predictedEndDetail != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        PerioListRow(
                            title = "Predicted end",
                            subtitle = predictedEndDetail,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(
    today: LocalDate,
    records: List<PeriodRecord>,
    prediction: CyclePrediction,
    modifier: Modifier = Modifier,
) {
    val colors = PerioThemeTokens.colors
    val monday = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        for (offset in 0..6) {
            val date = monday.plusDays(offset.toLong())
            val isToday = date == today
            val isPeriod = CyclePredictor.isDateLoggedPeriod(
                date = date,
                records = records,
                today = today,
                averagePeriodLength = prediction.averagePeriodLength,
            ) || CyclePredictor.isDatePredictedPeriod(
                date = date,
                records = records,
                prediction = prediction,
                today = today,
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(38.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(
                            if (isToday) {
                                Modifier.background(Color.White)
                            } else {
                                Modifier.border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.38f),
                                    shape = CircleShape,
                                )
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = dayLetters[offset],
                        color = if (isToday) Color(0xFF0E0E10) else Color.White.copy(alpha = 0.90f),
                        fontFamily = InterFontFamily,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 13.sp,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isPeriod) colors.periodRose else Color.Transparent),
                )
            }
        }
    }
}
