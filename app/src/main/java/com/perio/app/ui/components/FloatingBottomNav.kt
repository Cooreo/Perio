package com.perio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.perio.app.ui.theme.PerioMotion
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.rememberReducedMotion

enum class PerioTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", PerioIcons.Home),
    CALENDAR("Calendar", PerioIcons.Calendar),
    LOG("Log", PerioIcons.LogPlus),
    SETTINGS("Settings", PerioIcons.Settings),
}

/**
 * Floating black pill bottom navigation bar sitting 16dp above the bottom system inset.
 */
@Composable
fun FloatingBottomNav(
    currentTab: PerioTab,
    onSelectTab: (PerioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PerioThemeTokens.colors
    val reducedMotion = rememberReducedMotion()

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.navBarContainer)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PerioTab.entries.forEach { tab ->
                val isSelected = tab == currentTab
                val tint by animateColorAsState(
                    targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.48f),
                    animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
                    label = "navIconTint_${tab.name}",
                )
                val dotAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = PerioMotion.spec(PerioMotion.FAST_MS, reducedMotion = reducedMotion),
                    label = "navDotAlpha_${tab.name}",
                )

                Column(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) },
                        )
                        .semantics {
                            contentDescription = tab.label
                            selected = isSelected
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    if (isSelected) {
                        Text(
                            text = tab.label,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    } else {
                        Box(modifier = Modifier.size(4.dp).graphicsLayer {
                            alpha = dotAlpha
                            scaleX = dotAlpha
                            scaleY = dotAlpha
                        }.clip(CircleShape).background(Color.White))
                    }
                }
            }
        }
    }
}
