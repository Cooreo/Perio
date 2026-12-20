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
) {
    val colors = PerioThemeTokens.colors
    val reducedMotion = rememberReducedMotion()
    var showDatePicker by remember { mutableStateOf(false) }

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
            Text(
                text = serifHeadline(prefix = "Are you on your ", italicAccent = "period?"),
                color = Color.White,
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Tap the one that fits",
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
                PromptOptionPill(
                    index = 0,
                    text = "Yes, it started today",
                    reducedMotion = reducedMotion,
                    onClick = onStartedToday,
                )
                PromptOptionPill(
                    index = 1,
                    text = "Yes, started earlier",
                    reducedMotion = reducedMotion,
                    onClick = { showDatePicker = true },
                )
                PromptOptionPill(
                    index = 2,
                    text = "Not right now",
                    reducedMotion = reducedMotion,
                    onClick = onNotRightNow,
                )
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
                onStartedEarlier(picked)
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
