package com.sira.menbarra;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

public class MainActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
    }

    private void render() {
        LinearLayout s = screen(true);

        LinearLayout brand = row();
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.brand_icon);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setContentDescription("شعار برا السيرة");
        logo.setElevation(dp(6));
        logo.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        brand.addView(logo);
        brand.addView(hspace(10));
        LinearLayout names = column();
        names.addView(title("برا السيرة", 21));
        names.addView(label("لعبة التخمين الجماعية", 11, COL_MUTED));
        brand.addView(names, weight());
        TextView how = tv("؟", 17, COL_TEXT, true);
        how.setGravity(Gravity.CENTER);
        how.setBackgroundResource(R.drawable.bg_badge);
        how.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        how.setOnClickListener(v -> { Ui.haptic(v); go(HowToPlayActivity.class); });
        brand.addView(how);
        s.addView(brand);
        s.addView(space(18));

        int siras = db.allSiras().size();
        int cats = db.categories().size();
        int hokm = db.hokm(null).size();
        int players = db.players().size();

        LinearLayout hero = heroCard();
        TextView eyebrow = label("أوفلاين • بلا إعلانات", 11, 0xFFD8D3F7);
        eyebrow.setBackgroundResource(R.drawable.bg_chip);
        eyebrow.setPadding(dp(11), dp(5), dp(11), dp(5));
        LinearLayout eyebrowRow = row();
        eyebrowRow.addView(eyebrow);
        hero.addView(eyebrowRow);
        hero.addView(space(14));
        TextView h1 = tv("سيرة واحدة…\nواحد منكم براها!", 29, 0xFFFFFFFF, true);
        h1.setLineSpacing(dp(4), 1f);
        hero.addView(h1);
        hero.addView(space(8));
        hero.addView(label("اسألوا، صوّتوا، واكتشفوا من يدّعي المعرفة.", 13, 0xFFD8D3F7));
        hero.addView(space(18));
        TextView play = primaryButton("▶  ابدأ اللعب");
        play.setTextSize(17);
        play.setOnClickListener(v -> { Ui.haptic(v); go(CategoriesActivity.class); });
        hero.addView(play, matchWrap());
        hero.addView(space(16));

        LinearLayout stats = row();
        stats.addView(heroStat(String.valueOf(siras), "سيرة"), weight());
        stats.addView(statDivider());
        stats.addView(heroStat(String.valueOf(cats), "تصنيف"), weight());
        stats.addView(statDivider());
        stats.addView(heroStat(String.valueOf(hokm), "حكم"), weight());
        stats.addView(statDivider());
        stats.addView(heroStat(String.valueOf(players), "لاعب"), weight());
        hero.addView(stats);
        s.addView(hero);
        s.addView(space(22));

        s.addView(sectionHeader("اللعب والإدارة", null));
        s.addView(space(10));

        s.addView(actionRow("📚", "السير والكلمات", siras + " سيرة • " + cats + " تصنيف", COL_PRIMARY, v -> go(SirasActivity.class)));
        s.addView(space(8));
        s.addView(actionRow("⚖️", "الأحكام", hokm + " حكماً جاهزاً", COL_SECONDARY, v -> go(HokmActivity.class)));
        s.addView(space(8));
        s.addView(actionRow("🗂️", "سجل الجولات", "نتائجك السابقة", COL_ACCENT, v -> go(HistoryActivity.class)));
        s.addView(space(8));
        s.addView(actionRow("🎒", "الأدوات والقدرات", "الجوائز وشرحها", 0xFFFB7185, v -> go(AbilitiesActivity.class)));
        s.addView(space(8));
        s.addView(actionRow("⚙️", "الإعدادات", "نسخ احتياطي وتفضيلات", COL_SUCCESS, v -> go(SettingsActivity.class)));
        s.addView(space(16));
    }

    private View heroStat(String value, String caption) {
        LinearLayout c = column();
        c.setGravity(Gravity.CENTER);
        TextView v = tv(value, 18, 0xFFFFFFFF, true);
        v.setGravity(Gravity.CENTER);
        TextView t = tv(caption, 10, 0xFFC9C3F5, false);
        t.setGravity(Gravity.CENTER);
        c.addView(v);
        c.addView(space(1));
        c.addView(t);
        return c;
    }

    private View statDivider() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(1), dp(24)));
        v.setBackgroundColor(0x22FFFFFF);
        return v;
    }

    private View actionRow(String emoji, String name, String desc, int color, View.OnClickListener click) {
        LinearLayout c = card();
        c.setPadding(dp(14), dp(13), dp(14), dp(13));
        c.setClickable(true);
        c.setFocusable(true);
        LinearLayout r = row();
        TextView icon = tv(emoji, 21, color, false);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(withAlpha(color, 0x26));
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), withAlpha(color, 0x59));
        icon.setBackground(g);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        r.addView(icon);
        r.addView(hspace(12));
        LinearLayout t = column();
        t.addView(tv(name, 15, COL_TEXT, true));
        t.addView(space(2));
        t.addView(label(desc, 11, COL_MUTED));
        r.addView(t, weight());
        r.addView(tv("‹", 22, COL_MUTED, false));
        c.addView(r);
        c.setOnClickListener(v -> { Ui.haptic(v); click.onClick(v); });
        pressFx(c);
        Ui.fadeIn(c);
        return c;
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    @Override protected void onResume() {
        super.onResume();
        // Rebuild on every resume so stats reflect imports, restores and edits.
        render();
    }
}
