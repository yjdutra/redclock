package dev.yu.redclock;

import android.content.Context;
import android.content.SharedPreferences;

/** Preferencias por widget (cada instancia na tela inicial tem as suas). */
final class Prefs {

    static final int MODE_DIGITS = 0;
    static final int MODE_WORDS = 1;

    static final int FMT_SYSTEM = 0;
    static final int FMT_24H = 1;
    static final int FMT_12H = 2;

    private static final String FILE = "widget_prefs";

    int mode = MODE_DIGITS;
    int format = FMT_SYSTEM;
    boolean showDate = true;
    boolean showSeconds = true;

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static Prefs load(Context c, int widgetId) {
        SharedPreferences s = sp(c);
        Prefs p = new Prefs();
        p.mode = s.getInt("mode_" + widgetId, p.mode);
        p.format = s.getInt("format_" + widgetId, p.format);
        p.showDate = s.getBoolean("date_" + widgetId, p.showDate);
        p.showSeconds = s.getBoolean("seconds_" + widgetId, p.showSeconds);
        return p;
    }

    void save(Context c, int widgetId) {
        sp(c).edit()
                .putInt("mode_" + widgetId, mode)
                .putInt("format_" + widgetId, format)
                .putBoolean("date_" + widgetId, showDate)
                .putBoolean("seconds_" + widgetId, showSeconds)
                .apply();
    }

    static boolean exists(Context c, int widgetId) {
        return sp(c).contains("mode_" + widgetId);
    }

    static void delete(Context c, int widgetId) {
        sp(c).edit()
                .remove("mode_" + widgetId)
                .remove("format_" + widgetId)
                .remove("date_" + widgetId)
                .remove("seconds_" + widgetId)
                .apply();
    }
}
