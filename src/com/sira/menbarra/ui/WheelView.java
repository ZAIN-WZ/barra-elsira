package com.sira.menbarra.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

public class WheelView extends View {
    private static final int[] PALETTE = {
            0xFF7C5CFF, 0xFF5B3FE0, 0xFF22D3EE, 0xFF0EA5B7,
            0xFFF6C453, 0xFFD99A2B, 0xFFFB7185, 0xFFBE3E5A,
            0xFF34D399, 0xFF178A67
    };

    private final List<String> items = new ArrayList<>();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint center = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointer = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private RadialGradient glowShader;
    private RadialGradient glossShader;
    private float rotation = 0f;
    private int selected = -1;
    private boolean spinning = false;
    private final String[] numerals = {"١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "١٠", "١١", "١٢"};

    public WheelView(Context c) {
        super(c);
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(dp(6));
        ring.setColor(0x55F6C453);
        center.setColor(0xFF151A33);
        glow.setColor(0x227C5CFF);
        pointer.setColor(0xFFF6C453);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(1.2f));
        line.setColor(0x33000000);
        sel.setColor(0x2EFFFFFF);
        text.setShadowLayer(dp(2f), 0, dp(1f), 0x99000000);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float cx = w / 2f, cy = h / 2f;
        float radius = Math.min(w, h) / 2f - dp(18);
        if (radius <= 0) return;
        glowShader = new RadialGradient(cx, cy, radius + dp(26),
                new int[]{0x337C5CFF, 0x117C5CFF, 0x007C5CFF},
                new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP);
        glossShader = new RadialGradient(cx - radius * 0.35f, cy - radius * 0.45f, radius * 1.45f,
                new int[]{0x1CFFFFFF, 0x0AFFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
    }

    public void setItems(List<String> list) {
        items.clear();
        if (list != null) items.addAll(list);
        selected = -1;
        rotation = 0;
        invalidate();
    }

    public int getSelectedIndex() { return selected; }

    public boolean isSpinning() { return spinning; }

    public void spinTo(int index, long duration, final Runnable onEnd) {
        if (items.isEmpty()) return;
        int n = items.size();
        int safe = Math.max(0, Math.min(index, n - 1));
        float sweep = 360f / n;
        float base = -90f - (safe + 0.5f) * sweep;
        float current = rotation % 360f;
        float target = base;
        while (target <= current) target += 360f;
        target += 360f * (3 + (int) (Math.random() * 3));
        spinning = true;
        ValueAnimator anim = ValueAnimator.ofFloat(rotation, target);
        anim.setDuration(duration);
        anim.setInterpolator(new DecelerateInterpolator(1.6f));
        anim.addUpdateListener(a -> {
            rotation = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                spinning = false;
                selected = safe;
                invalidate();
                if (onEnd != null) onEnd.run();
            }
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float radius = Math.min(w, h) / 2f - dp(18);
        int n = items.size();
        if (n == 0) return;

        if (glowShader != null) {
            glow.setShader(glowShader);
            c.drawCircle(cx, cy, radius + dp(26), glow);
            glow.setShader(null);
        }
        float sweep = 360f / n;
        for (int i = 0; i < n; i++) {
            float start = rotation + i * sweep;
            fill.setColor(PALETTE[i % PALETTE.length]);
            oval.set(cx - radius, cy - radius, cx + radius, cy + radius);
            c.drawArc(oval, start, sweep + 0.3f, true, fill);

            fill.setColor(0x33FFFFFF);
            c.drawArc(oval, start, sweep + 0.3f, true, fill);
            fill.setColor(PALETTE[i % PALETTE.length]);
            c.drawCircle(cx + (float) Math.cos(Math.toRadians(start + sweep / 2)) * radius * 0.86f,
                    cy + (float) Math.sin(Math.toRadians(start + sweep / 2)) * radius * 0.86f, dp(2.4f), fill);
        }

        // فواصل رقيقة بين القطاعات
        for (int i = 0; i < n; i++) {
            float a = rotation + i * sweep;
            float x1 = cx + (float) Math.cos(Math.toRadians(a)) * radius;
            float y1 = cy + (float) Math.sin(Math.toRadians(a)) * radius;
            c.drawLine(cx, cy, x1, y1, line);
        }

        // لمعان زجاجي خفيف
        if (glossShader != null) {
            gloss.setShader(glossShader);
            c.drawCircle(cx, cy, radius, gloss);
            gloss.setShader(null);
        }

        // إبراز القطاع الفائز بعد التوقف
        if (selected >= 0 && !spinning) {
            oval.set(cx - radius, cy - radius, cx + radius, cy + radius);
            c.drawArc(oval, rotation + selected * sweep, sweep + 0.3f, true, sel);
        }

        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(dp(7));
        ring.setColor(0x88F6C453);
        c.drawCircle(cx, cy, radius, ring);
        ring.setStrokeWidth(dp(1));
        ring.setColor(0x33FFFFFF);
        c.drawCircle(cx, cy, radius + dp(10), ring);

        text.setTextSize(radius * (n > 8 ? 0.11f : 0.13f));
        for (int i = 0; i < n; i++) {
            float mid = rotation + (i + 0.5f) * sweep;
            c.save();
            c.rotate(mid + 90f, cx, cy);
            c.drawText(i < numerals.length ? numerals[i] : String.valueOf(i + 1), cx, cy - radius * 0.64f, text);
            c.restore();
        }

        float cr = radius * 0.26f;
        center.setColor(0xFF2A3458);
        c.drawCircle(cx, cy, cr, center);
        center.setColor(0xFF121830);
        c.drawCircle(cx, cy, cr * 0.88f, center);
        ring.setStrokeWidth(dp(4));
        ring.setColor(0xFFF6C453);
        c.drawCircle(cx, cy, cr, ring);
        text.setTextSize(cr * 0.72f);
        c.drawText("؟", cx, cy + cr * 0.28f, text);

        Path p = new Path();
        p.moveTo(cx - dp(13), dp(2));
        p.lineTo(cx + dp(13), dp(2));
        p.lineTo(cx, dp(25));
        p.close();
        pointer.setColor(0x77000000);
        c.save();
        c.translate(0, dp(2.5f));
        c.drawPath(p, pointer);
        c.restore();
        pointer.setColor(0xFFF6C453);
        c.drawPath(p, pointer);
        pointer.setColor(0xFF9A6A00);
        c.drawCircle(cx, dp(10), dp(3.2f), pointer);
        pointer.setColor(0xFFF6C453);
    }

    public static String[] palette() {
        return new String[]{"#7C5CFF", "#22D3EE", "#F6C453"};
    }
}
