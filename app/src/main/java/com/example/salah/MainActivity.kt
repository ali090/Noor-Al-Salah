package com.example.salah

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // واجهة عربية من اليمين لليسار
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                App()
            }
        }
    }
}

private val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH)

private fun formatCountdown(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

private fun prayerEmoji(name: String) = when (name) {
    "الفجر" -> "🌌"
    "الشروق" -> "🌅"
    "الظهر" -> "☀️"
    "العصر" -> "🌤️"
    "المغرب" -> "🌇"
    else -> "🌃"
}

/** لون شريط الحالة وشريط التنقل يتبع الوضع (ليلي/فاتح). */
@Composable
private fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    val top = MaterialTheme.colorScheme.background.toArgb()
    val bottom = MaterialTheme.colorScheme.surface.toArgb()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = top
        window.navigationBarColor = bottom
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

/** الشاشتان: المواقيت والإعدادات. كل تغيير بالإعدادات ينحفظ ويعيد جدولة الأذان وتحديث الويدجت. */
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

    val dark = when (settings.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    SalahTheme(dark) {
        SystemBars(dark)
        val cs = MaterialTheme.colorScheme
        // شريط سفلي: المواقيت | الإعدادات
        Scaffold(
            containerColor = cs.background,
            bottomBar = {
                NavigationBar(containerColor = cs.surface) {
                    val itemColors = NavigationBarItemDefaults.colors(
                        indicatorColor = cs.primaryContainer,
                        selectedTextColor = cs.primary,
                        unselectedTextColor = cs.onSurfaceVariant,
                    )
                    NavigationBarItem(
                        selected = screen == "home",
                        onClick = { screen = "home" },
                        icon = { Text("🕌", fontSize = 22.sp) },
                        label = { Text("المواقيت") },
                        colors = itemColors,
                    )
                    NavigationBarItem(
                        selected = screen == "qibla",
                        onClick = { screen = "qibla" },
                        icon = { Text("🧭", fontSize = 22.sp) },
                        label = { Text("القبلة") },
                        colors = itemColors,
                    )
                    NavigationBarItem(
                        selected = screen == "azkar",
                        onClick = { screen = "azkar" },
                        icon = { Text("📿", fontSize = 22.sp) },
                        label = { Text("الأذكار") },
                        colors = itemColors,
                    )
                    NavigationBarItem(
                        selected = screen == "settings",
                        onClick = { screen = "settings" },
                        icon = { Text("⚙️", fontSize = 22.sp) },
                        label = { Text("الإعدادات") },
                        colors = itemColors,
                    )
                }
            },
        ) { inner ->
            when (screen) {
                "settings" -> SettingsScreen(settings, update, Modifier.padding(inner))
                "qibla" -> QiblaScreen(settings, Modifier.padding(inner))
                "azkar" -> AzkarScreen(Modifier.padding(inner))
                else -> HomeScreen(settings, Modifier.padding(inner))
            }
        }
    }
}

@Composable
fun HomeScreen(s: Settings, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme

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
            .background(cs.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "📍 ${s.place().name}",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = cs.onBackground,
        )

        // بطاقة الصلاة القادمة
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(cs.primaryContainer, cs.secondaryContainer)))
                .padding(vertical = 26.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الصلاة القادمة", fontSize = 14.sp, color = cs.onPrimaryContainer.copy(alpha = 0.8f))
                Text(
                    "${prayerEmoji(next.name)} ${next.name}",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onPrimaryContainer,
                )
                Text(formatTime(next.time), fontSize = 20.sp, color = cs.onPrimaryContainer)
                Text(
                    formatCountdown(next.time.time - now.time),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Light,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text("متبقي", fontSize = 13.sp, color = cs.onPrimaryContainer.copy(alpha = 0.8f))
            }
        }

        // مواقيت اليوم: الصلوات اللي مرّت باهتة، والقادمة مميزة
        today.forEach { p ->
            val isNext = p == next
            val passed = p.time.before(now)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (passed && !isNext) 0.5f else 1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isNext) cs.primaryContainer else cs.surface)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(prayerEmoji(p.name), fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        p.name,
                        fontSize = 18.sp,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                        color = if (isNext) cs.onPrimaryContainer else cs.onSurface,
                    )
                }
                Text(
                    formatTime(p.time),
                    fontSize = 18.sp,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                    color = if (isNext) cs.onPrimaryContainer else cs.onSurface,
                )
            }
        }

        // رقم الإصدار: إذا ما شفته يعني التطبيق المثبّت نسخة قديمة
        Text("الإصدار 0.6", fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

/** بطاقة إعدادات بعنوان. */
@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface, contentColor = cs.onSurface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = cs.primary)
            content()
        }
    }
}

@Composable
fun SettingsScreen(s: Settings, update: (Settings) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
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

    // --- إذن إشعار الأذان ---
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
            .background(cs.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("الإعدادات", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
        if (status.isNotEmpty()) Text(status, color = cs.error)

        // ===== الموقع =====
        SettingsCard("📍 الموقع") {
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
        }

        // ===== الإشعارات =====
        SettingsCard("🔔 الإشعارات") {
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
                Text("تنبيه الأذان عند دخول الوقت", modifier = Modifier.weight(1f))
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
            ) { Text("🔊 جرّب صوت الأذان الآن") }
            Text(
                "على هواوي: الإعدادات ← البطارية ← تشغيل التطبيقات (App launch) ← هذا التطبيق ← " +
                    "إدارة يدوية، وفعّل التشغيل التلقائي والتشغيل بالخلفية. بدونها النظام قد يمنع التنبيه. " +
                    "(الأسماء قد تختلف حسب النسخة.)",
                fontSize = 13.sp,
                color = cs.onSurfaceVariant,
            )
        }

        // ===== المظهر =====
        SettingsCard("🎨 المظهر") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("تلقائي", "فاتح", "ليلي").forEachIndexed { i, label ->
                    FilterChip(
                        selected = s.themeMode == i,
                        onClick = { update(s.copy(themeMode = i)) },
                        label = { Text(label) },
                    )
                }
            }
        }

        // ===== طريقة الحساب =====
        SettingsCard("🧮 طريقة الحساب") {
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
        }

        // ===== الويدجت =====
        SettingsCard("🧩 الويدجت") {
            Text(
                "اضغط مطولاً على فراغ بالشاشة الرئيسية ← الأدوات (Widgets) ← مواقيت الصلاة.",
                fontSize = 13.sp,
                color = cs.onSurfaceVariant,
            )
        }
    }
}
