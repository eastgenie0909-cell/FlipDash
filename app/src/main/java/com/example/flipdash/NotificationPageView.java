package com.example.flipdash;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.List;

public class NotificationPageView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            invalidate();
            postDelayed(this, 2000L);
        }
    };

    public NotificationPageView(Context context) {
        super(context);
        setClickable(true);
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

    private String fit(String s, float maxWidth, float size) {
        if (s == null) return "";
        paint.setTextSize(size);
        if (paint.measureText(s) <= maxWidth) return s;
        String ell = "…";
        float ew = paint.measureText(ell);
        int end = s.length();
        while (end > 0 && paint.measureText(s.substring(0, end)) + ew > maxWidth) end--;
        return s.substring(0, Math.max(0, end)) + ell;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx = getWidth() / 512f;
        float sy = getHeight() / 260f;
        canvas.save();
        canvas.scale(sx, sy);

        paint.setColor(Color.BLACK);
        paint.setAlpha(170);
        canvas.drawRect(0, 0, 512, 260, paint);

        boolean enabled = FlipNotificationListener.accessEnabled(getContext());
        List<FlipNotificationListener.Item> items = FlipNotificationListener.snapshot(getContext());

        text(canvas, "알림", 24, 42, 28, Paint.Align.LEFT, 255);
        text(canvas, enabled ? (items.size() + "개") : "권한 필요", 488, 42, 20, Paint.Align.RIGHT, 215);

        if (!enabled) {
            text(canvas, "알림 접근 권한을 허용해주세요", 256, 122, 24, Paint.Align.CENTER, 245);
            text(canvas, "화면을 탭하면 설정이 열립니다", 256, 158, 18, Paint.Align.CENTER, 180);
            canvas.restore();
            return;
        }

        if (items.isEmpty()) {
            text(canvas, "새 알림 없음", 256, 137, 24, Paint.Align.CENTER, 210);
            canvas.restore();
            return;
        }

        int maxRows = Math.min(3, items.size());
        float rowTop = 58f;
        float rowH = 61f;
        for (int i = 0; i < maxRows; i++) {
            FlipNotificationListener.Item item = items.get(i);
            float top = rowTop + i * rowH;
            if (i > 0) {
                paint.setColor(Color.WHITE);
                paint.setAlpha(35);
                canvas.drawRect(24, top - 7, 488, top - 6, paint);
            }
            text(canvas, fit(item.app, 120, 16), 24, top + 15, 16, Paint.Align.LEFT, 175);
            String title = item.title.length() > 0 ? item.title : item.text;
            String body = item.title.length() > 0 ? item.text : "";
            text(canvas, fit(title, 325, 21), 160, top + 16, 21, Paint.Align.LEFT, 255);
            if (body.length() > 0) text(canvas, fit(body, 325, 16), 160, top + 42, 16, Paint.Align.LEFT, 180);
        }

        canvas.restore();
    }
}
