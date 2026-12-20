package com.example.salah

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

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
    City("دهوك", 36.8670, 42.9885),
    City("زاخو", 37.1436, 42.6872),
    City("حلبجة", 35.1778, 45.9861),
    City("تلعفر", 36.3792, 42.4492),
    City("تكريت", 34.6071, 43.6782),
    City("سامراء", 34.1959, 43.8742),
    City("بعقوبة", 33.7466, 44.6436),
    City("الحلة", 32.4637, 44.4196),
    City("الكوت", 32.5128, 45.8183),
    City("الديوانية", 31.9889, 44.9249),
    City("السماوة", 31.3094, 45.2800),
    City("الناصرية", 31.0439, 46.2576),
    City("العمارة", 31.8356, 47.1450),
    City("الرطبة", 33.0372, 40.2875),
    City("الفاو", 29.9784, 48.4727),
)

/** طرق الحساب السنّية المتاحة. */
enum class Method(val label: String, val adhan: CalculationMethod) {
    MWL("رابطة العالم الإسلامي", CalculationMethod.MUSLIM_WORLD_LEAGUE),
    UMM_AL_QURA("أم القرى", CalculationMethod.UMM_AL_QURA),
    EGYPTIAN("الهيئة المصرية", CalculationMethod.EGYPTIAN),
    CUSTOM("مخصص", CalculationMethod.OTHER),
}

/** صلاة واحدة: اسمها ووقتها. */
data class PrayerRow(val name: String, val time: Date)

/** حساب مواقيت يوم كامل لمدينة. */
fun prayersFor(
    city: City, method: Method, hanafi: Boolean, day: Date,
    fajrAngle: Double = 18.0, ishaAngle: Double = 17.0,
    adj: IntArray = IntArray(6), // دقائق: فجر، شروق، ظهر، عصر، مغرب، عشاء
): List<PrayerRow> {
    val params = method.adhan.parameters
    params.madhab = if (hanafi) Madhab.HANAFI else Madhab.SHAFI
    if (method == Method.CUSTOM) {
        // الزاوية = انخفاض الشمس تحت الأفق: كل ما كبرت زاوية الفجر صار الفجر أبكر
        params.fajrAngle = fajrAngle
        params.ishaAngle = ishaAngle
        // تعديل ثابت بالدقائق لكل صلاة (بعض الجداول المحلية تضيف دقائق احتياط)
        params.adjustments.fajr = adj[0]
        params.adjustments.sunrise = adj[1]
        params.adjustments.dhuhr = adj[2]
        params.adjustments.asr = adj[3]
        params.adjustments.maghrib = adj[4]
        params.adjustments.isha = adj[5]
    }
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
    fajrAngle: Double = 18.0, ishaAngle: Double = 17.0,
    adj: IntArray = IntArray(6),
): PrayerRow {
    today.firstOrNull { it.time.after(now) }?.let { return it }
    val cal = Calendar.getInstance().apply { time = now; add(Calendar.DAY_OF_YEAR, 1) }
    return prayersFor(city, method, hanafi, cal.time, fajrAngle, ishaAngle, adj).first()
}

/** نفس الدوال لكن تأخذ الإعدادات المحفوظة مباشرة (تستخدمها الواجهة والويدجت والتنبيه). */
fun prayersFor(s: Settings, day: Date): List<PrayerRow> {
    val p = s.place()
    return prayersFor(p, s.method, s.hanafi, day, s.fajrAngle.toDouble(), s.ishaAngle.toDouble(), s.adj.toIntArray())
}

fun nextPrayer(s: Settings, now: Date, today: List<PrayerRow>): PrayerRow {
    val p = s.place()
    return nextPrayer(
        p, s.method, s.hanafi, now, today,
        s.fajrAngle.toDouble(), s.ishaAngle.toDouble(), s.adj.toIntArray(),
    )
}

/**
 * الصفوف اللي تنعرض + الصلاة القادمة.
 * إذا انتهت صلوات اليوم (بعد العشاء) نعرض مواقيت بكرة.
 */
fun rowsAndNext(s: Settings, now: Date): Pair<List<PrayerRow>, PrayerRow> {
    var rows = prayersFor(s, now)
    if (rows.last().time.before(now)) {
        val cal = Calendar.getInstance().apply { time = now; add(Calendar.DAY_OF_YEAR, 1) }
        rows = prayersFor(s, cal.time)
    }
    val next = rows.firstOrNull { it.time.after(now) } ?: rows.first()
    return rows to next
}

/** مثال: 05:39 (بدون ص/م، للأماكن الضيقة) */
fun formatShort(d: Date): String = SimpleDateFormat("hh:mm", Locale.ENGLISH).format(d)

/** مثال: 05:39 ص */
fun formatTime(d: Date): String {
    val cal = Calendar.getInstance().apply { time = d }
    val suffix = if (cal.get(Calendar.HOUR_OF_DAY) < 12) "ص" else "م"
    return "${SimpleDateFormat("hh:mm", Locale.ENGLISH).format(d)} $suffix"
}

/** المسافة بالكيلومتر بين نقطتين (معادلة haversine). */
fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * asin(sqrt(a))
}

/**
 * اتجاه القبلة بالدرجات من الشمال الحقيقي (باتجاه عقارب الساعة).
 * معادلة الاتجاه على الدائرة الكبرى من موقعك إلى الكعبة (21.4225, 39.8262).
 */
fun qiblaBearing(lat: Double, lon: Double): Double {
    val kaabaLat = Math.toRadians(21.4225)
    val kaabaLon = Math.toRadians(39.8262)
    val p = Math.toRadians(lat)
    val dLon = kaabaLon - Math.toRadians(lon)
    val y = sin(dLon) * cos(kaabaLat)
    val x = cos(p) * sin(kaabaLat) - sin(p) * cos(kaabaLat) * cos(dLon)
    return (Math.toDegrees(atan2(y, x)) + 360) % 360
}

/** اسم لطيف للموقع: "موقعي (قرب دهوك)" إذا كانت أقرب مدينة بالقائمة ضمن 60 كم. */
fun placeLabel(lat: Double, lon: Double): String {
    val near = IRAQ_CITIES.minByOrNull { distanceKm(lat, lon, it.lat, it.lon) }
    return if (near != null && distanceKm(lat, lon, near.lat, near.lon) < 60) {
        "موقعي (قرب ${near.name})"
    } else {
        "موقعي"
    }
}
