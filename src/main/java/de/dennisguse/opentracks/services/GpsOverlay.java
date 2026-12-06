package de.dennisguse.opentracks.services;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.location.Location;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import java.text.NumberFormat;

import de.dennisguse.opentracks.R;

/** Owned by the recording service. GPS callbacks and window operations run on its main handler. */
final class GpsOverlay {
    private final Context service;
    private final NumberFormat altitude = NumberFormat.getIntegerInstance();
    private final NumberFormat speed = NumberFormat.getNumberInstance();
    private WindowManager windows;
    private TextView readings;

    GpsOverlay(Context service) {
        this.service = service;
        speed.setMinimumFractionDigits(1);
        speed.setMaximumFractionDigits(1);
    }

    void show() {
        if (readings != null || !Settings.canDrawOverlays(service)) return;

        int type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        Context context = service;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Display display = service.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
            if (display == null) return;
            context = service.createDisplayContext(display).createWindowContext(type, null);
        }
        windows = context.getSystemService(WindowManager.class);
        float density = context.getResources().getDisplayMetrics().density;
        int padding = Math.round(10 * density);
        TextView view = new TextView(context);
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xE6222222);
        background.setCornerRadius(padding);
        view.setBackground(background);
        view.setTextColor(Color.WHITE);
        view.setTextSize(16);
        view.setPadding(padding, padding, padding, padding);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = padding;
        params.y = padding * 8;
        view.setOnTouchListener(new View.OnTouchListener() {
            private float offsetX;
            private float offsetY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN -> {
                        offsetX = event.getRawX() - params.x;
                        offsetY = event.getRawY() - params.y;
                    }
                    case MotionEvent.ACTION_MOVE -> {
                        var metrics = v.getResources().getDisplayMetrics();
                        params.x = Math.max(0, Math.min(metrics.widthPixels - v.getWidth(), Math.round(event.getRawX() - offsetX)));
                        params.y = Math.max(0, Math.min(metrics.heightPixels - v.getHeight(), Math.round(event.getRawY() - offsetY)));
                        windows.updateViewLayout(v, params);
                    }
                    case MotionEvent.ACTION_UP -> v.performClick();
                }
                return true;
            }
        });

        try {
            windows.addView(view, params);
            readings = view;
            update(null);
        } catch (WindowManager.BadTokenException | SecurityException e) {
            Log.w("GpsOverlay", "Cannot display GPS overlay", e);
        }
    }

    void update(Location fix) {
        if (readings == null) return;
        String height = fix != null && fix.hasAltitude() && Double.isFinite(fix.getAltitude())
                ? altitude.format(fix.getAltitude()) : "—";
        String velocity = fix != null && fix.hasSpeed() && Float.isFinite(fix.getSpeed())
                ? speed.format(fix.getSpeed() * 3.6) : "—";
        readings.setText(service.getString(R.string.gps_overlay_readings, height, velocity));
    }

    void hide() {
        if (readings == null) return;
        windows.removeViewImmediate(readings);
        readings = null;
        windows = null;
    }
}
