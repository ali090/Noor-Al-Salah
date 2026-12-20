package com.example.salah

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** ذكر واحد: النص وعدد مرات التكرار وملاحظة اختيارية. */
data class Dhikr(val text: String, val count: Int = 1, val note: String = "")

object Azkar {
    private const val KURSI =
        "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ " +
            "لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ " +
            "يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ " +
            "وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ"

    private const val IKHLAS =
        "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ"

    private const val FALAQ =
        "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ " +
            "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ"

    private const val NAS =
        "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ " +
            "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ"

    private const val TAHLIL =
        "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ"

    val morningEvening = listOf(
        Dhikr(KURSI, 1, "آية الكرسي"),
        Dhikr(IKHLAS, 3, "سورة الإخلاص"),
        Dhikr(FALAQ, 3, "سورة الفلق"),
        Dhikr(NAS, 3, "سورة الناس"),
        Dhikr(
            "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            3,
        ),
        Dhikr("رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا", 3),
        Dhikr(
            "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، " +
                "اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَٰهَ إِلَّا أَنْتَ",
            3,
        ),
        Dhikr("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 100),
        Dhikr(TAHLIL, 10),
        Dhikr("أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", 100),
        Dhikr("اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ", 10),
    )

    val afterPrayer = listOf(
        Dhikr("أَسْتَغْفِرُ اللَّهَ", 3),
        Dhikr("اللَّهُمَّ أَنْتَ السَّلَامُ، وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", 1),
        Dhikr("سُبْحَانَ اللَّهِ", 33),
        Dhikr("الْحَمْدُ لِلَّهِ", 33),
        Dhikr("اللَّهُ أَكْبَرُ", 33),
        Dhikr(TAHLIL, 1, "تمام المائة"),
        Dhikr(KURSI, 1, "آية الكرسي"),
        Dhikr("اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", 1),
    )

    val sleep = listOf(
        Dhikr(KURSI, 1, "آية الكرسي"),
        Dhikr(
            "$IKHLAS\n\n$FALAQ\n\n$NAS",
            3,
            "الإخلاص والمعوذتان: يجمع كفيه وينفث فيهما ثم يمسح بهما ما استطاع من جسده",
        ),
        Dhikr("بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", 1),
        Dhikr("سُبْحَانَ اللَّهِ", 33),
        Dhikr("الْحَمْدُ لِلَّهِ", 33),
        Dhikr("اللَّهُ أَكْبَرُ", 34),
        Dhikr("اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ", 3),
    )
}

@Composable
fun AzkarScreen(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val categories = listOf(
        "الصباح والمساء" to Azkar.morningEvening,
        "بعد الصلاة" to Azkar.afterPrayer,
        "النوم" to Azkar.sleep,
    )
    var cat by rememberSaveable { mutableStateOf(0) }
    // عدّاد كل ذكر: المفتاح "رقم القسم-رقم الذكر"
    val counts = remember { mutableStateMapOf<String, Int>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(cs.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("الأذكار", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categories.forEachIndexed { i, (label, _) ->
                FilterChip(selected = cat == i, onClick = { cat = i }, label = { Text(label) })
            }
        }

        categories[cat].second.forEachIndexed { i, d ->
            val key = "$cat-$i"
            val done = counts[key] ?: 0
            val finished = done >= d.count
            Card(
                modifier = Modifier.fillMaxWidth().alpha(if (finished) 0.55f else 1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface, contentColor = cs.onSurface),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (d.note.isNotEmpty()) {
                        Text(d.note, fontSize = 13.sp, color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(d.text, fontSize = 20.sp, lineHeight = 34.sp)
                    Button(
                        onClick = { if (!finished) counts[key] = done + 1 },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (finished) "✓ تم" else "اضغط للعدّ   $done / ${d.count}")
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { counts.clear() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("إعادة العدّ من جديد") }

        Text(
            "النصوص مكتوبة للتعلّم. راجعها على مصدر موثوق مثل «حصن المسلم» " +
                "وراجع الآيات على المصحف قبل الاعتماد.",
            fontSize = 12.sp,
            color = cs.onSurfaceVariant,
        )
    }
}
