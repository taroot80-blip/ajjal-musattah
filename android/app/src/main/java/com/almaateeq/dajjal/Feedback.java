package com.almaateeq.dajjal;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

/**
 * التقييم والتعليق والمشاركة (قالب ثابت لكل تطبيقات المعاتيق):
 * - طلب التقييم من داخل التطبيق بنافذة Google Play الرسمية، بعد لحظة نجاح حقيقية فقط، لا عند أول فتح.
 * - صفحة التطبيق في المتجر: النجوم وعدد التنزيلات والتعليقات.
 * - المشاركة، وصفحة المطوّر.
 */
final class Feedback {
    static final String STORE_ID = "com.almaateeq.dajjal";
    static final String DEV_ID = "7583306627427650860";

    static void askReview(final Activity a) {
        final ReviewManager m = ReviewManagerFactory.create(a);
        m.requestReviewFlow().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) return;
            ReviewInfo info = t.getResult();
            m.launchReviewFlow(a, info);
        });
    }

    /** لحظة نجاح حقيقية: إكمال اختبار «الميزان»، أو قراءة باب إلى آخره. */
    static void success(Activity a) {
        android.content.SharedPreferences p = a.getSharedPreferences("feedback", 0);
        p.edit().putInt("wins", p.getInt("wins", 0) + 1).apply();
    }

    /** يُستدعى عند العودة إلى الرئيسية: بعد 3 لحظات نجاح على الأقل، ومرة كل 60 يومًا على الأكثر. يعيد true إن طلب التقييم. */
    static boolean askIfDue(Activity a) {
        android.content.SharedPreferences p = a.getSharedPreferences("feedback", 0);
        long last = p.getLong("asked", 0), now = System.currentTimeMillis();
        if (p.getInt("wins", 0) < 3 || now - last < 60L * 24 * 60 * 60 * 1000) return false;
        p.edit().putLong("asked", now).apply();
        askReview(a);
        return true;
    }

    static void store(Activity a) {
        open(a, "market://details?id=" + STORE_ID, "https://play.google.com/store/apps/details?id=" + STORE_ID);
    }

    static void developer(Activity a) {
        open(a, "market://dev?id=" + DEV_ID, "https://play.google.com/store/apps/dev?id=" + DEV_ID);
    }

    static void share(Activity a, String name) {
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, name + "\nhttps://play.google.com/store/apps/details?id=" + STORE_ID);
        try { a.startActivity(Intent.createChooser(i, Lang.t(a, "شارك ", "Share ") + name)); } catch (Exception ignored) { }
    }

    private static void open(Activity a, String app, String web) {
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(app)).setPackage("com.android.vending")); }
        catch (Exception e) {
            try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(web))); } catch (Exception ignored) { }
        }
    }
}
