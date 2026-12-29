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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.cleargps.core.RiskFeedbackLabel

@Composable
internal fun RiskFeedbackPanel(
    filterState: String,
    riskScore: Int,
    riskSource: String,
    riskReasons: List<String>,
    riskBreakdown: org.cleargps.core.RiskBreakdown?,
    monitorEnabled: Boolean,
    radioOnly: Boolean,
    savedCount: Int,
    onLabel: (RiskFeedbackLabel) -> Unit,
    onExport: () -> Unit,
    onClear: () -> Unit
) {
    val activeEvent = monitorEnabled && !radioOnly &&
        (filterState == "SUSPECT" || filterState == "ZONE_RISK" || riskScore >= 30)
    val signature = "$filterState|$riskScore|$riskSource|$riskReasons"
    var submittedSignature by remember { mutableStateOf<String?>(null) }
    var pendingLabel by remember { mutableStateOf<RiskFeedbackLabel?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(signature) { submittedSignature = null }

    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = colors.surfaceContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.risk_feedback_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.risk_feedback_explainer),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (activeEvent && submittedSignature != signature) {
                Text(stringResource(R.string.risk_feedback_current_event, when (filterState) {
                    "WAITING" -> stringResource(R.string.home_filter_waiting)
                    "NORMAL" -> stringResource(R.string.home_filter_normal)
                    "SUSPECT" -> stringResource(R.string.home_filter_suspect)
                    "ZONE_RISK" -> stringResource(R.string.home_filter_zone_risk)
                    "CORRECTING" -> stringResource(R.string.home_filter_correcting)
                    "NO_FALLBACK" -> stringResource(R.string.home_filter_no_fallback)
                    else -> filterState
                }, riskScore), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pendingLabel = RiskFeedbackLabel.FALSE_ALARM }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.risk_feedback_false_alarm))
                    }
                    FilledTonalButton(onClick = { pendingLabel = RiskFeedbackLabel.SUSPECTED_SPOOFING }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.risk_feedback_confirmed))
                    }
                }
            } else if (activeEvent && submittedSignature == signature) {
                Text(
                    stringResource(R.string.risk_feedback_already_saved),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
            } else {
                Text(stringResource(R.string.risk_feedback_available),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Text(stringResource(R.string.risk_feedback_saved_count, savedCount), style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.risk_feedback_privacy),
                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport, enabled = savedCount > 0, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.risk_feedback_export))
                }
                TextButton(onClick = { confirmClear = true }, enabled = savedCount > 0) { Text(stringResource(R.string.common_clear)) }
            }
        }
    }

    pendingLabel?.let { label ->
        AlertDialog(
            onDismissRequest = { pendingLabel = null },
            title = { Text(if (label == RiskFeedbackLabel.FALSE_ALARM) stringResource(R.string.risk_feedback_event_false_title) else stringResource(R.string.risk_feedback_event_suspected_title)) },
            text = { Text(stringResource(R.string.risk_feedback_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onLabel(label)
                    submittedSignature = signature
                    pendingLabel = null
                }) { Text(stringResource(R.string.risk_feedback_save_label)) }
            },
            dismissButton = { TextButton(onClick = { pendingLabel = null }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.risk_feedback_clear_title)) },
            text = { Text(stringResource(R.string.risk_feedback_clear_confirm, savedCount)) },
            confirmButton = {
                TextButton(onClick = {
                    onClear()
                    confirmClear = false
                    submittedSignature = null
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}
