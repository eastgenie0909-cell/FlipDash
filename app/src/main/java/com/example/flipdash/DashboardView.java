package com.example.flipdash;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DashboardView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long lastSampleMs = 0L;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            invalidate();
            postDelayed(this, 1000L);
        }
    };

    public DashboardView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        post(ticker);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    private void text(Canvas c, String s, float x, float y, float size, Paint.Align align, int alpha) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setAlpha(alpha);
        paint.setTextSize(size);
        paint.setTypeface(android.graphics.Typeface.create("sans", android.graphics.Typeface.NORMAL));
        paint.setTextAlign(align);
        c.drawText(s, x, y, paint);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx = getWidth() / 512f;
        float sy = getHeight() / 260f;
        canvas.save();
        canvas.scale(sx, sy);

        // Slight scrim keeps white information readable on arbitrary GIFs.
        paint.setColor(Color.BLACK);
        paint.setAlpha(72);
        canvas.drawRect(0, 0, 512, 260, paint);

        long nowMs = System.currentTimeMillis();
        if (nowMs - lastSampleMs > 30_000L) {
            lastSampleMs = nowMs;
            new Thread(() -> TrafficTracker.sample(getContext().getApplicationContext())).start();
        }

        LocalDateTime now = LocalDateTime.now();
        String time = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.KOREAN));
        String date = now.format(DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN));

        boolean hot = HotspotDetector.hotspotLikelyOn(getContext());
        boolean air = HotspotDetector.airplaneOn(getContext());
        String status = hot ? "HOT ●" : (air ? "✈ AIR" : "—");

        long usedBytes = Prefs.usedBytes(getContext());
        double usedGb = usedBytes / 1_000_000_000.0;
        double quotaGb = Math.max(0.1, Prefs.quotaGb(getContext()));
        double ratio = Math.max(0.0, Math.min(1.0, usedGb / quotaGb));
        int pct = (int) Math.round((usedGb / quotaGb) * 100.0);

        text(canvas, time, 24, 64, 54, Paint.Align.LEFT, 255);
        text(canvas, date, 190, 58, 25, Paint.Align.LEFT, 235);
        text(canvas, status, 488, 56, 25, Paint.Align.RIGHT, 255);

        // Keep the center visually open for the selected GIF/background.
        // DATA/usage sit immediately above the bottom progress bar.
        text(canvas, "DATA (" + Math.max(0, pct) + "%)", 24, 208, 27, Paint.Align.LEFT, 245);
        String usage = String.format(Locale.US, "%.2f/%.0f GB", usedGb, quotaGb);
        text(canvas, usage, 488, 208, 27, Paint.Align.RIGHT, 255);

        RectF bg = new RectF(24, 222, 488, 244);
        paint.setColor(Color.WHITE);
        paint.setAlpha(65);
        canvas.drawRoundRect(bg, 11f, 11f, paint);

        RectF fg = new RectF(24, 222, 24 + (float)(464 * ratio), 244);
        paint.setColor(Color.WHITE);
        paint.setAlpha(235);
        if (fg.right > fg.left) canvas.drawRoundRect(fg, 11f, 11f, paint);

        canvas.restore();
    }
}
