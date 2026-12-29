package org.cleargps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun RiskBreakdownPanel(
    breakdown: org.cleargps.core.RiskBreakdown?,
    currentRiskScore: Int,
    monitorEnabled: Boolean,
    radioOnly: Boolean
) {
    if (!monitorEnabled || radioOnly || breakdown == null ||
        !breakdown.available || breakdown.finalScore != currentRiskScore
    ) return

    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = colors.surfaceContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.risk_breakdown_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.risk_breakdown_explainer),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            BreakdownRow(stringResource(R.string.risk_motion), breakdown.motionEvaluated, breakdown.motionScore,
                breakdown.motionReason, stringResource(R.string.risk_not_eval_motion))
            BreakdownRow(stringResource(R.string.risk_cross_source), breakdown.crossSourceEvaluated, breakdown.crossSourceScore,
                breakdown.crossSourceReason, stringResource(R.string.risk_not_eval_cross))
            BreakdownRow(stringResource(R.string.risk_radio), breakdown.radioPositionEvaluated, breakdown.radioPositionScore,
                breakdown.radioPositionReason, stringResource(R.string.risk_not_eval_radio))
            BreakdownRow(stringResource(R.string.risk_obd), breakdown.obdSpeedEvaluated, breakdown.obdSpeedScore,
                breakdown.obdSpeedReason, stringResource(R.string.risk_not_eval_obd))
            BreakdownRow(stringResource(R.string.risk_rf), breakdown.gnssSignalEvaluated, breakdown.gnssSignalScore,
                breakdown.gnssSignalReason, stringResource(R.string.risk_not_eval_gnss))
            BreakdownRow(stringResource(R.string.risk_airport), breakdown.airportProximityEvaluated, breakdown.airportProximityScore,
                breakdown.airportProximityReason, stringResource(R.string.risk_not_eval_airport), maxScore = 10)

            if (breakdown.motionCrossSourceBonus > 0) Text(
                stringResource(R.string.risk_bonus_motion, breakdown.motionCrossSourceBonus),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (breakdown.radioCorroborationBonus > 0) Text(
                stringResource(R.string.risk_bonus_radio, breakdown.radioCorroborationBonus),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (breakdown.obdSpeedCorroborationBonus > 0) Text(
                stringResource(R.string.risk_bonus_obd, breakdown.obdSpeedCorroborationBonus),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (breakdown.gnssCorroborationBonus > 0) Text(
                stringResource(R.string.risk_bonus_gnss, breakdown.gnssCorroborationBonus),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (breakdown.zoneFloorActive) Text(
                if (breakdown.zoneRaisedScore) {
                    stringResource(R.string.risk_zone_floor_raised, breakdown.combinedBeforeZone)
                } else {
                    stringResource(R.string.risk_zone_floor_applied, breakdown.combinedBeforeZone)
                },
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (breakdown.clampedAtHundred) Text(
                stringResource(R.string.risk_clamped),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            if (breakdown.temporalHoldFloorApplied) Text(
                stringResource(R.string.risk_hysteresis),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.risk_combined), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text("${breakdown.rawCombinedScore}/100", style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.risk_displayed), style = MaterialTheme.typography.titleSmall)
                Text("${breakdown.finalScore}/100", style = MaterialTheme.typography.titleSmall)
            }
            LinearProgressIndicator(
                progress = { breakdown.finalScore.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    title: String,
    evaluated: Boolean,
    score: Int,
    reason: String?,
    notEvaluatedText: String,
    maxScore: Int = 100
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (evaluated) Text("${score}/${maxScore}", style = MaterialTheme.typography.bodySmall)
        }
        if (!evaluated) {
            Text(notEvaluatedText, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        } else {
            LinearProgressIndicator(
                progress = { score.coerceIn(0, maxScore) / maxScore.toFloat() }, modifier = Modifier.fillMaxWidth()
            )
            Text(
                reason ?: stringResource(R.string.risk_not_triggered),
                style = MaterialTheme.typography.labelSmall,
                color = if (score >= 60) colors.error else colors.onSurfaceVariant
            )
        }
    }
}
