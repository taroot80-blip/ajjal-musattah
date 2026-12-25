package com.almaateeq.dajjal;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;
import org.json.JSONArray;

/** «إشعار كشف الوساوس»: تنبيه يومي في الساعة التي يختارها المستخدم، يفتح التطبيق من بدايته. يُعاد جدولته بعد إعادة تشغيل الجهاز. */
public class Reminder extends BroadcastReceiver {
    static final String CH = "tease", P = "reminder";
    static String title(Context c) { return Lang.t(c, "إشعار كشف الوساوس", "Whisper alert"); }
    static String def(Context c) { return Lang.t(c, "أتدري ما أخطط لك هذا اليوم؟", "Do you know what I am planning for you today?"); }

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)
                || "android.intent.action.TIME_SET".equals(a) || "android.intent.action.TIMEZONE_CHANGED".equals(a)) {
            schedule(c);
            return;
        }
        SharedPreferences p = c.getSharedPreferences(P, 0);
        if (p.getBoolean("on", true)) show(c, pickTeaser(c, p));
        schedule(c);
    }

    static void save(Context c, String time, boolean on, String teasers) {
        c.getSharedPreferences(P, 0).edit().putString("time", time == null || time.isEmpty() ? "07:00" : time)
                .putBoolean("on", on).putString("teasers", teasers == null ? "[]" : teasers).apply();
    }

    private static String pickTeaser(Context c, SharedPreferences p) {
        try {
            JSONArray a = new JSONArray(p.getString("teasers", "[]"));
            if (a.length() == 0) return def(c);
            long day = System.currentTimeMillis() / 86400000L;
            return a.getString((int) (day % a.length()));
        } catch (Exception e) { return def(c); }
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CH, title(c), NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(Lang.t(c, "تنبيه يومي مشوّق يفتح التطبيق من بدايته، ويمكن إطفاؤه من الإعدادات",
                "A daily teaser that opens the app from its beginning. You can turn it off in Settings."));
        // إعادة الإنشاء بالمعرّف نفسه تحدّث الاسم والوصف فقط، وتُبقي اختيارات المستخدم
        nm.createNotificationChannel(ch);
    }

    static void show(Context c, String text) {
        ensureChannel(c);
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_notify).setContentTitle(title(c)).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setColor(0xFFF2B632)
                .setContentIntent(pi).setAutoCancel(true);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(7, b.build());
    }

    static void schedule(Context c) {
        SharedPreferences p = c.getSharedPreferences(P, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, 2, new Intent(c, Reminder.class).setAction("com.almaateeq.dajjal.TEASE"),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (!p.getBoolean("on", true)) return;
        int h = 7, m = 0;
        try {
            String[] t = p.getString("time", "07:00").split(":");
            h = Integer.parseInt(t[0]); m = Integer.parseInt(t[1]);
        } catch (Exception ignored) { }
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, h); at.set(Calendar.MINUTE, m); at.set(Calendar.SECOND, 0); at.set(Calendar.MILLISECOND, 0);
        if (at.getTimeInMillis() <= System.currentTimeMillis() + 30000) at.add(Calendar.DAY_OF_YEAR, 1);
        // تنبيه غير دقيق يسمح به النظام دون إذن المنبهات الدقيقة، وقد يتأخر دقائق قليلة لتوفير البطارية
        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.getTimeInMillis(), pi);
        else am.set(AlarmManager.RTC_WAKEUP, at.getTimeInMillis(), pi);
    }
}
