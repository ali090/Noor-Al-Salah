package com.example.salah

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                // واجهة عربية من اليمين لليسار
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    App()
                }
            }
        }
    }
}

private val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH)

private fun formatCountdown(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

/** الشاشتان: الرئيسية والإعدادات. كل تغيير بالإعدادات ينحفظ ويعيد جدولة الأذان وتحديث الويدجت. */
@Composable
fun App() {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(Prefs.load(context)) }
    var screen by rememberSaveable { mutableStateOf("home") }

    val update: (Settings) -> Unit = { n ->
        settings = n
        Prefs.save(context, n)
        PrayerNotifier.scheduleNext(context)
        PrayerWidget.updateAll(context)
    }

    // كل ما ينفتح التطبيق نتأكد إن التنبيه والويدجت محدّثين
    LaunchedEffect(Unit) {
        PrayerNotifier.scheduleNext(context)
        PrayerWidget.updateAll(context)
    }

    // شريط سفلي: المواقيت | الإعدادات
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = screen == "home",
                    onClick = { screen = "home" },
                    icon = { Text("🕌", fontSize = 22.sp) },
                    label = { Text("المواقيت") },
                )
                NavigationBarItem(
                    selected = screen == "settings",
                    onClick = { screen = "settings" },
                    icon = { Text("⚙️", fontSize = 22.sp) },
                    label = { Text("الإعدادات") },
                )
            }
        },
    ) { inner ->
        if (screen == "settings") {
            SettingsScreen(settings, update, Modifier.padding(inner))
        } else {
            HomeScreen(settings, Modifier.padding(inner))
        }
    }
}

@Composable
fun HomeScreen(s: Settings, modifier: Modifier = Modifier) {
    // ساعة تتحدث كل ثانية
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }

    val dayKey = dayFmt.format(now)
    // نعيد حساب مواقيت اليوم فقط إذا تغير شي (إعدادات/يوم)
    val today = remember(s, dayKey) { prayersFor(s, now) }
    val next = nextPrayer(s, now, today)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("📍 ${s.place().name}", fontSize = 20.sp, fontWeight = FontWeight.Bold)

        // بطاقة الصلاة القادمة
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("الصلاة القادمة", fontSize = 14.sp)
                Text(next.name, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text(formatTime(next.time), fontSize = 20.sp)
                Text(
                    "بعد " + formatCountdown(next.time.time - now.time),
                    fontSize = 22.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        // مواقيت اليوم
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                today.forEach { p ->
                    val isNext = p == next
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isNext) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surface,
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            p.name, fontSize = 18.sp,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                        )
                        Text(formatTime(p.time), fontSize = 18.sp)
                    }
                }
            }
        }

        // رقم الإصدار: إذا ما شفته يعني التطبيق المثبّت نسخة قديمة
        Text("الإصدار 0.3", fontSize = 12.sp)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp),
    )
}

