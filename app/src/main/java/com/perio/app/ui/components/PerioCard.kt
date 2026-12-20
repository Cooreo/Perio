package com.perio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion

/**
 * Clean white card (22dp radius, 1dp soft border, no heavy shadows).
 */
@Composable
fun PerioCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(width = 1.dp, color = colors.cardBorder, shape = shape)
            .padding(20.dp),
        content = content,
    )
}

/**
 * Light gray (#F1F3F6 / dark #1A222D) rounded list row (18dp radius) with an optional
 * trailing circular action button (outlined when unchecked, filled black with a white check when done).
 */
@Composable
fun PerioListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    checked: Boolean? = null,
    trailingText: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = PerioThemeTokens.colors
    val reducedMotion = rememberReducedMotion()
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.rowBackground)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        }

        if (trailingText != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = trailingText,
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
        }

        if (checked != null) {
            Spacer(modifier = Modifier.width(14.dp))
            CircularActionCheck(
                checked = checked,
                reducedMotion = reducedMotion,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun CircularActionCheck(
    checked: Boolean,
    reducedMotion: Boolean,
    onClick: (() -> Unit)?,
) {
    val colors = PerioThemeTokens.colors
    val bgColor by animateColorAsState(
        targetValue = if (checked) colors.primaryPillContainer else Color.Transparent,
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "rowCheckBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.primaryPillContainer else colors.textPrimary.copy(alpha = 0.28f),
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "rowCheckBorder",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
        label = "rowCheckScale",
    )

    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.5.dp, color = borderColor, shape = CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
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
        Icon(
            imageVector = PerioIcons.Check,
            contentDescription = if (checked) "Logged" else "Log",
            tint = colors.primaryPillContent,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                    alpha = checkScale
                },
        )
    }
}
