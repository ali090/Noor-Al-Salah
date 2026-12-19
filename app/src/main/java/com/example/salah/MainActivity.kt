package com.example.salah

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                // واجهة عربية من اليمين لليسار
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SalahScreen()
                }
            }
        }
    }
}

private val timeFmt = SimpleDateFormat("hh:mm", Locale.ENGLISH)
private val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH)

private fun formatTime(d: Date): String {
    val cal = Calendar.getInstance().apply { time = d }
    val suffix = if (cal.get(Calendar.HOUR_OF_DAY) < 12) "ص" else "م"
    return "${timeFmt.format(d)} $suffix"
}

private fun formatCountdown(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

@Composable
fun SalahScreen() {
    var city by rememberSaveable { mutableStateOf(IRAQ_CITIES.first().name) }
    var methodName by rememberSaveable { mutableStateOf(Method.CUSTOM.name) }
    var hanafi by rememberSaveable { mutableStateOf(false) }
    // قيم أولية مستنتجة لتطابق تطبيق نور الصلاة في دهوك (قابلة للتعديل)
    var fajrAngle by rememberSaveable { mutableStateOf(18.8f) }
    var ishaAngle by rememberSaveable { mutableStateOf(16.4f) }
    var adj by rememberSaveable { mutableStateOf(intArrayOf(0, -2, 8, 8, 5, 0)) }
    var menuOpen by remember { mutableStateOf(false) }

    // ساعة تتحدث كل ثانية
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }

    val selectedCity = IRAQ_CITIES.first { it.name == city }
    val method = Method.valueOf(methodName)
    val dayKey = dayFmt.format(now)

    // نعيد حساب مواقيت اليوم فقط إذا تغير شي (مدينة/طريقة/مذهب/يوم)
    val today = remember(selectedCity, method, hanafi, dayKey, fajrAngle, ishaAngle, adj.toList()) {
        prayersFor(selectedCity, method, hanafi, now, fajrAngle.toDouble(), ishaAngle.toDouble(), adj)
    }
    val next = nextPrayer(
        selectedCity, method, hanafi, now, today,
        fajrAngle.toDouble(), ishaAngle.toDouble(), adj,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // المدينة
        Box {
            TextButton(onClick = { menuOpen = true }) {
                Text("📍 $city  ▾", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                IRAQ_CITIES.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(c.name) },
                        onClick = { city = c.name; menuOpen = false },
                    )
                }
            }
        }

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

        // الإعدادات
        Text("طريقة الحساب", fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Method.values().forEach { m ->
                FilterChip(
                    selected = m == method,
                    onClick = { methodName = m.name },
                    label = { Text(m.label) },
                )
            }
        }
        if (method == Method.CUSTOM) {
            Text("زاوية الفجر: %.1f°".format(fajrAngle))
            Slider(value = fajrAngle, onValueChange = { fajrAngle = Math.round(it * 10) / 10f }, valueRange = 15f..20f)
            Text("زاوية العشاء: %.1f°".format(ishaAngle))
            Slider(value = ishaAngle, onValueChange = { ishaAngle = Math.round(it * 10) / 10f }, valueRange = 15f..20f)
            Text("تعديل بالدقائق لكل صلاة", fontWeight = FontWeight.Bold)
            listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء").forEachIndexed { i, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, modifier = Modifier.weight(1f))
                    TextButton(onClick = { adj = adj.copyOf().also { it[i] -= 1 } }) {
                        Text("−", fontSize = 22.sp)
                    }
                    Text("%+d".format(adj[i]), modifier = Modifier.padding(horizontal = 8.dp))
                    TextButton(onClick = { adj = adj.copyOf().also { it[i] += 1 } }) {
                        Text("+", fontSize = 22.sp)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (hanafi) "العصر: حنفي (ظل مثلين)" else "العصر: جمهور (ظل مثل)",
                modifier = Modifier.weight(1f),
            )
            Switch(checked = hanafi, onCheckedChange = { hanafi = it })
        }
    }
}
