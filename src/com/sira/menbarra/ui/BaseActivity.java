package com.sira.menbarra.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.sira.menbarra.R;
import com.sira.menbarra.data.Db;
import com.sira.menbarra.data.SeedData;
import com.sira.menbarra.util.SoundFx;
import com.sira.menbarra.util.Ui;

public abstract class BaseActivity extends Activity {
    protected Db db;

    public static final int COL_BG = 0xFF0A0E1A;
    public static final int COL_TEXT = 0xFFF5F7FF;
    public static final int COL_MUTED = 0xFF9AA6C9;
    public static final int COL_PRIMARY = 0xFF7C5CFF;
    public static final int COL_SECONDARY = 0xFF22D3EE;
    public static final int COL_ACCENT = 0xFFF6C453;
    public static final int COL_SUCCESS = 0xFF34D399;
    public static final int COL_DANGER = 0xFFFB7185;
    public static final int COL_WARNING = 0xFFFBBF24;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.fullscreenDark(this);
        db = Db.get(this);
        SeedData.seedIfNeeded(this);
        SoundFx.preload(this);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    // ======================= layout helpers =======================

    protected int dp(float v) { return Ui.dp(this, v); }

    protected FrameLayout baseRoot() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundResource(R.drawable.bg_app);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);
        return root;
    }

    protected LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    protected LinearLayout row() {
        LinearLayout l = column();
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    protected LinearLayout screen(boolean scrollable) {
        FrameLayout root = baseRoot();
        LinearLayout content = column();
        content.setPadding(dp(20), dp(18) + statusBar(), dp(20), dp(20) + navBar());
        content.setAlpha(0f);
        content.setTranslationY(dp(6));
        content.post(() -> content.animate().alpha(1f).translationY(0f)
                .setDuration(200).setInterpolator(new DecelerateInterpolator()).start());
        if (scrollable) {
            ScrollView sc = new ScrollView(this);
            sc.setFillViewport(true);
            sc.setClipToPadding(false);
            sc.setVerticalScrollBarEnabled(false);
            sc.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            root.addView(sc, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return content;
    }

    protected int statusBar() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    protected int navBar() {
        int id = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    protected TextView tv(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(dp(3), 1f);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        return t;
    }

    protected TextView label(String text, float size, int color) { return tv(text, size, color, false); }
    protected TextView title(String text, float size) { return tv(text, size, COL_TEXT, true); }

    protected ImageView icon(int res, int color, int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        iv.setLayoutParams(lp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    protected View space(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h)));
        return v;
    }

    protected View hspace(int w) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(w), 1));
        return v;
    }

    protected View divider() {
        View v = new View(this);
        v.setBackgroundColor(0x22FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(10);
        v.setLayoutParams(lp);
        return v;
    }

    protected LinearLayout card() {
        LinearLayout l = column();
        l.setBackgroundResource(R.drawable.bg_card);
        l.setPadding(dp(18), dp(18), dp(18), dp(18));
        return l;
    }

    protected LinearLayout cardAlt() {
        LinearLayout l = column();
        l.setBackgroundResource(R.drawable.bg_card_alt);
        l.setPadding(dp(18), dp(18), dp(18), dp(18));
        return l;
    }

    protected LinearLayout heroCard() {
        LinearLayout l = column();
        l.setBackgroundResource(R.drawable.bg_card_hero);
        l.setPadding(dp(20), dp(20), dp(20), dp(20));
        return l;
    }

    protected TextView button(String text, boolean primary) {
        TextView b = tv(text, 16, primary ? Color.WHITE : COL_TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(primary ? R.drawable.bg_button_primary : R.drawable.bg_button_secondary);
        b.setPadding(dp(20), dp(16), dp(20), dp(16));
        b.setClickable(true);
        b.setFocusable(true);
        b.setMinHeight(dp(54));
        b.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        b.setOnClickListener(v -> Ui.haptic(v));
        pressFx(b);
        return b;
    }

    protected TextView primaryButton(String text) { return button(text, true); }
    protected TextView secondaryButton(String text) { return button(text, false); }

    protected TextView ghostButton(String text) {
        TextView b = tv(text, 14, COL_MUTED, false);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(R.drawable.bg_button_ghost);
        b.setPadding(dp(18), dp(12), dp(18), dp(12));
        b.setClickable(true);
        b.setFocusable(true);
        b.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        b.setOnClickListener(v -> Ui.haptic(v));
        pressFx(b);
        return b;
    }

    protected void pressFx(View v) {
        v.setOnTouchListener((view, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return false;
        });
    }

    @Override
    public void startActivity(Intent intent) {
        super.startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    protected TextView chip(String text, boolean selected) {
        TextView c = tv(text, 13, selected ? Color.WHITE : COL_TEXT, selected);
        c.setGravity(Gravity.CENTER);
        c.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        c.setPadding(dp(16), dp(9), dp(16), dp(9));
        c.setClickable(true);
        c.setFocusable(true);
        return c;
    }

    protected LinearLayout topBar(String heading) {
        LinearLayout bar = row();
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv("‹", 34, COL_TEXT, true);
        back.setGravity(Gravity.CENTER);
        back.setBackgroundResource(R.drawable.bg_button_ghost);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(46), dp(46));
        back.setLayoutParams(blp);
        back.setClickable(true);
        back.setFocusable(true);
        back.setOnClickListener(v -> { Ui.haptic(v); onBackPressed(); });
        bar.addView(back);
        bar.addView(hspace(12));
        TextView t = title(heading, 21);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t.setLayoutParams(tlp);
        bar.addView(t);
        return bar;
    }

    protected void addTopBar(LinearLayout parent, String heading) {
        parent.addView(topBar(heading));
        parent.addView(space(14));
    }

    protected LinearLayout sectionHeader(String heading, String side) {
        LinearLayout r = row();
        View bar = new View(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COL_ACCENT);
        bg.setCornerRadius(dp(2));
        bar.setBackground(bg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(4), dp(18));
        blp.leftMargin = dp(2);
        blp.rightMargin = dp(10);
        bar.setLayoutParams(blp);
        r.addView(bar);
        TextView t = title(heading, 17);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (side != null) r.addView(label(side, 12, COL_MUTED));
        return r;
    }

    protected LinearLayout statPill(String value, String caption) {
        LinearLayout l = column();
        l.setGravity(Gravity.CENTER);
        l.setBackgroundResource(R.drawable.bg_card_alt);
        l.setPadding(dp(12), dp(12), dp(12), dp(12));
        TextView v = tv(value, 18, COL_ACCENT, true);
        v.setGravity(Gravity.CENTER);
        TextView c = tv(caption, 11, COL_MUTED, false);
        c.setGravity(Gravity.CENTER);
        l.addView(v);
        l.addView(space(2));
        l.addView(c);
        return l;
    }

    protected LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    protected LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    protected int parseColor(String hex, int fallback) {
        try { return Color.parseColor(hex); } catch (Exception e) { return fallback; }
    }

    protected void tintBackground(View v, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), 0x33FFFFFF);
        v.setBackground(g);
    }

    /** تأثير احتفالي خفيف فوق الشاشة الحالية. */
    protected void celebrate() {
        ViewGroup root = findViewById(android.R.id.content);
        if (root == null) return;
        ConfettiView cv = new ConfettiView(this);
        cv.setElevation(dp(30));
        root.addView(cv, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        cv.play();
    }

    protected void go(Class<?> cls) {
        startActivity(new Intent(this, cls));
    }

    protected void go(Class<?> cls, String key, String value) {
        Intent i = new Intent(this, cls);
        if (key != null) i.putExtra(key, value);
        startActivity(i);
    }

    protected String str(Intent i, String key, String def) {
        String v = i.getStringExtra(key);
        return v == null ? def : v;
    }

    protected boolean bool(Intent i, String key, boolean def) {
        return i.getBooleanExtra(key, def);
    }

    protected int integer(Intent i, String key, int def) {
        return i.getIntExtra(key, def);
    }

    protected void toast(String s) { Ui.toast(this, s); }

    protected void animateIn(View v) { Ui.slideUp(v); }

    protected TextView iconButton(int res, int tint, Runnable action) {
        ImageView iv = icon(res, tint, 22);
        FrameLayout wrap = null;
        TextView holder = tv("", 1, Color.TRANSPARENT, false);
        holder.setBackgroundResource(R.drawable.bg_button_ghost);
        holder.setGravity(Gravity.CENTER);
        holder.setClickable(true);
        holder.setFocusable(true);
        holder.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        holder.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        holder.setOnClickListener(v -> { Ui.haptic(v); action.run(); });
        return holder;
    }

    protected String join(String[] arr, String sep, int from) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < arr.length; i++) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    protected boolean empty(String s) { return TextUtils.isEmpty(s) || s.trim().isEmpty(); }
}
