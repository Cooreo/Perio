package com.perio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion

/**
 * Draws a 1dp dashed pill outline (or 1.5dp solid outline when [selected] is true).
 */
fun Modifier.dashedPillBorder(
    color: Color,
    selected: Boolean = false,
): Modifier = this.drawBehind {
    val strokePx = (if (selected) 1.5.dp else 1.dp).toPx()
    val halfStroke = strokePx / 2f
    val radius = (size.height - strokePx) / 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(halfStroke, halfStroke),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(
            width = strokePx,
            pathEffect = if (selected) null else PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
        ),
    )
}

/**
 * Signature dashed-pill button/option component.
 *
 * @param onGradient True when placed over the cobalt-to-sky gradient background; false when on white/card surfaces.
 */
@Composable
fun DashedPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onGradient: Boolean = true,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = PerioThemeTokens.colors
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "dashedPillScale",
    )

    val targetFill = when {
        selected && onGradient -> colors.pillSelectedFill
        selected -> colors.pillSelectedFill
        onGradient -> Color.White.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val targetBorder = when {
        selected && onGradient -> Color.White.copy(alpha = 0.92f)
        selected -> colors.pillSelectedBorder
        onGradient -> colors.dashedBorderOnGradient
        else -> colors.dashedBorderOnLight
    }
    val targetText = when {
        selected && !colors.isDark -> Color(0xFF0E0E10)
        selected && colors.isDark -> Color.White
        onGradient -> colors.onGradientPrimary
        else -> colors.textPrimary
    }

    val fillColor by animateColorAsState(
        targetValue = targetFill,
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "dashedPillFill",
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "dashedPillBorder",
    )
    val textColor by animateColorAsState(
        targetValue = targetText,
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "dashedPillText",
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .defaultMinSize(minHeight = 52.dp)
            .clip(CircleShape)
            .background(fillColor)
            .dashedPillBorder(color = borderColor, selected = selected)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        )
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailingContent()
        }
    }
}

/**
 * Compact dashed-pill chip with a tiny circular icon, used on the Welcome marquee rows.
 */
@Composable
fun DashedFeatureChip(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val colors = PerioThemeTokens.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surface)
            .dashedPillBorder(color = colors.dashedBorderOnLight, selected = false)
            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.rowBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = text,
            color = colors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            maxLines = 1,
        )
    }
}

/**
 * Dashed-pill single-line text input for onboarding (Name step).
 */
@Composable
fun DashedPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onGradient: Boolean = true,
    onDone: () -> Unit = {},
) {
    val colors = PerioThemeTokens.colors
    val textColor = if (onGradient) colors.onGradientPrimary else colors.textPrimary
    val placeholderColor = if (onGradient) colors.onGradientSecondary else colors.textSecondary
    val borderColor = if (value.isNotBlank()) {
        if (onGradient) Color.White.copy(alpha = 0.85f) else colors.pillSelectedBorder
    } else {
        if (onGradient) colors.dashedBorderOnGradient else colors.dashedBorderOnLight
    }
    val fillColor = if (onGradient) Color.White.copy(alpha = 0.10f) else Color.Transparent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(CircleShape)
            .background(fillColor)
            .dashedPillBorder(color = borderColor, selected = value.isNotBlank())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = placeholderColor,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(textColor),
            textStyle = TextStyle(
                color = textColor,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
