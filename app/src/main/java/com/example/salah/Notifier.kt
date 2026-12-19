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
import androidx.core.app.NotificationCompat
import java.util.Calendar
import java.util.Date

/** جدولة تنبيه الأذان وعرض الإشعار. كله محلي: بدون Firebase ولا خدمات Google. */
object PrayerNotifier {
    // إذا غيّرت صوت الأذان (res/raw/adhan.mp3) بعد التثبيت، غيّر رقم النسخة هنا
    private const val CHANNEL = "adhan_channel_v1"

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
        if (!s.notify) return

        val now = Date()
        val today = prayersFor(s, now)
        // الشروق ليس صلاة، فما له أذان
        val upcoming = today.filter { it.name != "الشروق" }.firstOrNull { it.time.after(now) }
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
        if (name.isNotEmpty() && Prefs.load(context).notify) PrayerNotifier.show(context, name)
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
