package org.cleargps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun CarScreen(
    selectedTab: CarSubTab,
    onTabSelected: (CarSubTab) -> Unit,
    androidAutoContent: @Composable () -> Unit,
    obd2Content: @Composable () -> Unit
) {
    Column {
        PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
            Tab(selected = selectedTab == CarSubTab.ANDROID_AUTO, onClick = { onTabSelected(CarSubTab.ANDROID_AUTO) }, text = { Text(stringResource(R.string.car_tab_android_auto)) })
            Tab(selected = selectedTab == CarSubTab.OBD2, onClick = { onTabSelected(CarSubTab.OBD2) }, text = { Text(stringResource(R.string.car_tab_obd2)) })
        }
        Box(Modifier.weight(1f)) {
            when (selectedTab) {
                CarSubTab.ANDROID_AUTO -> androidAutoContent()
                CarSubTab.OBD2 -> obd2Content()
            }
        }
    }
}

@Composable
internal fun AndroidAutoPhonePanel() {
    val state by VehicleLocationRepository.state.collectAsState()
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(ClearGpsUiTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)) {
        Surface(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(ClearGpsUiTokens.CardCornerRadius), color = colors.surfaceContainerHigh) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.car_location_source_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(state.status, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                val fix = state.fix
                if (fix != null) {
                    Text(String.format(java.util.Locale.US, "%.6f, %.6f", fix.latitude, fix.longitude), style = MaterialTheme.typography.headlineSmall)
                    Text(fix.accuracyMeters?.let { stringResource(R.string.car_location_accuracy, it.toInt()) } ?: stringResource(R.string.car_location_accuracy_unknown), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    Text(stringResource(R.string.car_location_open_hint), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
        }
        Text(stringResource(R.string.car_location_availability_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}
