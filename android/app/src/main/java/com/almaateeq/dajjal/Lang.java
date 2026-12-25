package com.almaateeq.dajjal;

import android.content.Context;

/** لغة الواجهة التي يختارها المستخدم داخل التطبيق (ar أساسية، وen اختيارية). */
final class Lang {
    static final String P = "ui";

    static boolean en(Context c) { return "en".equals(c.getSharedPreferences(P, 0).getString("lang", "ar")); }

    static void set(Context c, String lang) {
        c.getSharedPreferences(P, 0).edit().putString("lang", "en".equals(lang) ? "en" : "ar").apply();
    }

    static String t(Context c, String ar, String en) { return en(c) ? en : ar; }
}
