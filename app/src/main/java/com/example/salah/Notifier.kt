package com.example.salah

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import java.util.Calendar
import java.util.Date

/** جدولة تنبيه الأذان وعرض الإشعار. كله محلي: بدون Firebase ولا خدمات Google. */
object PrayerNotifier {
    // صوت القناة لا يتغير بعد إنشائها: إذا بدّلت res/raw/adhan.mp3 غيّر الرقم (v3...)
    private const val CHANNEL = "adhan_channel_v2"

    private fun alarmPending(c: Context, name: String): PendingIntent {
        val i = Intent(c, AlarmReceiver::class.java).putExtra("name", name)
        return PendingIntent.getBroadcast(
            c, 1001, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** نجدول تنبيهاً واحداً للصلاة القادمة. بعد ما يشتغل نجدول اللي بعده. */
    fun scheduleNext(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val s = Prefs.load(c)
        am.cancel(alarmPending(c, ""))
        refreshStatus(c, s)
        if (!s.notify && !s.statusBar) return

        val now = Date()
        val today = prayersFor(s, now)
        // نجدول لكل الأوقات الستة: الأذان للخمس فقط، والشروق لتحديث شريط الإشعارات
        val upcoming = today.firstOrNull { it.time.after(now) }
            ?: run {
                val cal = Calendar.getInstance().apply { time = now; add(Calendar.DAY_OF_YEAR, 1) }
                prayersFor(s, cal.time).first()
            }

        // setAlarmClock أضمن طريقة: دقيقة ولا تتأخر بوضع توفير الطاقة (Doze)
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        am.setAlarmClock(
            AlarmManager.AlarmClockInfo(upcoming.time.time, open),
            alarmPending(c, upcoming.name),
        )
    }

    private const val STATUS_CHANNEL = "status_channel_v1"
    private const val STATUS_ID = 2001
    private val NAME_IDS = intArrayOf(
        R.id.n_n0, R.id.n_n1, R.id.n_n2, R.id.n_n3, R.id.n_n4, R.id.n_n5,
    )
    private val TIME_IDS = intArrayOf(
        R.id.n_t0, R.id.n_t1, R.id.n_t2, R.id.n_t3, R.id.n_t4, R.id.n_t5,
    )

    /**
     * إشعار دائم يعرض مواقيت اليوم الستة والوقت المتبقي للصلاة القادمة.
     * العدّاد (Chronometer) يتحدث لحاله كل ثانية بدون ما التطبيق يشتغل بالخلفية.
     */
    fun refreshStatus(c: Context, s: Settings = Prefs.load(c)) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!s.statusBar) {
            nm.cancel(STATUS_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(STATUS_CHANNEL) == null) {
            val ch = NotificationChannel(
                STATUS_CHANNEL, "مواقيت الصلاة", NotificationManager.IMPORTANCE_LOW,
            )
            ch.description = "عرض مواقيت اليوم والوقت المتبقي بشريط الإشعارات"
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }

        val now = Date()
        val (rows, next) = rowsAndNext(s, now)
        val green = 0xFFB8860B.toInt()

        val v = RemoteViews(c.packageName, R.layout.notif_prayer)
        v.setTextViewText(R.id.n_title, "${next.name} بعد")
        v.setChronometerCountDown(R.id.n_chrono, true)
        v.setChronometer(
            R.id.n_chrono,
            SystemClock.elapsedRealtime() + (next.time.time - now.time),
            null,
            true,
        )
        v.setTextViewText(R.id.n_city, s.place().name)
        rows.forEachIndexed { i, r ->
            v.setTextViewText(NAME_IDS[i], r.name)
            v.setTextViewText(TIME_IDS[i], formatShort(r.time))
            if (r == next) {
                v.setTextColor(NAME_IDS[i], green)
                v.setTextColor(TIME_IDS[i], green)
            }
        }

        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(c, STATUS_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCustomContentView(v)
            .setCustomBigContentView(v)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .build()
        nm.notify(STATUS_ID, n)
    }

    fun show(c: Context, name: String, test: Boolean = false) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(c, nm)
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (test) "تجربة الأذان: صلاة $name" else "حان وقت صلاة $name")
            .setContentText("حيَّ على الصلاة")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(soundUri(c))
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        nm.notify(name.hashCode(), n)
    }

    private fun ensureChannel(c: Context, nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < 26) return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "أذان الصلاة", NotificationManager.IMPORTANCE_HIGH)
        ch.description = "تنبيه عند دخول وقت الصلاة"
        ch.enableVibration(true)
        ch.setSound(
            soundUri(c),
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        nm.createNotificationChannel(ch)
    }

    /** إذا حطيت ملف صوت باسم adhan بمجلد res/raw نستخدمه، وإلا صوت المنبّه الافتراضي. */
    private fun soundUri(c: Context): Uri {
        val id = c.resources.getIdentifier("adhan", "raw", c.packageName)
        return if (id != 0) Uri.parse("android.resource://${c.packageName}/$id")
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    }
}

/** يشتغل بوقت الصلاة: يعرض الإشعار ثم يجدول التالي ويحدّث الويدجت. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name").orEmpty()
        // الشروق ليس صلاة: يحدّث الإشعار الدائم فقط بدون أذان
        if (name.isNotEmpty() && name != "الشروق" && Prefs.load(context).notify) {
            PrayerNotifier.show(context, name)
        }
        PrayerNotifier.scheduleNext(context)
        PrayerWidget.updateAll(context)
    }
}

/** بعد إعادة تشغيل الجهاز أو تغيير الوقت: نرجع نجدول التنبيه ونحدّث الويدجت. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PrayerNotifier.scheduleNext(context)
        PrayerWidget.updateAll(context)
    }
}
