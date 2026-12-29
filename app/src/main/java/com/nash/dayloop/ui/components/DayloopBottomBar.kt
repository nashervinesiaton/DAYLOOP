package com.nash.dayloop.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.ui.model.NavDestination
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun DayloopBottomBar(
    selectedDestination: NavDestination,
    onDestinationSelected: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val containerShape = RoundedCornerShape(32.dp)
    val destinations = NavDestination.entries
    val selectedIndex = destinations.indexOf(selectedDestination).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = containerShape,
            color = colors.navContainer,
            shadowElevation = if (colors.isDark) 8.dp else 6.dp,
            border = BorderStroke(
                width = 1.dp,
                color = colors.borderSubtle.copy(alpha = if (colors.isDark) 0.55f else 0.72f)
            )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .height(54.dp)
            ) {
                val slotWidth = maxWidth / destinations.size
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = DayloopMotion.spec(
                        durationMillis = DayloopMotion.MediumDuration,
                        reducedMotion = reducedMotion
                    ),
                    label = "floating_nav_pill_offset"
                )

                // Smoothly sliding green-tinted active indicator pill
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.navIndicator)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { destination ->
                        val isSelected = destination == selectedDestination
                        FloatingNavItem(
                            destination = destination,
                            isSelected = isSelected,
                            reducedMotion = reducedMotion,
                            onClick = { onDestinationSelected(destination) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    destination: NavDestination,
    isSelected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconColor by animateColorAsState(
        targetValue = if (isSelected) colors.navActive else colors.navInactive,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "floating_nav_icon_color"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) colors.brandPrimaryText else colors.navInactive,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "floating_nav_label_color"
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isSelected -> 1.09f
            else -> 1.0f
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "floating_nav_icon_scale"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.navActive),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = destination.icon(),
                contentDescription = destination.label,
                tint = iconColor,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Text(
                text = destination.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun NavDestination.icon(): ImageVector = when (this) {
    NavDestination.HOME -> DayloopIcons.Home
    NavDestination.TASKS -> DayloopIcons.Tasks
    NavDestination.PLANNER -> DayloopIcons.Planner
    NavDestination.INSIGHTS -> DayloopIcons.Insights
    NavDestination.SETTINGS -> DayloopIcons.Settings
}
