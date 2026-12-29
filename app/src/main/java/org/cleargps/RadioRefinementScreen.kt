package org.cleargps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun RadioRefinementScreen(
    beaconConsentEnabled: Boolean,
    beaconAutoEnabled: Boolean,
    openCellIdEnabled: Boolean,
    openCellIdAutoEnabled: Boolean,
    openCellIdKeyConfigured: Boolean,
    openCellIdKeyInput: String,
    beaconIntervalMinutes: Int,
    beaconMaxRequests: Int,
    openCellIdIntervalMinutes: Int,
    openCellIdMaxRequests: Int,
    openCellIdRequestsUsedToday: Int,
    isRunning: Boolean,
    runningProvider: String?,
    statusMessage: String,
    events: List<RadioRefinementEvent>,
    onBeaconConsent: (Boolean) -> Unit,
    onBeaconAutoEnabled: (Boolean) -> Unit,
    onBeaconInterval: (Int) -> Unit,
    onBeaconMaxRequests: (Int) -> Unit,
    onStartBeaconDb: () -> Unit,
    onOpenCellIdEnabled: (Boolean) -> Unit,
    onOpenCellIdAutoEnabled: (Boolean) -> Unit,
    onOpenCellIdKeyInput: (String) -> Unit,
    onSaveOpenCellIdKey: () -> Unit,
    onForgetOpenCellIdKey: () -> Unit,
    onOpenCellIdInterval: (Int) -> Unit,
    onOpenCellIdMaxRequests: (Int) -> Unit,
    onStartOpenCellId: () -> Unit,
    onStop: () -> Unit,
    onClearEvents: () -> Unit,
    embeddedInDatabase: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val screenModifier = if (embeddedInDatabase) {
        Modifier.fillMaxWidth().padding(vertical = 8.dp)
    } else {
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ClearGpsUiTokens.ScreenHorizontalPadding, vertical = ClearGpsUiTokens.ScreenVerticalPadding)
    }
    Column(
        screenModifier,
        verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.refinement_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.refinement_intro),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }

        RefinementProviderCard(
            title = "BeaconDB · Wi-Fi",
            subtitle = stringResource(R.string.refinement_beacon_strategy),
            icon = { Icon(Icons.Outlined.Wifi, null, tint = colors.primary) }
        ) {
            RefinementSwitchRow(
                title = stringResource(R.string.refinement_beacon_network),
                checked = beaconConsentEnabled,
                enabled = !isRunning,
                onCheckedChange = onBeaconConsent
            )
            RefinementSwitchRow(
                title = stringResource(R.string.refinement_beacon_auto),
                checked = beaconAutoEnabled,
                enabled = !isRunning,
                onCheckedChange = onBeaconAutoEnabled
            )
            Text(
                stringResource(R.string.refinement_beacon_auto_detail),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Text(
                stringResource(R.string.refinement_beacon_manual_detail),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onStartBeaconDb,
                enabled = !isRunning && beaconConsentEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Refresh, null)
                Text(
                    if (runningProvider == "beacondb") stringResource(R.string.refinement_beacon_running) else stringResource(R.string.refinement_beacon_start),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            RefinementSlider(
                label = stringResource(R.string.refinement_interval_label),
                value = beaconIntervalMinutes,
                valueLabel = stringResource(R.string.refinement_interval_value, beaconIntervalMinutes),
                onValueChange = onBeaconInterval
            )
            RefinementSlider(
                label = stringResource(R.string.refinement_max_requests_label),
                value = beaconMaxRequests,
                valueLabel = stringResource(R.string.refinement_max_requests_value, beaconMaxRequests, RadioRefinementSettings.MAX_REQUESTS_PER_RUN),
                range = 1f..RadioRefinementSettings.MAX_REQUESTS_PER_RUN.toFloat(),
                steps = RadioRefinementSettings.MAX_REQUESTS_PER_RUN - 2,
                onValueChange = onBeaconMaxRequests
            )
            Text(
                stringResource(R.string.refinement_beacon_quota_detail),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )

        }

        RefinementProviderCard(
            title = stringResource(R.string.refinement_opencellid_title),
            subtitle = stringResource(R.string.refinement_opencellid_subtitle),
            icon = { Icon(Icons.Outlined.SignalCellularAlt, null, tint = colors.primary) }
        ) {
            RefinementSwitchRow(
                title = stringResource(R.string.refinement_opencellid_network),
                checked = openCellIdEnabled,
                enabled = !isRunning,
                onCheckedChange = onOpenCellIdEnabled
            )
            RefinementSwitchRow(
                title = stringResource(R.string.refinement_opencellid_auto),
                checked = openCellIdAutoEnabled,
                enabled = !isRunning,
                onCheckedChange = onOpenCellIdAutoEnabled
            )
            Text(
                stringResource(R.string.refinement_opencellid_auto_detail),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Text(
                if (openCellIdKeyConfigured) stringResource(R.string.refinement_key_saved)
                else stringResource(R.string.refinement_key_required),
                style = MaterialTheme.typography.bodySmall,
                color = if (openCellIdKeyConfigured) colors.primary else colors.onSurfaceVariant
            )
            OutlinedTextField(
                value = openCellIdKeyInput,
                onValueChange = onOpenCellIdKeyInput,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.refinement_key_label)) },
                visualTransformation = PasswordVisualTransformation()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSaveOpenCellIdKey,
                    enabled = openCellIdKeyInput.isNotBlank() && !isRunning,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.refinement_save_key)) }
                if (openCellIdKeyConfigured) {
                    OutlinedButton(onClick = onForgetOpenCellIdKey, enabled = !isRunning) {
                        Icon(Icons.Outlined.DeleteOutline, null)
                        Text(stringResource(R.string.refinement_delete_key))
                    }
                }
            }
            FilledTonalButton(
                onClick = onStartOpenCellId,
                enabled = !isRunning && openCellIdEnabled && openCellIdKeyConfigured &&
                    openCellIdRequestsUsedToday < OpenCellIdLocalDbAutoLookupBudget.MAX_REQUESTS_PER_UTC_DAY,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Refresh, null)
                Text(
                    if (runningProvider == "opencellid") stringResource(R.string.refinement_opencellid_running) else stringResource(R.string.refinement_opencellid_start),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Text(
                stringResource(R.string.refinement_opencellid_quota),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Text(
                stringResource(R.string.refinement_opencellid_used_today, openCellIdRequestsUsedToday),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            RefinementSlider(
                label = stringResource(R.string.refinement_interval_label),
                value = openCellIdIntervalMinutes,
                valueLabel = stringResource(R.string.refinement_interval_value, openCellIdIntervalMinutes),
                onValueChange = onOpenCellIdInterval
            )
            RefinementSlider(
                label = stringResource(R.string.refinement_max_requests_label),
                value = openCellIdMaxRequests,
                valueLabel = stringResource(R.string.refinement_max_requests_value, openCellIdMaxRequests, RadioRefinementSettings.MAX_REQUESTS_PER_RUN),
                range = 1f..RadioRefinementSettings.MAX_REQUESTS_PER_RUN.toFloat(),
                steps = RadioRefinementSettings.MAX_REQUESTS_PER_RUN - 2,
                onValueChange = onOpenCellIdMaxRequests
            )

        }

        if (isRunning) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.secondaryContainer
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.refinement_running_provider, if (runningProvider == "beacondb") "BeaconDB" else "OpenCellID"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = onStop) { Text(stringResource(R.string.refinement_stop)) }
                }
            }
        }

        if (statusMessage.isNotBlank()) {
            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerHigh
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.refinement_log_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearEvents, enabled = events.isNotEmpty() && !isRunning) {
                        Text(stringResource(R.string.refinement_clear_log))
                    }
                }
                Text(
                    stringResource(R.string.refinement_log_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                HorizontalDivider(color = colors.outlineVariant)
                if (events.isEmpty()) {
                    Text(stringResource(R.string.refinement_log_empty), color = colors.onSurfaceVariant)
                } else {
                    events.take(80).forEach { event ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val statusColor = when (event.status) {
                                    "success" -> colors.primary
                                    "warning", "error" -> colors.error
                                    else -> colors.onSurfaceVariant
                                }
                                Text(
                                    event.provider,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
                                        .format(Date(event.timestampMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Text(event.message, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun RefinementProviderCard(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerHigh
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceContainer) {
                    androidx.compose.foundation.layout.Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        icon()
                    }
                }
                Column(Modifier.padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            content()
        }
    }
}

@Composable
private fun RefinementSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun RefinementSlider(
    label: String,
    value: Int,
    valueLabel: String,
    range: ClosedFloatingPointRange<Float> = RadioRefinementSettings.MIN_INTERVAL_MINUTES.toFloat()..RadioRefinementSettings.MAX_INTERVAL_MINUTES.toFloat(),
    steps: Int = RadioRefinementSettings.MAX_INTERVAL_MINUTES - 2,
    onValueChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onValueChange(it.toInt().coerceIn(range.start.toInt(), range.endInclusive.toInt())) },
            valueRange = range,
            steps = steps
        )
    }
}
