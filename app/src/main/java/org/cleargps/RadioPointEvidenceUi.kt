package org.cleargps

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
internal fun RadioPointEvidenceCard(
    evidence: RadioScanEvidence?,
    observations: List<RadioPointObservation>
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.radio_evidence_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.radio_evidence_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.radio_evidence_location_semantics),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (evidence == null) {
                Text(
                    stringResource(R.string.radio_evidence_missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                val coordinateAccuracy = evidence.referenceAccuracyMeters
                val estimateAccuracy = evidence.estimateAccuracyMeters
                val primaryAccuracy = coordinateAccuracy ?: estimateAccuracy
                val accuracyLabel = if (primaryAccuracy != null) {
                    stringResource(R.string.radio_evidence_meters, primaryAccuracy.toInt())
                } else "—"
                val accuracyTitle = if (coordinateAccuracy != null) {
                    stringResource(R.string.radio_evidence_coordinate_accuracy)
                } else stringResource(R.string.radio_evidence_accuracy)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    EvidenceMetric(
                        label = stringResource(R.string.radio_evidence_matched),
                        value = evidence.matchedCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    EvidenceMetric(
                        label = accuracyTitle,
                        value = accuracyLabel,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (coordinateAccuracy != null && estimateAccuracy != null) {
                    Text(
                        stringResource(R.string.radio_evidence_estimate_accuracy, estimateAccuracy.toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Text(
                    stringResource(R.string.radio_evidence_mode, positionModeLabel(evidence.mode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                val referenceLabel = if (evidence.referenceSource.isNotBlank()) {
                    sourceLabel(evidence.referenceSource)
                } else stringResource(R.string.radio_evidence_reference_unknown)
                Text(
                    stringResource(R.string.radio_evidence_reference, referenceLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    stringResource(
                        R.string.radio_evidence_scan_counts,
                        evidence.wifiCount,
                        evidence.cellCount,
                        evidence.bleCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        stringResource(R.string.radio_evidence_sources),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (evidence.contributingSources.isEmpty()) {
                        Text(
                            stringResource(R.string.radio_evidence_sources_unknown),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        evidence.contributingSources.sorted().forEach { source ->
                            EvidenceBullet(sourceLabel(source))
                        }
                    }
                }
                if (evidence.matchedRadioTypes.isNotEmpty()) {
                    val radioTypeLabels = listOf(
                        if ("wifi" in evidence.matchedRadioTypes) stringResource(R.string.radio_evidence_type_wifi) else null,
                        if ("cell" in evidence.matchedRadioTypes) stringResource(R.string.radio_evidence_type_cell) else null,
                        if ("ble" in evidence.matchedRadioTypes) stringResource(R.string.radio_evidence_type_ble) else null
                    ).filterNotNull().joinToString(" · ")
                    Text(
                        stringResource(R.string.radio_evidence_radio_types, radioTypeLabels),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (evidence.sourceConflictDetected) {
                    EvidenceNotice(stringResource(R.string.radio_evidence_conflict), warning = true)
                }
                if (evidence.ambiguousFingerprint) {
                    EvidenceNotice(stringResource(R.string.radio_evidence_ambiguous), warning = true)
                }
                if (evidence.fallbackUsed) {
                    EvidenceNotice(stringResource(R.string.radio_evidence_fallback), warning = false)
                }
                if (evidence.signals.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.radio_evidence_signals, evidence.signals.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        for (signal in evidence.signals.take(24)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = colors.secondaryContainer
                                ) {
                                    Text(
                                        radioTypeLabel(signal.type),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSecondaryContainer
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        signal.identifier,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        stringResource(
                                            R.string.radio_evidence_signal_meta,
                                            signal.frequency.takeIf { it > 0 }?.toString() ?: "—",
                                            qualityLabel(signal.qualityStatus)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    "${signal.rssi} dBm",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                            }
                        }
                        if (evidence.signals.size > 24) {
                            Text(
                                stringResource(R.string.radio_evidence_more_signals, evidence.signals.size - 24),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                } else if (!evidence.recorded) {
                    Text(
                        stringResource(R.string.radio_evidence_scan_not_recorded),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                } else {
                    Text(
                        stringResource(R.string.radio_evidence_signals_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            if (observations.size >= 2) {
                androidx.compose.material3.HorizontalDivider(color = colors.outlineVariant)
                val recent = observations.sortedBy { it.observedAt }.takeLast(48)
                SmoothRadioMetricChart(
                    title = stringResource(R.string.radio_evidence_rssi_chart),
                    values = recent.map { it.rssi.toFloat() },
                    unit = "dBm"
                )
                val accuracy = recent.mapNotNull { it.accuracyMeters?.toFloat()?.takeIf { value -> value.isFinite() } }
                if (accuracy.size >= 2) {
                    SmoothRadioMetricChart(
                        title = stringResource(R.string.radio_evidence_accuracy_chart),
                        values = accuracy,
                        unit = "m"
                    )
                }
            }
        }
    }
}

@Composable
private fun EvidenceMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = colors.secondaryContainer) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSecondaryContainer)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSecondaryContainer)
        }
    }
}

@Composable
private fun EvidenceBullet(text: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.size(7.dp).background(colors.primary, CircleShape))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun EvidenceNotice(text: String, warning: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = if (warning) colors.tertiaryContainer else colors.secondaryContainer
    ) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (warning) colors.onTertiaryContainer else colors.onSecondaryContainer
        )
    }
}

@Composable
private fun SmoothRadioMetricChart(title: String, values: List<Float>, unit: String) {
    val colors = MaterialTheme.colorScheme
    val finite = values.filter { it.isFinite() }
    if (finite.size < 2) return
    val minValue = finite.minOrNull() ?: return
    val maxValue = finite.maxOrNull() ?: return
    val spread = (maxValue - minValue).coerceAtLeast(1f)
    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        reveal.animateTo(1f, animationSpec = tween(durationMillis = 620))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "${String.format(Locale.US, "%.0f", maxValue)} / ${String.format(Locale.US, "%.0f", minValue)} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        Canvas(Modifier.fillMaxWidth().height(76.dp)) {
            val left = 5f
            val right = size.width - 5f
            val top = 7f
            val bottom = size.height - 7f
            repeat(3) { index ->
                val y = top + (bottom - top) * index / 2f
                drawLine(colors.outlineVariant, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
            }
            val points = finite.mapIndexed { index, value ->
                val x = left + (right - left) * index / (finite.lastIndex.coerceAtLeast(1))
                val normalized = (value - minValue) / spread
                Offset(x, bottom - normalized * (bottom - top))
            }
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (index in 1 until points.size) {
                    val previous = points[index - 1]
                    val current = points[index]
                    val middleX = (previous.x + current.x) / 2f
                    cubicTo(middleX, previous.y, middleX, current.y, current.x, current.y)
                }
            }
            drawPath(
                path = path,
                color = colors.primary.copy(alpha = reveal.value.coerceIn(0f, 1f)),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            val last = points.last()
            drawCircle(colors.primary, radius = 4.dp.toPx(), center = last)
        }
    }
}

@Composable
private fun sourceLabel(source: String): String = when (source.lowercase(Locale.ROOT)) {
    "local", "local-radio", "local-fingerprint" -> stringResource(R.string.radio_evidence_source_local)
    "beacondb" -> stringResource(R.string.radio_evidence_source_beacondb)
    "opencellid" -> stringResource(R.string.radio_evidence_source_opencellid)
    "android", "passive-gps" -> stringResource(R.string.radio_evidence_source_android)
    "gnss", "trusted-gps" -> stringResource(R.string.radio_evidence_source_gnss)
    "radio-fusion" -> stringResource(R.string.radio_evidence_source_fusion)
    else -> source.replace('_', ' ').replace('-', ' ')
}

@Composable
private fun radioTypeLabel(type: String): String = when (type.lowercase(Locale.ROOT)) {
    "wifi" -> stringResource(R.string.radio_evidence_type_wifi)
    "cell" -> stringResource(R.string.radio_evidence_type_cell)
    "ble" -> stringResource(R.string.radio_evidence_type_ble)
    else -> type.uppercase(Locale.ROOT)
}

@Composable
private fun qualityLabel(status: String): String = when (status.lowercase(Locale.ROOT)) {
    "trusted" -> stringResource(R.string.radio_evidence_quality_trusted)
    "suspect" -> stringResource(R.string.radio_evidence_quality_suspect)
    "outlier" -> stringResource(R.string.radio_evidence_quality_outlier)
    "secondary_cluster" -> stringResource(R.string.radio_evidence_quality_secondary)
    "unlocated" -> stringResource(R.string.radio_evidence_quality_unlocated)
    else -> stringResource(R.string.radio_evidence_quality_unknown)
}

@Composable
private fun positionModeLabel(mode: String): String = when (mode.lowercase(Locale.ROOT)) {
    "auto", "auto_all" -> stringResource(R.string.radio_evidence_mode_auto)
    "gps" -> stringResource(R.string.radio_evidence_mode_gps)
    "radio" -> stringResource(R.string.radio_evidence_mode_radio)
    "android_auto" -> stringResource(R.string.radio_evidence_mode_android_auto)
    "android_auto_radio" -> stringResource(R.string.radio_evidence_mode_android_auto_radio)
    "android_auto_gps" -> stringResource(R.string.radio_evidence_mode_android_auto_gps)
    else -> mode
}
