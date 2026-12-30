package org.cleargps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Isolated from the large root screen to keep generated Compose methods below JVM limits. */
@Composable
internal fun RadioDatabaseMemoryStatus() {
    val context = LocalContext.current.applicationContext
    var snapshot by remember(context) {
        mutableStateOf(RadioDatabaseMemoryController.sample(context))
    }
    LaunchedEffect(context) {
        while (true) {
            snapshot = RadioDatabaseMemoryController.sample(context)
            delay(3_000L)
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            "RAM: свободно " + RadioDatabaseMemoryController.formatBytes(snapshot.availableDeviceBytes) +
                " · Clear GPS: " + RadioDatabaseMemoryController.formatBytes(snapshot.appHeapUsedBytes) +
                " / " + RadioDatabaseMemoryController.formatBytes(snapshot.appHeapMaxBytes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Бюджет БД: до " + RadioDatabaseMemoryController.formatBytes(snapshot.effectiveWorkBudgetBytes) +
                " · пакет " + snapshot.recommendedBatchSize + " · " + when (snapshot.pressure) {
                    RadioDatabaseMemoryController.Pressure.NORMAL -> "нормальная нагрузка"
                    RadioDatabaseMemoryController.Pressure.ELEVATED -> "повышенная нагрузка"
                    RadioDatabaseMemoryController.Pressure.CRITICAL -> "критическая нагрузка"
                },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
