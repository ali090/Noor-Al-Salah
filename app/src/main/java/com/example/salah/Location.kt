package com.example.salah

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/**
 * تحديد الموقع بدون خدمات Google: نستخدم LocationManager الموجود بنظام أندرويد نفسه.
 * GPS يحتاج مكان مفتوح وقد ياخذ دقيقة، وإذا ما تحدد نرجع null.
 */
@SuppressLint("MissingPermission")
fun fetchLocation(context: Context, onResult: (Location?) -> Unit) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).filter {
        try { lm.isProviderEnabled(it) } catch (e: Exception) { false }
    }
    if (providers.isEmpty()) {
        onResult(null)
        return
    }

    // آخر موقع معروف إذا كان حديثاً (أقل من 6 ساعات)
    val last = providers
        .mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (e: Exception) { null } }
        .maxByOrNull { it.time }
    if (last != null && System.currentTimeMillis() - last.time < 6 * 3600_000L) {
        onResult(last)
        return
    }

    val handler = Handler(Looper.getMainLooper())
    var done = false
    lateinit var listener: LocationListener
    val finish: (Location?) -> Unit = { loc ->
        if (!done) {
            done = true
            lm.removeUpdates(listener)
            handler.removeCallbacksAndMessages(null)
            onResult(loc)
        }
    }
    listener = object : LocationListener {
        override fun onLocationChanged(location: Location) { finish(location) }
        // مطلوبة على أندرويد 10 وما قبله
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }
    try {
        providers.forEach { lm.requestLocationUpdates(it, 0L, 0f, listener, Looper.getMainLooper()) }
    } catch (e: Exception) {
        finish(null)
        return
    }
    // بعد 45 ثانية نكتفي بآخر موقع قديم إن وُجد
    handler.postDelayed({ finish(last) }, 45_000L)
}
