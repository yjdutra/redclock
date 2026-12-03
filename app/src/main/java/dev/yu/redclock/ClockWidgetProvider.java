package dev.yu.redclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class ClockWidgetProvider extends AppWidgetProvider {

    static final String ACTION_TICK = "dev.yu.redclock.TICK";
    private static final int REQ_TICK = 1001;
    private static final int REQ_CLICK = 1002;

    // ------------------------------------------------------------ ciclo de vida
    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) mgr.updateAppWidget(id, buildViews(context, mgr, id));
        scheduleTick(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager mgr, int id, Bundle opts) {
        mgr.updateAppWidget(id, buildViews(context, mgr, id));
    }

    @Override
    public void onEnabled(Context context) {
        scheduleTick(context);
    }

    @Override
    public void onDisabled(Context context) {
        cancelTick(context);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        for (int id : ids) Prefs.delete(context, id);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (action == null) return;
        switch (action) {
            case ACTION_TICK:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case Intent.ACTION_DATE_CHANGED:
            case Intent.ACTION_LOCALE_CHANGED:
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
                updateAll(context);
                scheduleTick(context);
                break;
            default:
                break;
        }
    }

    static void updateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, ClockWidgetProvider.class));
        for (int id : ids) mgr.updateAppWidget(id, buildViews(context, mgr, id));
    }

    // ------------------------------------------------------------------ render
    /** Monta a view do widget. Reaproveitado pela tela de configuracao (preview). */
    static RemoteViews buildViews(Context context, AppWidgetManager mgr, int widgetId) {
        Prefs p = Prefs.load(context, widgetId);
        Bundle opts = (mgr != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID)
                ? mgr.getAppWidgetOptions(widgetId) : null;
        return buildViews(context, p, opts);
    }

    static RemoteViews buildViews(Context context, Prefs p, Bundle opts) {
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_clock);
        Locale locale = locale(context);
        Calendar now = Calendar.getInstance(locale);

        float[] size = widgetSizeDp(context, opts);
        float hDp = size[1];
        boolean known = hDp > 0f;
        // uma linha de grade nao comporta dia da semana + horario + risco + data
        boolean compact = known && hDp < 145f;
        boolean showDate = p.showDate && (!known || hDp >= 78f);

        boolean use24 = p.format == Prefs.FMT_24H
                || (p.format == Prefs.FMT_SYSTEM && android.text.format.DateFormat.is24HourFormat(context));

        TextArt.Spec text = new TextArt.Spec();
        if (!compact) text.weekday = capitalize(fmt(locale, "EEEE", now));
        if (showDate) {
            // no formato curto a data tambem carrega o dia da semana
            String skeleton = compact ? "EEEdMMM" : "dMMMM";
            String pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton);
            text.date = capitalize(fmt(locale, pattern, now));
        }
        text.separator = showDate;
        text.words = p.mode == Prefs.MODE_WORDS;
        text.time = text.words
                ? capitalize(TimeWords.format(locale, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), use24))
                : fmt(locale, use24 ? "HH:mm" : "h:mm", now);

        // ponteiro de segundos
        rv.setViewVisibility(R.id.clock_seconds, p.showSeconds ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.clock_plain, p.showSeconds ? View.GONE : View.VISIBLE);

        float[] box = applySizes(context, rv, size);
        float density = context.getResources().getDisplayMetrics().density;
        rv.setImageViewBitmap(R.id.text_art, TextArt.render(context, text,
                Math.round(box[0] * density), Math.round(box[1] * density)));
        rv.setInt(R.id.text_art, "setColorFilter", Color.WHITE);
        rv.setContentDescription(R.id.text_art, describe(text));

        rv.setOnClickPendingIntent(R.id.root, clockAppIntent(context));
        return rv;
    }

    /** Largura e altura do widget em dp na orientacao atual; {0,0} se o launcher nao informou. */
    static float[] widgetSizeDp(Context context, Bundle opts) {
        if (opts == null) return new float[]{0f, 0f};

        boolean portrait = context.getResources().getConfiguration().orientation
                != Configuration.ORIENTATION_LANDSCAPE;

        // o launcher informa um tamanho por orientacao; pega o da orientacao atual
        ArrayList<SizeF> sizes =
                opts.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
        if (sizes != null && !sizes.isEmpty()) {
            SizeF best = sizes.get(0);
            for (SizeF s : sizes) {
                boolean better = portrait ? s.getHeight() > best.getHeight()
                                          : s.getWidth() > best.getWidth();
                if (better) best = s;
            }
            return new float[]{best.getWidth(), best.getHeight()};
        }
        // sem a lista: MIN_* e o retrato em largura e a paisagem em altura
        float w = opts.getInt(portrait ? AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                                       : AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0);
        float h = opts.getInt(portrait ? AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
                                       : AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
        return new float[]{w, h};
    }

    /**
     * Ajusta relogio e margens ao tamanho do widget e devolve a area do texto em dp.
     * O corpo e uma pilula: o relogio fica concentrico com a ponta esquerda.
     */
    private static float[] applySizes(Context context, RemoteViews rv, float[] size) {
        // sem tamanho informado pelo launcher: o 3x1 padrao
        float wDp = size[0] > 0f ? size[0] : 300f;
        float hDp = size[1] > 0f ? size[1] : 110f;

        float clock = 112f;                               // @dimen/clock_size
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // o aro ocupa 93,75% da caixa; numa linha so vale ocupar mais da altura
            clock = hDp * (hDp < 145f ? 0.80f : 0.76f);
            clock = Math.min(clock, wDp * 0.45f);
            clock = Math.max(56f, Math.min(clock, 220f));
            rv.setViewLayoutWidth(R.id.clock_box, clock, TypedValue.COMPLEX_UNIT_DIP);
            rv.setViewLayoutHeight(R.id.clock_box, clock, TypedValue.COMPLEX_UNIT_DIP);
        }

        // raio da pilula: metade da altura do corpo (widget_bg recua 1dp em cima e 4dp embaixo)
        float radius = (hDp - 5f) / 2f;
        float start = Math.max(10f, 3f + radius - clock / 2f);
        float end = Math.max(16f, radius * 0.35f);
        float density = context.getResources().getDisplayMetrics().density;
        rv.setViewPadding(R.id.root, Math.round(start * density), Math.round(4f * density),
                Math.round(end * density), Math.round(7f * density));

        float textW = Math.max(40f, wDp - start - end - clock - 13f);
        float textH = Math.max(24f, hDp - 11f);
        return new float[]{textW, textH};
    }

    private static String describe(TextArt.Spec t) {
        StringBuilder b = new StringBuilder(t.time);
        if (t.weekday != null) b.insert(0, t.weekday + ", ");
        if (t.date != null) b.append(", ").append(t.date);
        return b.toString();
    }

    private static String fmt(Locale locale, String pattern, Calendar cal) {
        return new SimpleDateFormat(pattern, locale).format(cal.getTime());
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase(Locale.getDefault()) + s.substring(1);
    }

    static Locale locale(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    // ------------------------------------------------- abrir o app de relogio
    /** Abre o app de relogio padrao do aparelho; cai para alternativas conhecidas. */
    static PendingIntent clockAppIntent(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent target = null;

        // 1. quem responde por "mostrar alarmes" e o app de relogio padrao
        Intent probe = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
        ResolveInfo ri = pm.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY);
        if (ri != null && ri.activityInfo != null) {
            String pkg = ri.activityInfo.packageName;
            if (!"android".equals(pkg)) {
                target = pm.getLaunchIntentForPackage(pkg);
                if (target == null) target = probe.setPackage(pkg);
            }
        }

        // 2. nomes conhecidos
        if (target == null) {
            String[] known = {
                    "com.sec.android.app.clockpackage",   // Samsung
                    "com.google.android.deskclock",       // Google
                    "com.android.deskclock",
                    "com.oneplus.deskclock",
                    "com.xiaomi.misettings"
            };
            for (String pkg : known) {
                target = pm.getLaunchIntentForPackage(pkg);
                if (target != null) break;
            }
        }

        // 3. ultimo recurso: a propria tela de ajustes do widget
        if (target == null) target = new Intent(context, AboutActivity.class);

        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, REQ_CLICK, target,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ------------------------------------------------------- alarme de minuto
    private static PendingIntent tickIntent(Context context) {
        Intent i = new Intent(context, ClockWidgetProvider.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(context, REQ_TICK, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void scheduleTick(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        if (mgr.getAppWidgetIds(new ComponentName(context, ClockWidgetProvider.class)).length == 0) {
            cancelTick(context);
            return;
        }
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am == null) return;

        long next = (System.currentTimeMillis() / 60000L + 1L) * 60000L + 300L;
        PendingIntent pi = tickIntent(context);
        boolean exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms();
        try {
            if (exact) am.setExact(AlarmManager.RTC, next, pi);
            else am.setWindow(AlarmManager.RTC, next, 15000L, pi);
        } catch (SecurityException e) {
            am.setWindow(AlarmManager.RTC, next, 15000L, pi);
        }
    }

    static void cancelTick(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am != null) am.cancel(tickIntent(context));
    }
}
