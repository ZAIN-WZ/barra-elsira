package com.sira.menbarra.util;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Ui {
    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void toast(Context c, String s) {
        if (c != null) Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    public static void fadeIn(View v) {
        if (v == null) return;
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(280).start();
    }

    public static void slideUp(View v) {
        if (v == null) return;
        v.setTranslationY(dp(v.getContext(), 18));
        v.setAlpha(0f);
        v.animate().translationY(0).alpha(1f).setDuration(320).start();
    }

    public static void pop(View v) {
        if (v == null) return;
        v.setScaleX(0.92f); v.setScaleY(0.92f); v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260).start();
    }

    public static void haptic(View v) {
        if (v == null) return;
        if (Prefs.haptics(v.getContext())) v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        SoundFx.click(v.getContext());
    }

    public static void fullscreenDark(Activity a) {
        Window w = a.getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.parseColor("#0A0E1A"));
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(true);
        }
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        int flags = w.getDecorView().getSystemUiVisibility();
        flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        w.getDecorView().setSystemUiVisibility(flags);
    }

    public static String date(long ms) {
        return new SimpleDateFormat("dd MMM yyyy • HH:mm", new Locale("ar")).format(new Date(ms));
    }

    public static String shortDate(long ms) {
        return new SimpleDateFormat("dd/MM/yyyy", new Locale("ar")).format(new Date(ms));
    }
}
