package com.sira.menbarra.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** قصاصات احتفالية بسيطة ترسم فوق الشاشة عند نهاية اللعبة. */
public class ConfettiView extends View {
    private static final int[] COLORS = {
            0xFF7C5CFF, 0xFF22D3EE, 0xFFF6C453, 0xFF34D399, 0xFFFB7185, 0xFFFFFFFF
    };
    private static final long DURATION = 2100L;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Piece> pieces = new ArrayList<>();
    private final Random rnd = new Random();
    private final float density;
    private long startAt = 0L;
    private boolean started = false;

    private static class Piece {
        float x, y, vx, vy, size, angle, spin, sway;
        int color;
    }

    public ConfettiView(Context c) {
        super(c);
        density = getResources().getDisplayMetrics().density;
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        pieces.clear();
        int count = w > 0 ? Math.min(110, Math.max(60, w / 10)) : 80;
        for (int i = 0; i < count; i++) {
            Piece p = new Piece();
            p.x = rnd.nextFloat() * w;
            p.y = -rnd.nextFloat() * h * 0.35f - dp(12);
            p.vx = (rnd.nextFloat() - 0.5f) * dp(120);
            p.vy = dp(160) + rnd.nextFloat() * dp(320);
            p.size = dp(5) + rnd.nextFloat() * dp(8);
            p.angle = rnd.nextFloat() * 360f;
            p.spin = (rnd.nextFloat() - 0.5f) * 540f;
            p.sway = rnd.nextFloat() * 6.28f;
            p.color = COLORS[rnd.nextInt(COLORS.length)];
            pieces.add(p);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!started) return;
        long now = android.os.SystemClock.uptimeMillis();
        float t = Math.min(1f, (now - startAt) / (float) DURATION);
        float seconds = t * (DURATION / 1000f);
        float fade = t < 0.72f ? 1f : (1f - (t - 0.72f) / 0.28f);
        for (Piece p : pieces) {
            float y = p.y + p.vy * seconds + 0.5f * dp(420) * seconds * seconds;
            float x = p.x + p.vx * seconds + (float) Math.sin(seconds * 3.4f + p.sway) * dp(18);
            if (y > getHeight() + dp(24)) continue;
            paint.setColor(p.color);
            paint.setAlpha((int) (255 * Math.max(0f, fade)));
            canvas.save();
            canvas.rotate(p.angle + p.spin * seconds, x, y);
            RectF r = new RectF(x - p.size / 2f, y - p.size / 4f, x + p.size / 2f, y + p.size / 4f);
            canvas.drawRoundRect(r, p.size / 4f, p.size / 4f, paint);
            canvas.restore();
        }
        if (t < 1f) postInvalidateOnAnimation();
        else post(this::removeSelf);
    }

    private void removeSelf() {
        if (getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) getParent()).removeView(this);
        }
    }

    public void play() {
        if (started) return;
        started = true;
        startAt = android.os.SystemClock.uptimeMillis();
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(DURATION);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(x -> invalidate());
        a.start();
        postInvalidateOnAnimation();
    }

    private float dp(float v) { return v * density; }
}
