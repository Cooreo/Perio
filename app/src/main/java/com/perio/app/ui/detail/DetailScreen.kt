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
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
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
                text = "Your cycle",
                color = colors.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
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

            // Short serif hint line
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

            Spacer(modifier = Modifier.height(22.dp))

            // Card 1: Next period
            NextPeriodCard(prediction = prediction)

            Spacer(modifier = Modifier.height(14.dp))

            // Card 2: Cycle length with soft vertical bars for last 6 cycles
            CycleLengthCard(prediction = prediction)

            Spacer(modifier = Modifier.height(14.dp))

            // Card 3: 4-column metric grid
            MetricGridCard(prediction = prediction)
        }
    }
}

@Composable
private fun NextPeriodCard(prediction: CyclePrediction) {
    val colors = PerioThemeTokens.colors

    PerioCard {
        Text(
            text = "Next period",
            color = colors.textSecondary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
        )
        Spacer(modifier = Modifier.height(12.dp))

        val start = prediction.predictedNextStart
        val end = prediction.predictedNextEnd
        if (start != null && end != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Predicted start",
                        color = colors.textSecondary,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = DateFormatters.formatFullDate(start),
                        color = colors.textPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = "Predicted end",
                        color = colors.textSecondary,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = DateFormatters.formatFullDate(end),
                        color = colors.textPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                    )
                }
            }

            val winStart = prediction.predictedWindowStart
            val winEnd = prediction.predictedWindowEnd
            if (prediction.isIrregular && winStart != null && winEnd != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.rowBackground)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Likely window: ${
                            DateFormatters.formatDateRange(winStart, winEnd)
                        } (cycles have varied recently)",
                        color = colors.textSecondary,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        } else {
            Text(
                text = "Log your first period to see predicted dates.",
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
            )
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
                    text = "${prediction.averageCycleLength} days",
                    color = colors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                )
            }
            Text(
                text = if (prediction.metrics.isManualCycleLength) "Manual average" else "Recent average",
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
                            fontSize = 11.sp,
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
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricGridCard(prediction: CyclePrediction) {
    val colors = PerioThemeTokens.colors
    val metrics = prediction.metrics

    PerioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricColumn(
                value = "${metrics.averageCycleLength}d",
                label = "Avg cycle",
                caption = if (metrics.isManualCycleLength) "manual" else "days",
                modifier = Modifier.weight(1f),
            )
            MetricColumn(
                value = "${metrics.averagePeriodLength}d",
                label = "Avg period",
                caption = "days",
                modifier = Modifier.weight(1f),
            )
            MetricColumn(
                value = metrics.variationDays?.let { "±${(it + 1) / 2}d" } ?: "–",
                label = "Variation",
                caption = if (prediction.isIrregular) "varied" else "steady",
                modifier = Modifier.weight(1f),
            )
            MetricColumn(
                value = metrics.cyclesLogged.toString(),
                label = "Cycles",
                caption = "logged",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricColumn(
    value: String,
    label: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val colors = PerioThemeTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.rowBackground)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = colors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Text(
            text = caption,
            color = colors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
