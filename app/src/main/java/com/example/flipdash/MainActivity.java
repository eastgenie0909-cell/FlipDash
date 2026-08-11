package com.example.flipdash;

import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_BG = 2001;
    private static final int PICK_WIDGET = 2002;
    private static final int CONFIGURE_WIDGET = 2003;
    private static final int APPWIDGET_HOST_ID = 42042;

    private AppWidgetHost appWidgetHost;
    private AppWidgetManager appWidgetManager;
    private int pendingWidgetId = -1;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        immersive();

        appWidgetManager = AppWidgetManager.getInstance(this);
        appWidgetHost = new AppWidgetHost(this, APPWIDGET_HOST_ID);

        if (Prefs.tracking(this)) TrafficTracker.schedule(this);
        TrafficTracker.sample(this);

        if (looksLikeCoverDisplay()) showDashboard(); else showSettings();
    }

    @Override protected void onStart() {
        super.onStart();
        try { appWidgetHost.startListening(); } catch (Throwable ignored) {}
    }

    @Override protected void onStop() {
        try { appWidgetHost.stopListening(); } catch (Throwable ignored) {}
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        TrafficTracker.sample(this);
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private boolean looksLikeCoverDisplay() {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        float w = dm.widthPixels;
        float h = dm.heightPixels;
        return w > h * 1.45f && h / dm.density < 420f;
    }

    private TextView label(String text, int sp) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(sp);
        t.setPadding(0, 12, 0, 8);
        return t;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        return b;
    }

    private void showSettings() {
        immersive();
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 30, 36, 50);
        scroll.addView(box, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = label("FlipDash", 32);
        box.addView(title);
        TextView sub = label("Z Flip4 커버용 Tesla 미니 대시보드", 16);
        sub.setAlpha(0.75f);
        box.addView(sub);

        Switch tracking = new Switch(this);
        tracking.setText("데이터 추적 ON/OFF");
        tracking.setTextColor(Color.WHITE);
        tracking.setTextSize(18);
        tracking.setChecked(Prefs.tracking(this));
        tracking.setPadding(0, 18, 0, 18);
        tracking.setOnCheckedChangeListener((v, checked) -> {
            Prefs.setTracking(this, checked);
            if (checked) {
                TrafficTracker.sample(this);
                TrafficTracker.schedule(this);
            } else {
                TrafficTracker.cancel(this);
            }
        });
        box.addView(tracking);

        Switch flip = new Switch(this);
        flip.setText("커버 앱 180° 뒤집기");
        flip.setTextColor(Color.WHITE);
        flip.setTextSize(18);
        flip.setChecked(Prefs.flip180(this));
        flip.setPadding(0, 0, 0, 18);
        flip.setOnCheckedChangeListener((v, checked) -> Prefs.setFlip180(this, checked));
        box.addView(flip);

        box.addView(label("데이터 한도 (GB)", 16));
        EditText quota = new EditText(this);
        quota.setTextColor(Color.WHITE);
        quota.setHintTextColor(0x88FFFFFF);
        quota.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        quota.setText(String.format(Locale.US, "%.0f", Prefs.quotaGb(this)));
        box.addView(quota);

        box.addView(label("데이터 초기화일 (1~28일)", 16));
        EditText cycle = new EditText(this);
        cycle.setTextColor(Color.WHITE);
        cycle.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        cycle.setText(String.valueOf(Prefs.cycleDay(this)));
        box.addView(cycle);

        box.addView(label("현재 사용량 보정 (GB)", 16));
        EditText used = new EditText(this);
        used.setTextColor(Color.WHITE);
        used.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        used.setText(String.format(Locale.US, "%.2f", Prefs.usedBytes(this) / 1_000_000_000.0));
        box.addView(used);

        Button save = button("수치 저장 / 보정");
        save.setOnClickListener(v -> {
            try {
                double q = Double.parseDouble(quota.getText().toString().trim());
                int d = Integer.parseInt(cycle.getText().toString().trim());
                double u = Double.parseDouble(used.getText().toString().trim());
                Prefs.setQuotaGb(this, Math.max(0.1, q));
                Prefs.setCycleDay(this, d);
                TrafficTracker.calibrate(this, u);
                Toast.makeText(this, "저장했습니다", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "숫자를 확인해주세요", Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(save);

        Button bg = button("배경 GIF / 이미지 선택");
        bg.setOnClickListener(v -> pickBackground());
        box.addView(bg);

        box.addView(label("180° 내부 스와이프", 18));
        Button notificationAccess = button(FlipNotificationListener.accessEnabled(this)
                ? "알림 접근 권한: 허용됨" : "알림 접근 권한 허용");
        notificationAccess.setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        box.addView(notificationAccess);

        Button widget = button(Prefs.widgetId(this) >= 0 ? "보조 위젯 변경" : "보조 위젯 선택");
        widget.setOnClickListener(v -> pickAppWidget());
        box.addView(widget);

        Button clearWidget = button("보조 위젯 제거");
        clearWidget.setOnClickListener(v -> clearAppWidget());
        box.addView(clearWidget);

        Button preview = button("커버 대시보드 미리보기");
        preview.setOnClickListener(v -> {
            save.performClick();
            showDashboard();
        });
        box.addView(preview);

        box.addView(label("상태 버튼", 18));
        Button air = button("✈ 비행기 모드 설정 열기");
        air.setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
        box.addView(air);
        Button hot = button("HOT 핫스팟 설정 열기");
        hot.setOnClickListener(v -> safeStart(new Intent("android.settings.TETHER_SETTINGS")));
        box.addView(hot);

        TextView note = label(
                "커버에서 FlipDash를 실행하면 가운데가 DATA 대시보드입니다. " +
                "왼쪽으로 스와이프하면 알림, 오른쪽으로 스와이프하면 선택한 Android 위젯이 표시됩니다. " +
                "이 세 페이지는 모두 FlipDash 내부이므로 180° 옵션이 함께 적용됩니다.\n\n" +
                "단, FlipDash 밖으로 빠져나가 삼성 기본 커버 알림/위젯/빠른설정 화면으로 이동하면 " +
                "그 화면은 여전히 삼성 System UI 방향을 따르므로 회전되지 않습니다.\n\n" +
                "일반 앱 권한만으로 비행기 모드/핫스팟을 직접 켜고 끄는 것은 Android에서 막혀 있습니다. " +
                "FlipDash는 상태를 표시하고 관련 시스템 설정을 바로 엽니다.", 14);
        note.setAlpha(0.7f);
        box.addView(note);

        if (looksLikeCoverDisplay() && Prefs.flip180(this)) scroll.setRotation(180f);
        setContentView(scroll);
    }

    private void showDashboard() {
        immersive();
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setImageDrawable(new ColorDrawable(Color.BLACK));
        root.addView(bg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        loadBackground(bg);

        SwipePager pager = new SwipePager(this);
        pager.addView(createWidgetPage(), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pager.addView(createDashboardPage(), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pager.addView(createNotificationPage(), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pager.setPage(1);
        root.addView(pager, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setRotation(Prefs.flip180(this) ? 180f : 0f);
        pager.setLongClickable(true);
        pager.setOnLongClickListener(v -> {
            showSettings();
            return true;
        });

        setContentView(root);
    }

    private View createDashboardPage() {
        FrameLayout page = new FrameLayout(this);
        DashboardView dashboard = new DashboardView(this);
        page.addView(dashboard, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View statusTap = new View(this);
        statusTap.setBackgroundColor(Color.TRANSPARENT);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(dp(130), dp(75), Gravity.TOP | Gravity.RIGHT);
        statusTap.setOnClickListener(v -> {
            if (HotspotDetector.hotspotLikelyOn(this)) {
                safeStart(new Intent("android.settings.TETHER_SETTINGS"));
            } else if (HotspotDetector.airplaneOn(this)) {
                safeStart(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS));
            } else {
                safeStart(new Intent("android.settings.TETHER_SETTINGS"));
            }
        });
        page.addView(statusTap, sp);
        return page;
    }

    private View createNotificationPage() {
        NotificationPageView view = new NotificationPageView(this);
        view.setOnClickListener(v -> {
            if (!FlipNotificationListener.accessEnabled(this)) {
                safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            }
        });
        return view;
    }

    private View createWidgetPage() {
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(0x99000000);

        int id = Prefs.widgetId(this);
        AppWidgetProviderInfo info = id >= 0 ? appWidgetManager.getAppWidgetInfo(id) : null;
        if (id >= 0 && info != null) {
            try {
                AppWidgetHostView hostView = appWidgetHost.createView(this, id, info);
                hostView.setAppWidget(id, info);
                int pad = dp(6);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                lp.setMargins(pad, pad, pad, pad);
                page.addView(hostView, lp);
                return page;
            } catch (Throwable ignored) {}
        }

        TextView empty = new TextView(this);
        empty.setText("위젯 미설정\n메인 화면 FlipDash 설정에서 선택");
        empty.setTextColor(Color.WHITE);
        empty.setGravity(Gravity.CENTER);
        empty.setTextSize(20);
        empty.setAlpha(0.82f);
        page.addView(empty, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return page;
    }

    private void pickAppWidget() {
        pendingWidgetId = appWidgetHost.allocateAppWidgetId();
        Intent pickIntent = new Intent(AppWidgetManager.ACTION_APPWIDGET_PICK);
        pickIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId);
        try {
            startActivityForResult(pickIntent, PICK_WIDGET);
        } catch (Throwable e) {
            appWidgetHost.deleteAppWidgetId(pendingWidgetId);
            pendingWidgetId = -1;
            Toast.makeText(this, "위젯 선택 화면을 열 수 없습니다", Toast.LENGTH_SHORT).show();
        }
    }

    private void configureOrSaveWidget(int appWidgetId) {
        AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(appWidgetId);
        if (info != null && info.configure != null) {
            Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
            intent.setComponent(info.configure);
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            try {
                startActivityForResult(intent, CONFIGURE_WIDGET);
                return;
            } catch (Throwable ignored) {}
        }
        saveWidgetId(appWidgetId);
    }

    private void saveWidgetId(int appWidgetId) {
        int old = Prefs.widgetId(this);
        Prefs.setWidgetId(this, appWidgetId);
        if (old >= 0 && old != appWidgetId) {
            try { appWidgetHost.deleteAppWidgetId(old); } catch (Throwable ignored) {}
        }
        pendingWidgetId = -1;
        Toast.makeText(this, "보조 위젯을 저장했습니다", Toast.LENGTH_SHORT).show();
    }

    private void clearAppWidget() {
        int old = Prefs.widgetId(this);
        if (old >= 0) {
            try { appWidgetHost.deleteAppWidgetId(old); } catch (Throwable ignored) {}
        }
        Prefs.setWidgetId(this, -1);
        Toast.makeText(this, "보조 위젯을 제거했습니다", Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void safeStart(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "설정 화면을 열 수 없습니다", Toast.LENGTH_SHORT).show(); }
    }

    private void pickBackground() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_BG);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_BG && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {}
            Prefs.setBgUri(this, uri.toString());
            Toast.makeText(this, "배경을 저장했습니다", Toast.LENGTH_SHORT).show();
            return;
        }

        if (requestCode == PICK_WIDGET) {
            int id = data != null ? data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) : pendingWidgetId;
            if (resultCode == RESULT_OK && id >= 0) {
                pendingWidgetId = id;
                configureOrSaveWidget(id);
            } else {
                if (id >= 0) try { appWidgetHost.deleteAppWidgetId(id); } catch (Throwable ignored) {}
                pendingWidgetId = -1;
            }
            return;
        }

        if (requestCode == CONFIGURE_WIDGET) {
            int id = data != null ? data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) : pendingWidgetId;
            if (resultCode == RESULT_OK && id >= 0) saveWidgetId(id);
            else {
                if (id >= 0) try { appWidgetHost.deleteAppWidgetId(id); } catch (Throwable ignored) {}
                pendingWidgetId = -1;
            }
        }
    }

    private void loadBackground(ImageView imageView) {
        String s = Prefs.bgUri(this);
        if (s == null) return;
        try {
            Uri uri = Uri.parse(s);
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            Drawable d = ImageDecoder.decodeDrawable(source);
            imageView.setImageDrawable(d);
            if (d instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) d).start();
        } catch (IOException | RuntimeException e) {
            imageView.setImageDrawable(new ColorDrawable(Color.BLACK));
        }
    }

    @Override public void onBackPressed() {
        if (looksLikeCoverDisplay()) showDashboard();
        else super.onBackPressed();
    }
}
