package com.sira.menbarra;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

public class SplashActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundResource(R.drawable.bg_splash);
        setContentView(root);

        LinearLayout group = column();
        group.setGravity(Gravity.CENTER);
        group.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ImageView badge = new ImageView(this);
        badge.setImageResource(R.drawable.brand_icon);
        badge.setScaleType(ImageView.ScaleType.CENTER_CROP);
        badge.setContentDescription("شعار برا السيرة");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(120), dp(120));
        badge.setLayoutParams(blp);
        badge.setElevation(dp(14));

        TextView name = tv("برا السيرة", 40, Color.WHITE, true);
        name.setGravity(Gravity.CENTER);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(22);
        name.setLayoutParams(nlp);

        TextView tag = tv("سيرة… وسر… ومن براها؟", 15, 0xFFC9C3F5, false);
        tag.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(8);
        tag.setLayoutParams(tlp);

        group.addView(badge);
        group.addView(name);
        group.addView(tag);
        root.addView(group, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        badge.setScaleX(0.6f); badge.setScaleY(0.6f); badge.setAlpha(0f);
        name.setAlpha(0f); name.setTranslationY(dp(18)); tag.setAlpha(0f);
        badge.animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setInterpolator(new OvershootInterpolator(1.5f))
                .setDuration(620).start();
        name.animate().alpha(1f).translationY(0).setStartDelay(220).setDuration(460).start();
        tag.animate().alpha(1f).setStartDelay(460).setDuration(420).start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 1500);
    }
}