@Composable
fun SettingsScreen(s: Settings, update: (Settings) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    // --- تحديد الموقع ---
    fun doFetch() {
        status = "جاري تحديد الموقع… (قد ياخذ دقيقة، والأفضل مكان مفتوح)"
        fetchLocation(context) { loc ->
            if (loc == null) {
                status = "تعذّر تحديد الموقع. شغّل GPS وجرّب مكان مفتوح، أو اختر مدينة."
            } else {
                update(
                    s.copy(
                        useGps = true,
                        gpsLat = loc.latitude,
                        gpsLon = loc.longitude,
                        gpsLabel = placeLabel(loc.latitude, loc.longitude),
                    ),
                )
                status = "تم تحديد موقعك"
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) doFetch() else status = "ما انمنحت صلاحية الموقع"
    }

    // --- إذن الإشعارات للشريط الدائم ---
    val statusLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) update(s.copy(statusBar = true))
        else status = "بدون صلاحية الإشعارات ما راح تظهر المواقيت بالشريط"
    }

    // --- الإشعارات ---
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) update(s.copy(notify = true))
        else status = "بدون صلاحية الإشعارات ما راح يوصلك الأذان"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("الإعدادات", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (status.isNotEmpty()) Text(status, color = MaterialTheme.colorScheme.error)

        // ===== الموقع =====
        SectionTitle("الموقع")
        Text("المستخدم حالياً: ${s.place().name}")
        Button(
            onClick = {
                val fine = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                if (fine) doFetch()
                else locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("📡 حدّد موقعي (GPS)") }

        Box {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text("أو اختر مدينة ▾")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                IRAQ_CITIES.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(c.name) },
                        onClick = {
                            update(s.copy(cityName = c.name, useGps = false))
                            menuOpen = false
                        },
                    )
                }
            }
        }

        // ===== الأذان =====
        SectionTitle("الإشعارات")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("عرض المواقيت بشريط الإشعارات", modifier = Modifier.weight(1f))
            Switch(
                checked = s.statusBar,
                onCheckedChange = { on ->
                    if (!on) {
                        update(s.copy(statusBar = false))
                    } else if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        statusLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        update(s.copy(statusBar = true))
                    }
                },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تنبيه عند دخول وقت الصلاة", modifier = Modifier.weight(1f))
            Switch(
                checked = s.notify,
                onCheckedChange = { on ->
                    if (!on) {
                        update(s.copy(notify = false))
                    } else if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        update(s.copy(notify = true))
                    }
                },
            )
        }
        OutlinedButton(
            onClick = { PrayerNotifier.show(context, "الظهر", test = true) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("🔔 جرّب الإشعار الآن") }
        Text(
            "على هواوي: افتح الإعدادات ← البطارية ← تشغيل التطبيقات (App launch) ← هذا التطبيق ← " +
                "إدارة يدوية، وفعّل التشغيل التلقائي والتشغيل بالخلفية. بدونها النظام قد يمنع التنبيه. " +
                "(الأسماء قد تختلف حسب النسخة.)",
            fontSize = 13.sp,
        )

        // ===== طريقة الحساب =====
        SectionTitle("طريقة الحساب")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Method.values().forEach { m ->
                FilterChip(
                    selected = m == s.method,
                    onClick = { update(s.copy(method = m)) },
                    label = { Text(m.label) },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (s.hanafi) "العصر: حنفي (ظل مثلين)" else "العصر: جمهور (ظل مثل)",
                modifier = Modifier.weight(1f),
            )
            Switch(checked = s.hanafi, onCheckedChange = { update(s.copy(hanafi = it)) })
        }

        if (s.method == Method.CUSTOM) {
            Text("زاوية الفجر: %.1f°".format(s.fajrAngle))
            Slider(
                value = s.fajrAngle,
                onValueChange = { update(s.copy(fajrAngle = Math.round(it * 10) / 10f)) },
                valueRange = 15f..20f,
            )
            Text("زاوية العشاء: %.1f°".format(s.ishaAngle))
            Slider(
                value = s.ishaAngle,
                onValueChange = { update(s.copy(ishaAngle = Math.round(it * 10) / 10f)) },
                valueRange = 15f..20f,
            )
            Text("تعديل بالدقائق لكل صلاة", fontWeight = FontWeight.Bold)
            listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
                .forEachIndexed { i, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            update(s.copy(adj = s.adj.toMutableList().also { it[i] -= 1 }))
                        }) { Text("−", fontSize = 22.sp) }
                        Text("%+d".format(s.adj[i]), modifier = Modifier.padding(horizontal = 8.dp))
                        TextButton(onClick = {
                            update(s.copy(adj = s.adj.toMutableList().also { it[i] += 1 }))
                        }) { Text("+", fontSize = 22.sp) }
                    }
                }
        }

        // ===== الويدجت =====
        SectionTitle("الويدجت")
        Text(
            "اضغط مطولاً على فراغ بالشاشة الرئيسية ← الأدوات (Widgets) ← مواقيت الصلاة.",
            fontSize = 13.sp,
        )
    }
}
