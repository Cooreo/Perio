package com.perio.app.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.PerioDatePickerDialog
import com.perio.app.ui.components.PrimaryButton
import com.perio.app.ui.components.SecondaryTextButton
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.domain.model.DayLog
import com.perio.domain.model.FlowLevel
import com.perio.domain.model.PeriodRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheet(
    today: LocalDate,
    records: List<PeriodRecord>,
    dayLogs: List<DayLog>,
    predictedNextDate: LocalDate?,
    predictedEndDate: LocalDate?,
    onStart: (LocalDate) -> Unit,
    onEnd: (LocalDate) -> Unit,
    onFlow: (LocalDate, FlowLevel?) -> Unit,
    onLogMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    val active = records.lastOrNull { it.endDate == null && !it.startDate.isAfter(today) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showEndChoices by remember { mutableStateOf(false) }
    val todayLog = dayLogs.firstOrNull { it.date == today }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = when {
                    active != null -> "Your period"
                    records.isEmpty() -> "Start tracking"
                    else -> "Quick log"
                },
                color = colors.textPrimary,
                fontFamily = InterFontFamily,
                fontSize = 24.sp,
            )
            Spacer(Modifier.height(8.dp))
            if (active == null && records.isEmpty()) {
                Text("Log your first period to start predicting", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                Spacer(Modifier.height(18.dp))
                PrimaryButton(text = "Period started today", onClick = {
                    onStart(today)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLogMessage("Period started")
                    onDismiss()
                })
                SecondaryTextButton(text = "It started earlier", onClick = { showStartPicker = true })
            } else if (active == null) {
                PrimaryButton(text = "Period started today", onClick = {
                    onStart(today)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLogMessage("Period started")
                    onDismiss()
                })
                Spacer(Modifier.height(4.dp))
                if (predictedNextDate != null) {
                    Text("Next period · around ${DateFormatters.formatShortDate(predictedNextDate)}", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                } else {
                    Text("Predictions will improve as you log cycles.", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                }
                SecondaryTextButton(text = "Started earlier", onClick = { showStartPicker = true })
            } else {
                val day = ChronoUnit.DAYS.between(active.startDate, today).toInt() + 1
                Row(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(colors.rowBackground).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("✓", color = colors.periodRose, fontSize = 20.sp)
                    Text("Today", color = colors.textPrimary, fontFamily = InterFontFamily, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                    Text("Day $day, still going", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                }
                Spacer(Modifier.height(18.dp))
                Text("Flow (optional)", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowLevel.entries.forEach { flow ->
                        DashedPill(
                            text = flow.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = todayLog?.flow == flow,
                            onGradient = false,
                            onClick = { onFlow(today, if (todayLog?.flow == flow) null else flow) },
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(text = "Period ended", onClick = { showEndChoices = !showEndChoices })
                if (showEndChoices) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Today" to today, "Yesterday" to today.minusDays(1)).forEach { (label, date) ->
                            DashedPill(text = label, onGradient = false, modifier = Modifier.weight(1f), onClick = {
                                onEnd(date)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLogMessage("Period ended")
                                onDismiss()
                            })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SecondaryTextButton(text = "Pick a date", onClick = { showEndPicker = true })
                }
                Spacer(Modifier.height(12.dp))
                predictedEndDate?.let { end ->
                    Text("Predicted end: ${DateFormatters.formatWeekdayDate(end)} · estimated", color = colors.textSecondary, fontFamily = InterFontFamily, fontSize = 15.sp)
                }
            }
        }
    }

    if (showStartPicker) {
        PerioDatePickerDialog(
            initialDate = today,
            maxDate = today,
            onDateSelected = { date -> showStartPicker = false; onStart(date); haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLogMessage("Period start updated"); onDismiss() },
            onDismiss = { showStartPicker = false },
        )
    }
    if (showEndPicker) {
        PerioDatePickerDialog(
            initialDate = today.minusDays(1),
            maxDate = today,
            minDate = active?.startDate,
            onDateSelected = { date -> showEndPicker = false; onEnd(date); haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLogMessage("Period end updated"); onDismiss() },
            onDismiss = { showEndPicker = false },
        )
    }
}
