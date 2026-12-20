package com.perio.app.ui.prompt

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.PerioDatePickerDialog
import com.perio.app.ui.components.RoundCancelButton
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion
import com.perio.app.ui.theme.serifHeadline
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Full-screen "Are you on your period?" select-an-option overlay.
 *
 * The underlying Home screen is softly blurred (RenderEffect API 31+) or dimmed behind this overlay.
 */
@Composable
fun PeriodPromptOverlay(
    today: LocalDate,
    onStartedToday: () -> Unit,
    onStartedEarlier: (LocalDate) -> Unit,
    onNotRightNow: () -> Unit,
    onDismiss: () -> Unit,
    ongoingDay: Int? = null,
    averagePeriodLength: Int = 5,
    missedDays: Int = 0,
    onStillGoing: () -> Unit = onNotRightNow,
    onEnded: (LocalDate) -> Unit = {},
) {
    val colors = PerioThemeTokens.colors
    val reducedMotion = rememberReducedMotion()
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndChoices by remember { mutableStateOf(false) }

    val gradientScrim = remember(colors.gradientTop, colors.gradientMid, colors.gradientBottom) {
        Brush.verticalGradient(
            0.0f to colors.gradientTop.copy(alpha = 0.88f),
            0.55f to colors.gradientMid.copy(alpha = 0.85f),
            1.0f to colors.gradientBottom.copy(alpha = 0.88f),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f))
            .background(gradientScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}, // Consume background touches cleanly
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (ongoingDay != null) {
                Text(
                    text = when {
                        missedDays > 1 -> "Did your period continue while you were away?"
                        ongoingDay >= averagePeriodLength -> "Has your period ended?"
                        else -> "Day $ongoingDay. Still on your period?"
                    },
                    color = Color.White,
                    fontFamily = InstrumentSerifFontFamily,
                    fontSize = 38.sp,
                    lineHeight = 42.sp,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    text = serifHeadline(prefix = "Are you on your ", italicAccent = "period?"),
                    color = Color.White,
                    fontFamily = InstrumentSerifFontFamily,
                    fontSize = 38.sp,
                    lineHeight = 42.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (ongoingDay != null) "Confirm if you can; dismissing keeps your period ongoing." else "Tap the one that fits",
                color = Color.White.copy(alpha = 0.76f),
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(34.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (ongoingDay != null) {
                    PromptOptionPill(0, "Yes, still going", reducedMotion, onStillGoing)
                    PromptOptionPill(1, "It ended", reducedMotion, { showEndChoices = !showEndChoices })
                    if (showEndChoices) {
                        PromptOptionPill(2, "Today", reducedMotion, { onEnded(today) })
                        PromptOptionPill(3, "Yesterday", reducedMotion, { onEnded(today.minusDays(1)) })
                        PromptOptionPill(4, "Pick a date", reducedMotion, { showDatePicker = true })
                    }
                } else {
                    PromptOptionPill(0, "Yes, it started today", reducedMotion, onStartedToday)
                    PromptOptionPill(1, "Yes, started earlier", reducedMotion, { showDatePicker = true })
                    PromptOptionPill(2, "Not right now", reducedMotion, onNotRightNow)
                }
            }
        }

        RoundCancelButton(
            onClick = onDismiss,
            contentDescription = "Close prompt",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp),
        )
    }

    if (showDatePicker) {
        PerioDatePickerDialog(
            initialDate = today.minusDays(1),
            minDate = today.minusDays(14),
            maxDate = today,
            onDateSelected = { picked ->
                showDatePicker = false
                if (ongoingDay != null) onEnded(picked) else onStartedEarlier(picked)
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun PromptOptionPill(
    index: Int,
    text: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
) {
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val riseAnim = remember { Animatable(if (reducedMotion) 0f else 22f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay((index * PerioMotion.STAGGER_MS).toLong())
            launch { alphaAnim.animateTo(1f, PerioMotion.spec(PerioMotion.MEDIUM_MS)) }
            launch { riseAnim.animateTo(0f, PerioMotion.spec(PerioMotion.MEDIUM_MS)) }
        }
    }

    DashedPill(
        text = text,
        onClick = onClick,
        onGradient = true,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = alphaAnim.value
                translationY = riseAnim.value
            },
    )
}
