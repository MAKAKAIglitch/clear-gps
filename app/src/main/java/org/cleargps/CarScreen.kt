package org.cleargps

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun CarScreen(
    selectedTab: CarSubTab,
    onTabSelected: (CarSubTab) -> Unit,
    androidAutoContent: @Composable () -> Unit,
    obd2Content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ClearGpsUiTokens.ScreenHorizontalPadding,
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarDestinationCard(
                modifier = Modifier.weight(1f),
                selected = selectedTab == CarSubTab.ANDROID_AUTO,
                title = stringResource(R.string.car_tab_android_auto),
                icon = { tint ->
                    Icon(Icons.Outlined.DirectionsCar, null, tint = tint, modifier = Modifier.size(27.dp))
                },
                onClick = { onTabSelected(CarSubTab.ANDROID_AUTO) }
            )
            CarDestinationCard(
                modifier = Modifier.weight(1f),
                selected = selectedTab == CarSubTab.OBD2,
                title = stringResource(R.string.car_tab_obd2),
                icon = { tint ->
                    Icon(Icons.Outlined.Bluetooth, null, tint = tint, modifier = Modifier.size(27.dp))
                },
                onClick = { onTabSelected(CarSubTab.OBD2) }
            )
        }

        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                (fadeIn(tween(190)) + slideInHorizontally(
                    animationSpec = tween(220),
                    initialOffsetX = { it / 14 }
                )).togetherWith(
                    fadeOut(tween(110)) + slideOutHorizontally(
                        animationSpec = tween(160),
                        targetOffsetX = { -it / 18 }
                    )
                )
            },
            label = "car-destination-content"
        ) { destination ->
            when (destination) {
                CarSubTab.ANDROID_AUTO -> androidAutoContent()
                CarSubTab.OBD2 -> obd2Content()
            }
        }
    }
}

@Composable
private fun CarDestinationCard(
    modifier: Modifier,
    selected: Boolean,
    title: String,
    icon: @Composable (androidx.compose.ui.graphics.Color) -> Unit,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        animationSpec = tween(220),
        label = "car-destination-container"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = tween(220),
        label = "car-destination-content"
    )

    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 16.dp, bottomStart = 16.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) colors.primary.copy(alpha = 0.13f) else colors.surfaceContainerHigh,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        icon(contentColor)
                    }
                }
                Spacer(Modifier.weight(1f))
                if (selected) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(21.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun AndroidAutoPhonePanel() {
    val state by VehicleLocationRepository.state.collectAsState()
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(
            horizontal = ClearGpsUiTokens.ScreenHorizontalPadding,
            vertical = 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(
                Modifier.padding(ClearGpsUiTokens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.GpsFixed, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            stringResource(R.string.car_location_source_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(state.status, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }

                val fix = state.fix
                if (fix != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            String.format(java.util.Locale.US, "%.6f, %.6f", fix.latitude, fix.longitude),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(shape = RoundedCornerShape(14.dp), color = colors.secondaryContainer) {
                            Text(
                                fix.accuracyMeters?.let { stringResource(R.string.car_location_accuracy, it.toInt()) }
                                    ?: stringResource(R.string.car_location_accuracy_unknown),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSecondaryContainer
                            )
                        }
                    }
                } else {
                    Text(
                        stringResource(R.string.car_location_open_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            stringResource(R.string.car_location_availability_note),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}
