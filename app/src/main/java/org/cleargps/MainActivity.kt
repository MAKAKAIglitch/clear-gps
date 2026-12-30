package org.cleargps

import android.graphics.Color
import android.os.Bundle
import android.os.Build
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView

class MainActivity : AppCompatActivity() {
    private var mapView: MapView? = null
    private var mapStarted = false
    private var mapResumed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && CrashLoopGuard.isSafeModeActive(this)) {
            Toast.makeText(this, R.string.crash_loop_safe_mode_notice, Toast.LENGTH_LONG).show()
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setLegacySystemBarColors()

        MapLibre.getInstance(this)
        // Configure the resource interceptor only after the SDK has initialized its HTTP module.
        NetworkGate.installMapLibre(applicationContext)
        setContent {
            ClearGpsApp(onMapViewCreated = ::attachMapView, onMapViewDisposed = ::detachMapView)
        }
    }

    @Suppress("DEPRECATION")
    private fun setLegacySystemBarColors() {
        // Android 15+ enforces edge-to-edge transparent system bars for this target SDK.
        // Keep explicit transparent colors only for Android 8 through 14.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT
        }
    }

    private fun attachMapView(view: MapView) {
        if (mapView === view) return
        mapView = view
        view.onCreate(null)
        if (mapStarted) view.onStart()
        if (mapResumed) view.onResume()
    }

    private fun detachMapView(view: MapView) {
        if (mapView !== view) return
        if (mapResumed) view.onPause()
        if (mapStarted) view.onStop()
        view.onDestroy()
        mapView = null
    }

    override fun onStart() {
        super.onStart()
        mapStarted = true
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapResumed = true
        mapView?.onResume()
    }

    override fun onPause() {
        mapResumed = false
        mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapStarted = false
        mapView?.onStop()
        super.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        mapView?.onSaveInstanceState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        mapView?.onDestroy()
        mapView = null
        super.onDestroy()
    }
}
