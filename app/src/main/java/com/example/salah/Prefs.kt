package com.example.salah

import android.content.Context

/** كل إعدادات التطبيق في مكان واحد. */
data class Settings(
    val cityName: String = "دهوك",
    val useGps: Boolean = false,
    val gpsLat: Double = 0.0,
    val gpsLon: Double = 0.0,
    val gpsLabel: String = "موقعي",
    val method: Method = Method.CUSTOM,
    val hanafi: Boolean = false,
    // قيم أولية مستنتجة لتطابق تطبيق نور الصلاة في دهوك (قابلة للتعديل)
    val fajrAngle: Float = 18.8f,
    val ishaAngle: Float = 16.4f,
    // دقائق: فجر، شروق، ظهر، عصر، مغرب، عشاء
    val adj: List<Int> = listOf(0, -2, 8, 8, 5, 0),
    val notify: Boolean = false,
    // إشعار دائم بشريط الإشعارات يعرض المواقيت والوقت المتبقي
    val statusBar: Boolean = true,
    // المظهر: 0 تلقائي (حسب النظام)، 1 فاتح، 2 ليلي
    val themeMode: Int = 2,
) {
    /** المكان المستخدم للحساب: موقع GPS أو المدينة المختارة. */
    fun place(): City =
        if (useGps) City(gpsLabel, gpsLat, gpsLon)
        else IRAQ_CITIES.firstOrNull { it.name == cityName } ?: IRAQ_CITIES.first()
}

/** حفظ وقراءة الإعدادات من SharedPreferences. */
object Prefs {
    private const val FILE = "salah_prefs"

    fun load(c: Context): Settings {
        val p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val d = Settings()
        val adj = p.getString("adj", null)
            ?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size == 6 } ?: d.adj
        return Settings(
            cityName = p.getString("city", d.cityName) ?: d.cityName,
            useGps = p.getBoolean("useGps", d.useGps),
            gpsLat = p.getString("gpsLat", null)?.toDoubleOrNull() ?: d.gpsLat,
            gpsLon = p.getString("gpsLon", null)?.toDoubleOrNull() ?: d.gpsLon,
            gpsLabel = p.getString("gpsLabel", d.gpsLabel) ?: d.gpsLabel,
            method = try {
                Method.valueOf(p.getString("method", d.method.name) ?: d.method.name)
            } catch (e: IllegalArgumentException) {
                d.method
            },
            hanafi = p.getBoolean("hanafi", d.hanafi),
            fajrAngle = p.getFloat("fajrAngle", d.fajrAngle),
            ishaAngle = p.getFloat("ishaAngle", d.ishaAngle),
            adj = adj,
            notify = p.getBoolean("notify", d.notify),
            statusBar = p.getBoolean("statusBar", d.statusBar),
            themeMode = p.getInt("themeMode", d.themeMode),
        )
    }

    fun save(c: Context, s: Settings) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("city", s.cityName)
            .putBoolean("useGps", s.useGps)
            .putString("gpsLat", s.gpsLat.toString())
            .putString("gpsLon", s.gpsLon.toString())
            .putString("gpsLabel", s.gpsLabel)
            .putString("method", s.method.name)
            .putBoolean("hanafi", s.hanafi)
            .putFloat("fajrAngle", s.fajrAngle)
            .putFloat("ishaAngle", s.ishaAngle)
            .putString("adj", s.adj.joinToString(","))
            .putBoolean("notify", s.notify)
            .putBoolean("statusBar", s.statusBar)
            .putInt("themeMode", s.themeMode)
            .apply()
    }
}
