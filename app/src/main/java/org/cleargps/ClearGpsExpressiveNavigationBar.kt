package org.cleargps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding

private data class ClearGpsNavItem(
    val label: String,
    val icon: ImageVector
)

@Composable
internal fun ClearGpsExpressiveNavigationBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val items = listOf(
        ClearGpsNavItem(stringResource(R.string.nav_home), Icons.Outlined.Home),
        ClearGpsNavItem(stringResource(R.string.nav_map), Icons.Outlined.Map),
        ClearGpsNavItem(stringResource(R.string.nav_database), Icons.Outlined.Storage),
        ClearGpsNavItem(stringResource(R.string.nav_zones), Icons.Outlined.Shield),
        ClearGpsNavItem(stringResource(R.string.nav_car), Icons.Outlined.DirectionsCar),
        ClearGpsNavItem(stringResource(R.string.nav_settings), Icons.Outlined.Settings)
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        tonalElevation = 3.dp,
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val weight by animateFloatAsState(
                    targetValue = if (selected) 2.08f else 1f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                    label = "navigationItemWidth"
                )
                val container by animateColorAsState(
                    targetValue = if (selected) colors.secondaryContainer else Color.Transparent,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                    label = "navigationItemContainer"
                )
                Row(
                    modifier = Modifier
                        .weight(weight)
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(container)
                        .clickable(
                            enabled = !selected,
                            role = Role.Tab,
                            onClick = { onTabSelected(index) }
                        )
                        .semantics { this.selected = selected }
                        .padding(horizontal = if (selected) 9.dp else 0.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(22.dp),
                        tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn(tween(150)) + expandHorizontally(tween(220)),
                        exit = fadeOut(tween(100)) + shrinkHorizontally(tween(180))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = item.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
