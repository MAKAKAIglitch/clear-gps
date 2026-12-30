package org.cleargps

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Durable debounce queue for manual radio-point deletions. */
internal class RadioPointDeletionBatcher(
    context: Context,
    private val database: LocalRadioDatabase,
    private val scope: CoroutineScope,
    private val onQueueChanged: (Set<Long>, Boolean) -> Unit
) {
    private val preferences = context.getSharedPreferences("radio_point_deletion_queue", Context.MODE_PRIVATE)
    private val lock = Any()
    private val flushMutex = Mutex()
    private val pending = LinkedHashSet<Long>().apply { addAll(readPendingIds()) }
    private var debounceJob: Job? = null

    init {
        onQueueChanged(snapshot(), false)
        if (snapshot().isNotEmpty()) scheduleFlush()
    }

    fun enqueue(id: Long) {
        if (id <= 0L) return
        val flushImmediately: Boolean
        synchronized(lock) {
            pending.add(id)
            preferences.edit().putString(PREF_KEY, pending.joinToString(",")).commit()
            flushImmediately = pending.size >= MAX_BATCH_SIZE
            if (!flushImmediately) {
                debounceJob?.cancel()
                debounceJob = scope.launch {
                    delay(DEBOUNCE_MILLIS)
                    flush()
                }
            }
        }
        onQueueChanged(snapshot(), false)
        if (flushImmediately) {
            synchronized(lock) { debounceJob?.cancel(); debounceJob = null }
            scope.launch { flush() }
        }
    }

    private fun scheduleFlush() {
        synchronized(lock) {
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(DEBOUNCE_MILLIS)
                flush()
            }
        }
    }

    private suspend fun flush() = flushMutex.withLock {
        while (true) {
            val batch = synchronized(lock) { pending.take(MAX_BATCH_SIZE) }
            if (batch.isEmpty()) return@withLock
            try {
                withContext(Dispatchers.IO) { database.deletePoints(batch) }
            } catch (_: Exception) {
                scheduleFlush()
                return@withLock
            }
            synchronized(lock) {
                pending.removeAll(batch.toSet())
                preferences.edit().putString(PREF_KEY, pending.joinToString(",")).commit()
            }
            onQueueChanged(snapshot(), true)
            if (batch.size < MAX_BATCH_SIZE) return@withLock
        }
    }

    private fun snapshot(): Set<Long> = synchronized(lock) { pending.toSet() }

    private fun readPendingIds(): Set<Long> =
        (preferences.getString(PREF_KEY, "") ?: "").split(',')
            .mapNotNull { it.toLongOrNull() }.filter { it > 0L }.toSet()

    companion object {
        const val PREF_KEY = "pending_point_ids"
        private const val DEBOUNCE_MILLIS = 10_000L
        private const val MAX_BATCH_SIZE = 10
    }
}
