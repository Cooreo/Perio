package com.perio.app.ui.detail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.GlassBubble
import com.perio.app.ui.components.PerioCard
import com.perio.app.ui.components.PerioIcons
import com.perio.app.ui.components.PrimaryButton
import com.perio.domain.model.BubbleStatus
import com.perio.domain.model.PeriodRecord
import com.perio.app.ui.home.BubbleContentMapper
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.domain.model.CycleHistoryBar
import com.perio.domain.model.CyclePrediction
import java.time.LocalDate

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DetailScreen(
    today: LocalDate,
    prediction: CyclePrediction,
    records: List<PeriodRecord>,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onQuickLog: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val orbContent = remember(prediction) { BubbleContentMapper.primaryBubbleContent(prediction) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding(),
    ) {
        // Top Bar: Back arrow | Centered "Your cycle" | Short date on right
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.rowBackground)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PerioIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Text(
                text = com.perio.app.ui.theme.serifHeadline(prefix = "Your ", italicAccent = "cycle"),
                color = colors.textPrimary,
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 28.sp,
                modifier = Modifier.align(Alignment.Center),
            )

            Text(
                text = DateFormatters.formatShortDate(today),
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Shared-element glowing blue orb morphing from Home bubble
            val sharedModifier = with(sharedTransitionScope) {
                Modifier.sharedElement(
                    state = rememberSharedContentState(key = "cycle_orb"),
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }

            GlassBubble(
                content = orbContent,
                progress = prediction.progress,
                onBlueBackdrop = false,
                modifier = sharedModifier.size(196.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (prediction.status is BubbleStatus.NoData) {
                PerioCard {
                    Text(
                        text = "Log your first period and predictions will appear here.",
                        color = colors.textPrimary,
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PrimaryButton(text = "Log your first period", onClick = onQuickLog)
                }
            } else {
                Text(
                    text = "Predictions get more accurate as you log more cycles.",
                    color = colors.textSecondary,
                    fontFamily = InstrumentSerifFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(18.dp))
                ThisCycleCard(today = today, records = records, prediction = prediction)
                Spacer(modifier = Modifier.height(14.dp))
                NextPeriodCard(prediction = prediction)
                Spacer(modifier = Modifier.height(14.dp))
                CycleLengthCard(prediction = prediction)
                Spacer(modifier = Modifier.height(14.dp))
                PeriodLengthCard(records = records)
                Spacer(modifier = Modifier.height(14.dp))
                MetricGridCard(prediction = prediction, records = records)
            }
        }
    }
}

@Composable
private fun ThisCycleCard(today: LocalDate, records: List<PeriodRecord>, prediction: CyclePrediction) {
    val colors = PerioThemeTokens.colors
    val latest = records.maxByOrNull { it.startDate }
    PerioCard {
        Text("This cycle", color = colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape)) {
            Box(Modifier.weight(if (latest != null) 1f else 0.01f).background(colors.periodRose))
            Box(Modifier.weight(1f).background(colors.rowBackground))
            Box(Modifier.weight(0.8f).background(colors.periodRose.copy(alpha = 0.55f)))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Logged days", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 12.sp)
            Text("Today · ${DateFormatters.formatShortDate(today)}", color = colors.textPrimary, fontFamily = InterFontFamily, fontSize = 12.sp)
            Text("Next predicted", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 12.sp)
        }
        prediction.predictedNextStart?.let { start ->
            Spacer(Modifier.height(8.dp))
            Text("Next period around ${DateFormatters.formatDateRange(start, prediction.predictedNextEnd ?: start)}", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
        }
    }
}

@Composable
private fun PeriodLengthCard(records: List<PeriodRecord>) {
    val colors = PerioThemeTokens.colors
    val values = records.mapNotNull { it.explicitDurationDays() }.takeLast(6)
    PerioCard {
        Text("Period length history", color = colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        if (values.isEmpty()) {
            Text("Log a period end to see past lengths.", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
        } else {
            Row(Modifier.fillMaxWidth().height(108.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                values.forEach { days ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text("${days}d", color = colors.textPrimary, fontFamily = InterFontFamily, fontSize = 12.sp)
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.width(24.dp).height((days * 8).coerceIn(24, 80).dp).clip(RoundedCornerShape(8.dp)).background(colors.periodRose))
                    }
                }
            }
        }
    }
}

@Composable
private fun NextPeriodCard(prediction: CyclePrediction) {
    val colors = PerioThemeTokens.colors
    val firstStart = prediction.predictedNextStart
    PerioCard {
        Text("Coming up", color = colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(12.dp))
        if (firstStart == null) {
            Text("Log another period to see date estimates.", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
        } else {
            (0..2).forEach { index ->
                val start = firstStart.plusDays((prediction.averageCycleLength.toLong() * index))
                val end = start.plusDays((prediction.averagePeriodLength - 1).coerceAtLeast(0).toLong())
                val windowStart = prediction.predictedWindowStart
                val windowEnd = prediction.predictedWindowEnd
                val range = if (index == 0 && prediction.isIrregular && windowStart != null && windowEnd != null) {
                    DateFormatters.formatDateRange(windowStart, windowEnd)
                } else DateFormatters.formatDateRange(start, end)
                if (index > 0) Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.rowBackground).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}", color = colors.periodRose, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text(if (index == 0 && prediction.isIrregular) "Estimated window" else "Predicted period", color = colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(range, color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Estimates become more personal with each logged cycle.", color = colors.textSecondary, fontFamily = InstrumentSerifFontFamily, fontStyle = FontStyle.Italic, fontSize = 16.sp)
        }
    }
}

@Composable
private fun CycleLengthCard(prediction: CyclePrediction) {
    val colors = PerioThemeTokens.colors
    val bars: List<CycleHistoryBar> = prediction.recentCycleBars

    PerioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Cycle length",
                    color = colors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (prediction.metrics.cyclesLogged >= 2 || prediction.metrics.isManualCycleLength) "${prediction.averageCycleLength} days" else "Estimated ${prediction.averageCycleLength} days",
                    color = colors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                )
            }
            Text(
                text = when {
                    prediction.metrics.isManualCycleLength -> "Manual average"
                    prediction.metrics.cyclesLogged >= 2 -> "Recent average"
                    else -> "Estimated"
                },
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (bars.isEmpty()) {
            Text(
                text = "Your last 6 cycles will appear here once you log.",
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
            )
        } else {
            val maxLen = (bars.maxOfOrNull { it.lengthDays } ?: 35).coerceAtLeast(35)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.forEach { bar ->
                    val fraction = (bar.lengthDays.toFloat() / maxLen.toFloat()).coerceIn(0.18f, 1f)
                    val barHeight = (74f * fraction).dp
                    val barColor = if (bar.isCurrent) {
                        colors.periodRose
                    } else {
                        colors.rowBackground
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.width(42.dp),
                    ) {
                        Text(
                            text = "${bar.lengthDays}d",
                            color = if (bar.isCurrent) colors.textPrimary else colors.textSecondary,
                            fontFamily = InterFontFamily,
                            fontWeight = if (bar.isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(10.dp))
                                .background(barColor),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (bar.isCurrent) "Now" else DateFormatters.formatShortMonth(bar.cycleStartDate),
                            color = colors.textSecondary,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricGridCard(prediction: CyclePrediction, records: List<PeriodRecord>) {
    val metrics = prediction.metrics
    val hasCycleAverage = metrics.cyclesLogged >= 2 || metrics.isManualCycleLength
    val hasPeriodAverage = records.any { it.explicitDurationDays() != null }
    PerioCard {
        Text("Your averages", color = PerioThemeTokens.colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCell(if (hasCycleAverage) "${metrics.averageCycleLength} days" else "Estimated ${metrics.averageCycleLength} days", "Avg cycle", if (hasCycleAverage) "based on your logs" else "add another period", Modifier.weight(1f))
            MetricCell(if (hasPeriodAverage) "${metrics.averagePeriodLength} days" else "Estimated ${metrics.averagePeriodLength} days", "Avg period", if (hasPeriodAverage) "based on ended periods" else "until you log an end", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCell(metrics.variationDays?.let { "About $it days" } ?: "Not enough data yet", "Variation", "cycle-to-cycle", Modifier.weight(1f))
            MetricCell("${metrics.cyclesLogged}", "Cycles logged", "periods recorded", Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCell(value: String, label: String, caption: String, modifier: Modifier = Modifier) {
    val colors = PerioThemeTokens.colors
    Column(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(colors.rowBackground).padding(12.dp),
    ) {
        Text(value, color = colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(4.dp))
        Text(label, color = colors.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        Text(caption, color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 12.sp, lineHeight = 16.sp)
    }
}
