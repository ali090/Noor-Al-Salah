package com.example.salah

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Date

/** ويدجت الشاشة الرئيسية: الصلاة القادمة + أوقات اليوم الستة. */
class PrayerWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
    }

    companion object {
        private val NAME_IDS = intArrayOf(
            R.id.w_n0, R.id.w_n1, R.id.w_n2, R.id.w_n3, R.id.w_n4, R.id.w_n5,
        )
        private val TIME_IDS = intArrayOf(
            R.id.w_t0, R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4, R.id.w_t5,
        )

        fun updateAll(context: Context) {
            val m = AppWidgetManager.getInstance(context)
            val ids = m.getAppWidgetIds(ComponentName(context, PrayerWidget::class.java))
            ids.forEach { render(context, m, it) }
        }

        private fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val s = Prefs.load(context)
            val now = Date()
            val rows = prayersFor(s, now)
            val next = nextPrayer(s, now, rows)

            val v = RemoteViews(context.packageName, R.layout.widget_prayer)
            v.setTextViewText(R.id.w_city, s.place().name)
            v.setTextViewText(R.id.w_next, "${next.name}  ${formatTime(next.time)}")
            rows.forEachIndexed { i, r ->
                v.setTextViewText(NAME_IDS[i], r.name)
                v.setTextViewText(TIME_IDS[i], formatTime(r.time))
                // الصلاة القادمة بلون مميز
                val color = if (r == next) 0xFFFFD54F.toInt() else 0xFFFFFFFF.toInt()
                v.setTextColor(NAME_IDS[i], color)
                v.setTextColor(TIME_IDS[i], color)
            }
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.w_root, open)
            manager.updateAppWidget(id, v)
        }
    }
}
