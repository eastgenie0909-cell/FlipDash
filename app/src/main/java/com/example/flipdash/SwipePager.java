package com.example.flipdash;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

public class SwipePager extends FrameLayout {
    public interface Listener { void onPageChanged(int page); }

    private float downX;
    private float downY;
    private boolean intercepting;
    private int page = 1;
    private Listener listener;

    public SwipePager(Context context) { super(context); }

    public void setListener(Listener listener) { this.listener = listener; }
    public int getPage() { return page; }

    public void setPage(int newPage) {
        page = Math.max(0, Math.min(getChildCount() - 1, newPage));
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            v.setVisibility(i == page ? VISIBLE : GONE);
        }
        if (listener != null) listener.onPageChanged(page);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getRawX();
                downY = ev.getRawY();
                intercepting = false;
                return false;
            case MotionEvent.ACTION_MOVE:
                float dx = ev.getRawX() - downX;
                float dy = ev.getRawY() - downY;
                if (Math.abs(dx) > dp(24) && Math.abs(dx) > Math.abs(dy) * 1.25f) {
                    intercepting = true;
                    return true;
                }
                return false;
            default:
                return intercepting;
        }
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_UP || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            float dx = ev.getRawX() - downX;
            if (Math.abs(dx) > dp(48)) {
                // Physical swipe left from dashboard => notifications.
                // Physical swipe right from dashboard => widget page.
                setPage(page + (dx < 0 ? 1 : -1));
            }
            intercepting = false;
            return true;
        }
        return true;
    }
}
