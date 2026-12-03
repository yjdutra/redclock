package dev.yu.redclock;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RemoteViews;
import android.widget.Switch;

public class ConfigActivity extends Activity {

    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private Prefs prefs;
    private FrameLayout previewFrame;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setResult(RESULT_CANCELED);

        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            widgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID);
        }
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        setContentView(R.layout.activity_config);
        prefs = Prefs.load(this, widgetId);
        previewFrame = findViewById(R.id.preview_frame);

        RadioGroup mode = findViewById(R.id.group_mode);
        ((RadioButton) findViewById(prefs.mode == Prefs.MODE_WORDS
                ? R.id.mode_words : R.id.mode_digits)).setChecked(true);
        mode.setOnCheckedChangeListener((g, id) -> {
            prefs.mode = (id == R.id.mode_words) ? Prefs.MODE_WORDS : Prefs.MODE_DIGITS;
            refreshPreview();
        });

        RadioGroup format = findViewById(R.id.group_format);
        int fmtId = prefs.format == Prefs.FMT_24H ? R.id.fmt_24
                : prefs.format == Prefs.FMT_12H ? R.id.fmt_12 : R.id.fmt_system;
        ((RadioButton) findViewById(fmtId)).setChecked(true);
        format.setOnCheckedChangeListener((g, id) -> {
            prefs.format = (id == R.id.fmt_24) ? Prefs.FMT_24H
                    : (id == R.id.fmt_12) ? Prefs.FMT_12H : Prefs.FMT_SYSTEM;
            refreshPreview();
        });

        Switch date = findViewById(R.id.sw_date);
        date.setChecked(prefs.showDate);
        date.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            prefs.showDate = on;
            refreshPreview();
        });

        Switch seconds = findViewById(R.id.sw_seconds);
        seconds.setChecked(prefs.showSeconds);
        seconds.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            prefs.showSeconds = on;
            refreshPreview();
        });

        Button save = findViewById(R.id.btn_save);
        save.setText(Prefs.exists(this, widgetId) ? R.string.btn_save_edit : R.string.btn_save);
        save.setOnClickListener(v -> commit());

        previewFrame.post(this::refreshPreview);
    }

    private void refreshPreview() {
        if (previewFrame == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int innerW = previewFrame.getWidth() - previewFrame.getPaddingStart()
                - previewFrame.getPaddingEnd();
        int innerH = previewFrame.getHeight() - previewFrame.getPaddingTop()
                - previewFrame.getPaddingBottom();
        if (innerW <= 0 || innerH <= 0) return;

        // o tamanho que o launcher reservou; so assim o preview mostra o layout certo
        Bundle opts = AppWidgetManager.getInstance(this).getAppWidgetOptions(widgetId);
        float[] size = ClockWidgetProvider.widgetSizeDp(this, opts);
        if (size[1] <= 0f) {
            // widget ainda sem tamanho definido: usa o proprio quadro
            int w = Math.round(innerW / dm.density);
            int h = Math.round(innerH / dm.density);
            opts = new Bundle();
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h);
            size = new float[]{w, h};
        }

        int wPx = Math.max(1, Math.round(size[0] * dm.density));
        int hPx = Math.max(1, Math.round(size[1] * dm.density));

        RemoteViews rv = ClockWidgetProvider.buildViews(this, prefs, opts);
        View built = rv.apply(this, previewFrame);
        previewFrame.removeAllViews();
        previewFrame.addView(built,
                new FrameLayout.LayoutParams(wPx, hPx, Gravity.CENTER));

        float scale = Math.min(innerW / (float) wPx, innerH / (float) hPx);
        built.setScaleX(scale);
        built.setScaleY(scale);
    }

    private void commit() {
        prefs.save(this, widgetId);
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        mgr.updateAppWidget(widgetId, ClockWidgetProvider.buildViews(this, mgr, widgetId));
        ClockWidgetProvider.scheduleTick(this);

        Intent result = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        setResult(RESULT_OK, result);
        finish();
    }
}
