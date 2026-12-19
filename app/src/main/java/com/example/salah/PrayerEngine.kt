package com.example.salah

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar
import java.util.Date

/** مدينة بإحداثياتها (تقريبية، تكفي لحساب المواقيت). */
data class City(val name: String, val lat: Double, val lon: Double)

val IRAQ_CITIES = listOf(
    City("بغداد", 33.3152, 44.3661),
    City("البصرة", 30.5085, 47.7835),
    City("الموصل", 36.3350, 43.1189),
    City("أربيل", 36.1911, 44.0092),
    City("كركوك", 35.4681, 44.3922),
    City("السليمانية", 35.5558, 45.4351),
    City("النجف", 32.0000, 44.3300),
    City("كربلاء", 32.6160, 44.0249),
    City("الرمادي", 33.4258, 43.2992),
    City("الفلوجة", 33.3500, 43.7833),
)

/** طرق الحساب السنّية المتاحة. */
enum class Method(val label: String, val adhan: CalculationMethod) {
    MWL("رابطة العالم الإسلامي", CalculationMethod.MUSLIM_WORLD_LEAGUE),
    UMM_AL_QURA("أم القرى", CalculationMethod.UMM_AL_QURA),
    EGYPTIAN("الهيئة المصرية", CalculationMethod.EGYPTIAN),
}

/** صلاة واحدة: اسمها ووقتها. */
data class PrayerRow(val name: String, val time: Date)

/** حساب مواقيت يوم كامل لمدينة. */
fun prayersFor(city: City, method: Method, hanafi: Boolean, day: Date): List<PrayerRow> {
    val params = method.adhan.parameters
    params.madhab = if (hanafi) Madhab.HANAFI else Madhab.SHAFI
    val t = PrayerTimes(Coordinates(city.lat, city.lon), DateComponents.from(day), params)
    return listOf(
        PrayerRow("الفجر", t.fajr),
        PrayerRow("الشروق", t.sunrise),
        PrayerRow("الظهر", t.dhuhr),
        PrayerRow("العصر", t.asr),
        PrayerRow("المغرب", t.maghrib),
        PrayerRow("العشاء", t.isha),
    )
}

/**
 * الصلاة القادمة: أول وقت بعد "الآن" من اليوم.
 * إذا انتهى اليوم نأخذ فجر بكرة.
 */
fun nextPrayer(
    city: City, method: Method, hanafi: Boolean, now: Date, today: List<PrayerRow>,
): PrayerRow {
    today.firstOrNull { it.time.after(now) }?.let { return it }
    val cal = Calendar.getInstance().apply { time = now; add(Calendar.DAY_OF_YEAR, 1) }
    return prayersFor(city, method, hanafi, cal.time).first()
}
