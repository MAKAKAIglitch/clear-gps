package org.cleargps

import android.app.ActivityManager
import android.content.Context

/** Runtime memory-pressure policy. It samples current headroom and never reserves heap eagerly. */
internal object RadioDatabaseMemoryController {
    const val MAX_DATABASE_WORK_BUDGET_BYTES = 1024L * 1024L * 1024L
    private const val ROW_ESTIMATE_BYTES = 4L * 1024L

    enum class Pressure { NORMAL, ELEVATED, CRITICAL }

    data class Snapshot(
        val availableDeviceBytes: Long,
        val appHeapUsedBytes: Long,
        val appHeapMaxBytes: Long,
        val effectiveWorkBudgetBytes: Long,
        val recommendedBatchSize: Int,
        val pressure: Pressure,
        val lowMemory: Boolean
    )

    fun sample(context: Context): Snapshot {
        val app = context.applicationContext
        val manager = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager?.getMemoryInfo(memory)
        val runtime = Runtime.getRuntime()
        val heapUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val heapMax = runtime.maxMemory().coerceAtLeast(1L)
        val available = memory.availMem.coerceAtLeast(0L)
        val heapHeadroom = (heapMax - heapUsed).coerceAtLeast(0L)
        val budget = minOf(MAX_DATABASE_WORK_BUDGET_BYTES, available / 4L, heapHeadroom / 3L)
            .coerceAtLeast(0L)
        val pressure = when {
            memory.lowMemory || available < 64L * 1024L * 1024L ||
                heapHeadroom < 48L * 1024L * 1024L -> Pressure.CRITICAL
            available < 384L * 1024L * 1024L ||
                heapHeadroom < 256L * 1024L * 1024L -> Pressure.ELEVATED
            else -> Pressure.NORMAL
        }
        val batchSize = when (pressure) {
            Pressure.CRITICAL -> 128
            Pressure.ELEVATED -> 512
            Pressure.NORMAL -> (budget / ROW_ESTIMATE_BYTES).toInt().coerceIn(512, 4_096)
        }
        return Snapshot(available, heapUsed, heapMax, budget, batchSize, pressure, memory.lowMemory)
    }

    fun formatBytes(bytes: Long): String {
        val mib = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return if (mib >= 1024.0) "%.1f ГБ".format(java.util.Locale.ROOT, mib / 1024.0)
        else "%.0f МБ".format(java.util.Locale.ROOT, mib)
    }
}
