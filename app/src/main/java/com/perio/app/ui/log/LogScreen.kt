package com.perio.app.ui.log

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.PerioCard
import com.perio.app.ui.components.PerioDatePickerDialog
import com.perio.app.ui.components.PerioIcons
import com.perio.app.ui.components.PerioListRow
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.serifHeadline
import com.perio.domain.model.CyclePrediction
import com.perio.domain.model.PeriodRecord
import kotlinx.coroutines.delay
import java.time.LocalDate

private enum class LogPickerMode {
    PERIOD_STARTED,
    PERIOD_ENDED,
    EDIT_DAY,
}

/**
 * Minimal Log tab in dashed-pill style: Period started, Period ended, Edit a day.
 * Intentionally excludes symptom or mood tracking in v1.
 */
@Composable
fun LogScreen(
    today: LocalDate,
    records: List<PeriodRecord>,
    prediction: CyclePrediction,
    onLogPeriodStart: (LocalDate) -> Unit,
    onLogPeriodEnd: (LocalDate) -> Unit,
    onToggleDay: (LocalDate) -> Unit,
) {
    val colors = PerioThemeTokens.colors
    var pickerMode by remember { mutableStateOf<LogPickerMode?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(2400)
            feedbackBanner = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 104.dp),
    ) {
        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = serifHeadline(prefix = "Log ", italicAccent = "a day"),
            color = colors.textPrimary,
            fontFamily = InstrumentSerifFontFamily,
            fontSize = 34.sp,
            lineHeight = 38.sp,
        )

        Spacer(modifier = Modifier.height(4.dp))

        val statusSummary = if (prediction.isCurrentlyOnPeriod) {
            "Your period is currently active."
        } else {
            "One tap keeps predictions gently in sync."
        }
        Text(
            text = statusSummary,
            color = colors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Main dashed-pill action card
        PerioCard {
            Text(
                text = "Quick actions",
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashedPill(
                    text = "Period started",
                    leadingIcon = PerioIcons.Drop,
                    selected = prediction.isCurrentlyOnPeriod,
                    onGradient = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pickerMode = LogPickerMode.PERIOD_STARTED },
                )

                DashedPill(
                    text = "Period ended",
                    leadingIcon = PerioIcons.Check,
                    selected = false,
                    onGradient = false,
                    enabled = records.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pickerMode = LogPickerMode.PERIOD_ENDED },
                )

                DashedPill(
                    text = "Edit a day",
                    leadingIcon = PerioIcons.Calendar,
                    selected = false,
                    onGradient = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pickerMode = LogPickerMode.EDIT_DAY },
                )
            }

            AnimatedVisibility(
                visible = feedbackBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .clip(CircleShape)
                        .background(colors.rowBackground)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = feedbackBanner.orEmpty(),
                        color = colors.textPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        val recent = remember(records) { records.sortedByDescending { it.startDate }.take(4) }
        if (recent.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            PerioCard {
                Text(
                    text = "Recent periods",
                    color = colors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { record ->
                        val startStr = DateFormatters.formatFullDate(record.startDate)
                        val endDate = record.endDate
                        val detail = if (endDate != null) {
                            val days = record.explicitDurationDays() ?: 1
                            "Ended ${DateFormatters.formatShortDate(endDate)} · $days ${if (days == 1) "day" else "days"}"
                        } else {
                            "Ongoing / no end date logged"
                        }
                        PerioListRow(
                            title = startStr,
                            subtitle = detail,
                        )
                    }
                }
            }
        }
    }

    pickerMode?.let { mode ->
        val latestRecord = records.maxByOrNull { it.startDate }
        val (initialDate, minDate) = when (mode) {
            LogPickerMode.PERIOD_STARTED -> today to null
            LogPickerMode.PERIOD_ENDED -> today to latestRecord?.startDate
            LogPickerMode.EDIT_DAY -> today to null
        }

        PerioDatePickerDialog(
            initialDate = initialDate,
            minDate = minDate,
            maxDate = today,
            onDateSelected = { chosen ->
                when (mode) {
                    LogPickerMode.PERIOD_STARTED -> {
                        onLogPeriodStart(chosen)
                        feedbackBanner = "Period start logged for ${DateFormatters.formatShortDate(chosen)}"
                    }
                    LogPickerMode.PERIOD_ENDED -> {
                        onLogPeriodEnd(chosen)
                        feedbackBanner = "Period end logged for ${DateFormatters.formatShortDate(chosen)}"
                    }
                    LogPickerMode.EDIT_DAY -> {
                        onToggleDay(chosen)
                        feedbackBanner = "Updated ${DateFormatters.formatShortDate(chosen)}"
                    }
                }
                pickerMode = null
            },
            onDismiss = { pickerMode = null },
        )
    }
}
