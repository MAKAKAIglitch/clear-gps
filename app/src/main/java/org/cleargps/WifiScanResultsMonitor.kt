package org.cleargps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class WifiScanBroadcast(
    val resultsUpdated: Boolean,
    val receivedAtElapsedRealtimeMicros: Long
)

/**
 * Process-scoped Wi-Fi result source.
 *
 * Android 11+ uses WifiManager.ScanResultsCallback; older versions use
 * SCAN_RESULTS_AVAILABLE_ACTION. Active scan requests are paced separately by
 * RadioFixReliability. Events only announce that the system cache may have changed.
 */
internal class WifiScanResultsMonitor(context: Context) {
    private data class PendingWaiter(
        val afterElapsedRealtimeMicros: Long,
        val continuation: CancellableContinuation<WifiScanBroadcast>
    )

    private val appContext = context.applicationContext
    private val lock = Any()
    private var registered = false
    private var activeWifiManager: WifiManager? = null
    private var scanResultsCallback: WifiManager.ScanResultsCallback? = null
    private var latestBroadcast: WifiScanBroadcast? = null
    private val pendingWaiters = LinkedHashSet<PendingWaiter>()
    private val mutableLatestResults = MutableStateFlow<List<ScanResult>>(emptyList())
    val latestResults: StateFlow<List<ScanResult>> = mutableLatestResults.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            handleScanResultsBroadcast(intent)
        }
    }

    /**
     * Registers one long-lived event listener. Android 11+ callback is preferred; if it cannot
     * be registered, fall back to the system broadcast receiver.
     */
    fun ensureRegistered(wifiManager: WifiManager): Boolean = synchronized(lock) {
        if (registered) return@synchronized true
        activeWifiManager = wifiManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val callback = object : WifiManager.ScanResultsCallback() {
                    override fun onScanResultsAvailable() {
                        val results = readScanResults(wifiManager)
                        handleScanResultsAvailable(resultsUpdated = true, results = results)
                    }
                }
                val accepted = wifiManager.registerScanResultsCallback(
                    Executor { command -> command.run() },
                    callback
                )
                if (accepted) {
                    scanResultsCallback = callback
                    registered = true
                    mutableLatestResults.value = readScanResults(wifiManager)
                    return@synchronized true
                }
                Log.w(TAG, "WifiManager rejected ScanResultsCallback registration; falling back to broadcast")
            } catch (error: SecurityException) {
                Log.w(TAG, "Unable to register Wi-Fi scan callback (permission); falling back to broadcast", error)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Unable to register Wi-Fi scan callback; falling back to broadcast", error)
            }
        }

        return@synchronized try {
            val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // The system-owned action is only a wake-up hint; scan data is re-read from WifiManager.
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                appContext.registerReceiver(receiver, filter)
            }
            registered = true
            mutableLatestResults.value = readScanResults(wifiManager)
            true
        } catch (error: SecurityException) {
            Log.w(TAG, "Unable to register Wi-Fi scan receiver (permission)", error)
            false
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to register Wi-Fi scan receiver", error)
            false
        }
    }

    fun currentResults(wifiManager: WifiManager): List<ScanResult> {
        val cached = mutableLatestResults.value
        if (cached.isNotEmpty()) return cached
        return readScanResults(wifiManager)
    }

    private fun readScanResults(wifiManager: WifiManager): List<ScanResult> = try {
        wifiManager.scanResults.toList()
    } catch (_: SecurityException) {
        emptyList()
    } catch (_: RuntimeException) {
        emptyList()
    }

    internal fun handleScanResultsBroadcast(
        intent: Intent?,
        receivedAtElapsedRealtimeMicros: Long = SystemClock.elapsedRealtimeNanos() / 1_000L
    ) {
        if (intent?.action != WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) return
        val updated = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
        val results = if (updated) activeWifiManager?.let(::readScanResults) else null
        handleScanResultsAvailable(updated, results, receivedAtElapsedRealtimeMicros)
    }

    internal fun handleScanResultsAvailable(
        resultsUpdated: Boolean,
        results: List<ScanResult>? = null,
        receivedAtElapsedRealtimeMicros: Long = SystemClock.elapsedRealtimeNanos() / 1_000L
    ) {
        if (resultsUpdated && results != null) mutableLatestResults.value = results.toList()
        val event = WifiScanBroadcast(resultsUpdated, receivedAtElapsedRealtimeMicros)
        val waiters = synchronized(lock) {
            latestBroadcast = event
            pendingWaiters.filter {
                event.receivedAtElapsedRealtimeMicros > it.afterElapsedRealtimeMicros
            }.also { pendingWaiters.removeAll(it.toSet()) }
        }
        waiters.forEach { waiter ->
            waiter.continuation.let { continuation ->
                if (continuation.isActive) continuation.resume(event)
            }
        }
    }

    suspend fun awaitSuccessfulResultAfter(
        startedAtElapsedRealtimeMicros: Long,
        timeoutMillis: Long
    ): Boolean {
        require(startedAtElapsedRealtimeMicros >= 0L)
        require(timeoutMillis >= 0L)
        val deadlineElapsedMillis = SystemClock.elapsedRealtime() + timeoutMillis
        var cursorMicros = startedAtElapsedRealtimeMicros
        while (true) {
            val remainingMillis = deadlineElapsedMillis - SystemClock.elapsedRealtime()
            if (remainingMillis <= 0L) return false
            val event = awaitResultAfter(cursorMicros, remainingMillis) ?: return false
            cursorMicros = event.receivedAtElapsedRealtimeMicros
            if (event.resultsUpdated) return true
        }
    }

    suspend fun awaitResultAfter(
        startedAtElapsedRealtimeMicros: Long,
        timeoutMillis: Long
    ): WifiScanBroadcast? {
        require(startedAtElapsedRealtimeMicros >= 0L)
        require(timeoutMillis >= 0L)
        return withTimeoutOrNull(timeoutMillis) {
            suspendCancellableCoroutine { continuation ->
                val immediate = synchronized(lock) {
                    latestBroadcast?.takeIf {
                        it.receivedAtElapsedRealtimeMicros > startedAtElapsedRealtimeMicros
                    } ?: run {
                        PendingWaiter(startedAtElapsedRealtimeMicros, continuation).also(pendingWaiters::add)
                        null
                    }
                }
                if (immediate != null) continuation.resume(immediate)
                continuation.invokeOnCancellation {
                    synchronized(lock) {
                        pendingWaiters.removeAll { it.continuation === continuation }
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "WifiScanMonitor"
    }
}
