package org.cleargps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun GnssReplayPanel(
    monitorEnabled: Boolean, radioOnly: Boolean, radioCaptureAvailable: Boolean,
    recording: Boolean, canStart: Boolean,
    hasSavedLog: Boolean, sizeBytes: Long, stopReason: String, replayResult: String,
    onStart: () -> Unit, onStop: () -> Unit, onExport: () -> Unit,
    onImport: () -> Unit, onDelete: () -> Unit
) {
    var showConsent by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = colors.surfaceContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.gnss_replay_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.replay_recording_disabled_detail),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            Text(
                if (radioCaptureAvailable) {
                    stringResource(R.string.replay_radio_auto_detail)
                } else {
                    stringResource(R.string.replay_radio_other_detail)
                },
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            Text(
                stringResource(R.string.replay_import_detail),
                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
            )
            val sizeKiB = "%.1f".format(java.util.Locale.ROOT, sizeBytes / 1024.0)
            Text(
                when {
                    recording -> stringResource(R.string.replay_recording_size, sizeKiB)
                    hasSavedLog -> stringResource(R.string.replay_saved_size, sizeKiB)
                    stopReason == "SIZE_LIMIT" -> stringResource(R.string.replay_stopped_size)
                    stopReason == "INTERRUPTED" -> stringResource(R.string.replay_interrupted)
                    stopReason == "SERVICE_STOP" -> stringResource(R.string.replay_service_stopped)
                    else -> stringResource(R.string.replay_not_active)
                },
                style = MaterialTheme.typography.bodySmall
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (recording) {
                    FilledTonalButton(onClick = onStop, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.common_stop)) }
                } else {
                    FilledTonalButton(
                        onClick = { showConsent = true }, enabled = canStart && monitorEnabled && !radioOnly,
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.gnss_replay_start)) }
                }
                OutlinedButton(onClick = onExport, enabled = hasSavedLog && !recording, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.common_export))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImport, enabled = monitorEnabled && !radioOnly && !recording, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.gnss_replay_open))
                }
                TextButton(onClick = { showDeleteConfirm = true }, enabled = hasSavedLog && !recording) {
                    Text(stringResource(R.string.common_delete_file))
                }
            }
            if (!monitorEnabled || radioOnly) Text(
                stringResource(R.string.replay_gps_mode_hint),
                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
            )
            if (replayResult.isNotBlank()) Text(replayResult, style = MaterialTheme.typography.bodySmall, color = colors.primary)
        }
    }
    if (showConsent) AlertDialog(
        onDismissRequest = { showConsent = false },
        title = { Text(stringResource(R.string.gnss_replay_consent_title)) },
        text = { Text(
            stringResource(if (radioCaptureAvailable) R.string.replay_consent_body_auto else R.string.replay_consent_body_no_radio)
        ) },
        confirmButton = { TextButton(onClick = { showConsent = false; onStart() }) { Text(stringResource(R.string.gnss_replay_start)) } },
        dismissButton = { TextButton(onClick = { showConsent = false }) { Text(stringResource(R.string.common_cancel)) } }
    )
    if (showDeleteConfirm) AlertDialog(
        onDismissRequest = { showDeleteConfirm = false },
        title = { Text(stringResource(R.string.gnss_replay_delete_title)) },
        text = { Text(stringResource(R.string.gnss_replay_delete_body)) },
        confirmButton = { TextButton(onClick = { onDelete(); showDeleteConfirm = false }) { Text(stringResource(R.string.common_delete)) } },
        dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.common_cancel)) } }
    )
}
