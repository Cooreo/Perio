package com.perio.app.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.PerioCard
import com.perio.app.ui.components.PerioDatePickerDialog
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.PerioIcons
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.serifHeadline
import com.perio.domain.model.CyclePrediction
import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    today: LocalDate,
    records: List<PeriodRecord>,
    prediction: CyclePrediction,
    onToggleDay: (LocalDate) -> Unit,
    onAddPeriod: (LocalDate, LocalDate) -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val currentYearMonth = remember(today) { YearMonth.from(today) }
    var visibleMonth by remember { mutableStateOf(currentYearMonth) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var rangeStart by remember { mutableStateOf<LocalDate?>(null) }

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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = serifHeadline(prefix = "Your ", italicAccent = "calendar"),
                color = colors.textPrimary,
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 34.sp,
                lineHeight = 38.sp,
            )

            if (visibleMonth != currentYearMonth) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.rowBackground)
                        .clickable(role = Role.Button) { visibleMonth = currentYearMonth }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "Today",
                        color = colors.textPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Tap a day to add or remove a period day.",
            color = colors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
        )

        Spacer(modifier = Modifier.height(12.dp))
        DashedPill(
            text = "Add a period",
            onGradient = false,
            onClick = { showStartPicker = true },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(18.dp))

        PerioCard {
            // Month header with < and >
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.rowBackground)
                        .clickable(role = Role.Button) { visibleMonth = visibleMonth.minusMonths(1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PerioIcons.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = DateFormatters.formatMonthYear(visibleMonth),
                    color = colors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.rowBackground)
                        .clickable(role = Role.Button) { visibleMonth = visibleMonth.plusMonths(1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PerioIcons.ChevronRight,
                        contentDescription = "Next month",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Weekday header (M T W T F S S)
            val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { letter ->
                    Text(
                        text = letter,
                        color = colors.textSecondary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Calendar grid
            val firstOfMonth = visibleMonth.atDay(1)
            val leadingEmptyCells = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
            val daysInMonth = visibleMonth.lengthOfMonth()
            val totalCells = leadingEmptyCells + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - leadingEmptyCells + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = visibleMonth.atDay(dayNum)
                                val isLogged = CyclePredictor.isDateLoggedPeriod(
                                    date = date,
                                    records = records,
                                    today = today,
                                    averagePeriodLength = prediction.averagePeriodLength,
                                )
                                val isPredicted = !isLogged && CyclePredictor.isDatePredictedPeriod(
                                    date = date,
                                    records = records,
                                    prediction = prediction,
                                    today = today,
                                )
                                val isToday = date == today
                                val isFuture = date.isAfter(today)

                                CalendarDayCell(
                                    dayNumber = dayNum,
                                    isLogged = isLogged,
                                    isPredicted = isPredicted,
                                    isToday = isToday,
                                    enabled = !isFuture,
                                    onClick = { onToggleDay(date) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Clean minimalist legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendItem(
                    label = "Logged period",
                    filled = true,
                )
                LegendItem(
                    label = "Predicted",
                    filled = false,
                )
            }
        }
    }
    if (showStartPicker) {
        PerioDatePickerDialog(
            initialDate = today.minusDays(20),
            maxDate = today.minusDays(1),
            onDateSelected = { date -> rangeStart = date; showStartPicker = false; showEndPicker = true },
            onDismiss = { showStartPicker = false },
        )
    }
    if (showEndPicker) {
        PerioDatePickerDialog(
            initialDate = rangeStart?.plusDays(4) ?: today.minusDays(16),
            minDate = rangeStart,
            maxDate = today.minusDays(1),
            onDateSelected = { date ->
                rangeStart?.let { onAddPeriod(it, date) }
                rangeStart = null
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false; rangeStart = null },
        )
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isLogged: Boolean,
    isPredicted: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PerioThemeTokens.colors
    val rose = colors.periodRose

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .then(
                if (enabled) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLogged -> {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(rose)
                        .then(
                            if (isToday) {
                                Modifier.border(2.dp, colors.textPrimary, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                )
            }

            isPredicted -> {
                Canvas(modifier = Modifier.size(36.dp)) {
                    val strokePx = 1.5.dp.toPx()
                    drawCircle(
                        color = rose,
                        radius = (size.minDimension - strokePx) / 2f,
                        style = Stroke(
                            width = strokePx,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f),
                        ),
                    )
                }
            }

            isToday -> {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, colors.textPrimary, CircleShape),
                )
            }
        }

        Text(
            text = dayNumber.toString(),
            color = when {
                isLogged -> Color.White
                !enabled -> colors.textSecondary.copy(alpha = 0.55f)
                else -> colors.textPrimary
            },
            fontFamily = InterFontFamily,
            fontWeight = when {
                isLogged || isToday -> FontWeight.SemiBold
                else -> FontWeight.Normal
            },
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun LegendItem(
    label: String,
    filled: Boolean,
) {
    val colors = PerioThemeTokens.colors
    val rose = colors.periodRose
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (filled) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(rose),
            )
        } else {
            Canvas(modifier = Modifier.size(12.dp)) {
                drawCircle(
                    color = rose,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            color = colors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
        )
    }
}
