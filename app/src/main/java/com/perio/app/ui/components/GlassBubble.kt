package com.perio.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.ui.theme.CobaltMidLight
import com.perio.app.ui.theme.CobaltTopLight
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.SkyBottomLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BubbleContent(
    val label: String,
    val primaryValue: String,
    val caption: String,
    val numericCountTarget: Int? = null,
    val showDropIcon: Boolean = true,
)

/**
 * The signature glass orb rendered on Compose Canvas over the blue gradient.
 *
 * Uses layered radial/sweep gradients, luminous ring, progress arc with glowing head dot,
 * and translucent highlights to create a calm, crisp glass-orb look at 60/120fps.
 */
@Composable
fun GlassBubble(
    content: BubbleContent,
    progress: Float,
    modifier: Modifier = Modifier,
    animatedProgress: Float = progress,
    displayValueOverride: String? = null,
    onBlueBackdrop: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val shownValue = displayValueOverride ?: content.primaryValue
    val valueFontSize = if (content.label == "Start here") 20.sp else when {
        shownValue.length <= 2 -> 64.sp
        shownValue.length <= 5 -> 46.sp
        else -> 36.sp
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val orbRadius = minDim * 0.43f

            if (onBlueBackdrop) {
                // Soft luminous outer halo on the gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        0.68f to Color.White.copy(alpha = 0.08f),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = minDim * 0.50f,
                    ),
                    radius = minDim * 0.50f,
                    center = center,
                )

                // Translucent glass fill (10–18% white)
                drawCircle(
                    color = Color.White.copy(alpha = 0.13f),
                    radius = orbRadius,
                    center = center,
                )
            } else {
                // Glowing blue halo + frosted orb used at top of the white Detail screen
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to CobaltMidLight.copy(alpha = 0.36f),
                        0.65f to SkyBottomLight.copy(alpha = 0.22f),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = minDim * 0.50f,
                    ),
                    radius = minDim * 0.50f,
                    center = center,
                )

                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(CobaltTopLight, CobaltMidLight, SkyBottomLight),
                        startY = center.y - orbRadius,
                        endY = center.y + orbRadius,
                    ),
                    radius = orbRadius,
                    center = center,
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = orbRadius,
                    center = center,
                )
            }

            // Soft curved top-left inner glass highlight
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to Color.White.copy(alpha = 0.32f),
                    0.55f to Color.White.copy(alpha = 0.08f),
                    1.0f to Color.Transparent,
                    center = Offset(
                        center.x - orbRadius * 0.34f,
                        center.y - orbRadius * 0.38f,
                    ),
                    radius = orbRadius * 0.95f,
                ),
                radius = orbRadius,
                center = center,
            )

            // Subtle lower inner reflection for depth
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to Color.White.copy(alpha = 0.16f),
                    0.6f to Color.Transparent,
                    center = Offset(
                        center.x + orbRadius * 0.25f,
                        center.y + orbRadius * 0.45f,
                    ),
                    radius = orbRadius * 0.72f,
                ),
                radius = orbRadius,
                center = center,
            )

            // Thin luminous ring border (sweep gradient, white 50–80%)
            val ringStrokePx = 1.5.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(
                    0.0f to Color.White.copy(alpha = 0.55f),
                    0.22f to Color.White.copy(alpha = 0.82f),
                    0.52f to Color.White.copy(alpha = 0.46f),
                    0.78f to Color.White.copy(alpha = 0.76f),
                    1.0f to Color.White.copy(alpha = 0.55f),
                    center = center,
                ),
                radius = orbRadius,
                center = center,
                style = Stroke(width = ringStrokePx),
            )

            // Progress arc around the ring + glowing head dot
            val clampedProgress = animatedProgress.coerceIn(0f, 1f)
            if (clampedProgress > 0.005f) {
                val arcStrokePx = 3.dp.toPx()
                val arcTopLeft = Offset(center.x - orbRadius, center.y - orbRadius)
                val arcSize = Size(orbRadius * 2f, orbRadius * 2f)
                val sweepDegrees = 360f * clampedProgress

                // Subtle glow underneath arc
                drawArc(
                    color = Color.White.copy(alpha = 0.30f),
                    startAngle = -90f,
                    sweepAngle = sweepDegrees,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStrokePx * 2.3f, cap = StrokeCap.Round),
                )

                // Crisp luminous arc
                drawArc(
                    color = Color.White.copy(alpha = 0.94f),
                    startAngle = -90f,
                    sweepAngle = sweepDegrees,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStrokePx, cap = StrokeCap.Round),
                )

                // Glowing head dot
                val headAngleRad = (-90.0 + sweepDegrees) * (PI / 180.0)
                val headCenter = Offset(
                    x = center.x + (orbRadius * cos(headAngleRad)).toFloat(),
                    y = center.y + (orbRadius * sin(headAngleRad)).toFloat(),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = 0.95f),
                        0.45f to Color.White.copy(alpha = 0.45f),
                        1.0f to Color.Transparent,
                        center = headCenter,
                        radius = 10.dp.toPx(),
                    ),
                    radius = 10.dp.toPx(),
                    center = headCenter,
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.6.dp.toPx(),
                    center = headCenter,
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (content.showDropIcon) {
                Icon(
                    imageVector = PerioIcons.Drop,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = content.label,
                color = Color.White.copy(alpha = 0.92f),
                fontFamily = InstrumentSerifFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = shownValue,
                color = Color.White,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = valueFontSize,
                lineHeight = valueFontSize * 1.06f,
                letterSpacing = (-1.5).sp,
                textAlign = TextAlign.Center,
            )
            if (content.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = content.caption,
                    color = Color.White.copy(alpha = 0.76f),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
