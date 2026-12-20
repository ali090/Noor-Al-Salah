package com.example.salah

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * بوصلة القبلة. تستخدم حساس الدوران (Rotation Vector) الموجود بالجهاز، بدون أي خدمة Google.
 * نصحح الانحراف المغناطيسي (GeomagneticField) عشان نحصل على الشمال الحقيقي.
 */
@Composable
fun QiblaScreen(s: Settings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val place = s.place()
    val qibla = remember(place) { qiblaBearing(place.lat, place.lon).toFloat() }
    val declination = remember(place) {
        GeomagneticField(place.lat.toFloat(), place.lon.toFloat(), 0f, System.currentTimeMillis())
            .declination
    }

    var heading by remember { mutableStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val rotation = FloatArray(9)
            val orientation = FloatArray(3)
            var smooth = 0f
            var first = true
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotation, e.values)
                    SensorManager.getOrientation(rotation, orientation)
                    val az = (Math.toDegrees(orientation[0].toDouble()).toFloat() + declination + 360f) % 360f
                    if (first) {
                        smooth = az
                        first = false
                    } else {
                        // تنعيم الحركة مع مراعاة القفز بين 359 و 0
                        var d = az - smooth
                        if (d > 180f) d -= 360f
                        if (d < -180f) d += 360f
                        smooth = (smooth + 0.15f * d + 360f) % 360f
                    }
                    heading = smooth
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    // الفرق بين اتجاه القبلة واتجاه الجوال، بين -180 و 180
    val diff = ((qibla - heading + 540f) % 360f) - 180f
    val aligned = kotlin.math.abs(diff) < 4f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(cs.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "القبلة",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = cs.onBackground,
            modifier = Modifier.align(Alignment.Start),
        )
        Text(
            "📍 ${place.name} · اتجاه القبلة %.0f° من الشمال".format(qibla),
            color = cs.onSurfaceVariant,
        )

        if (!hasSensor) {
            Text(
                "هذا الجهاز ما فيه حساس بوصلة. اتجاه القبلة من الشمال هو %.0f° فقط.".format(qibla),
                color = cs.error,
                textAlign = TextAlign.Center,
            )
        } else {
            // علامة ثابتة بأعلى الدائرة تمثل اتجاه رأس الجوال
            Text("▼", fontSize = 26.sp, color = if (aligned) cs.primary else cs.secondary)

            // الدائرة نفسها نخليها LTR عشان E و W تكون صح (شرق يمين، غرب يسار)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier.size(290.dp).rotate(-heading),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(cs.surface)
                            .border(4.dp, if (aligned) cs.primary else cs.surfaceVariant, CircleShape),
                    )
                    Text(
                        "N", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = cs.error,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                    )
                    Text(
                        "S", fontSize = 18.sp, color = cs.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                    )
                    Text(
                        "E", fontSize = 18.sp, color = cs.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                    )
                    Text(
                        "W", fontSize = 18.sp, color = cs.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
                    )
                    // الكعبة: نلف طبقة كاملة بزاوية القبلة ونضع الأيقونة بأعلاها
                    Box(Modifier.fillMaxSize().rotate(qibla)) {
                        Text(
                            "🕋", fontSize = 40.sp,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp),
                        )
                    }
                }
            }

            Text(
                if (aligned) "✅ أنت باتجاه القبلة" else "أدر الجوال حتى تصير 🕋 أعلى الدائرة تحت العلامة ▼",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = if (aligned) cs.primary else cs.onBackground,
                textAlign = TextAlign.Center,
            )
            Text("اتجاه جوالك الآن: %.0f°".format(heading), color = cs.onSurfaceVariant)
        }

        Text(
            "امسك الجوال أفقياً ومسطحاً وبعيداً عن المعادن والمغانط. " +
                "إذا الاتجاه غير دقيق، حرّك الجوال بشكل رقم 8 بالهواء لمعايرة البوصلة.",
            fontSize = 13.sp,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
