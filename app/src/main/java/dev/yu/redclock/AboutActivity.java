package dev.yu.redclock;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import android.util.DisplayMetrics;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

public class AboutActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_about);

        FrameLayout frame = findViewById(R.id.preview_frame);
        frame.post(() -> {
            DisplayMetrics dm = getResources().getDisplayMetrics();
            int wDp = Math.round((frame.getWidth() - frame.getPaddingStart()
                    - frame.getPaddingEnd()) / dm.density);
            int hDp = Math.round((frame.getHeight() - frame.getPaddingTop()
                    - frame.getPaddingBottom()) / dm.density);

            Bundle opts = new Bundle();
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp);
            RemoteViews rv = ClockWidgetProvider.buildViews(this, new Prefs(), opts);
            frame.removeAllViews();
            frame.addView(rv.apply(this, frame), new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        });

        Button pin = findViewById(R.id.btn_pin);
        pin.setOnClickListener(v -> {
            AppWidgetManager mgr = AppWidgetManager.getInstance(this);
            ComponentName provider = new ComponentName(this, ClockWidgetProvider.class);
            if (mgr.isRequestPinAppWidgetSupported()) {
                mgr.requestPinAppWidget(provider, null, null);
            } else {
                Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show();
            }
        });
    }
}
