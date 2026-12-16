package com.sira.menbarra;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
        logo.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        brand.addView(logo);
        brand.addView(hspace(12));
        LinearLayout names = column();
        names.addView(title("برا السيرة", 23));
        names.addView(label("لعبة التخمين والمرح الجماعي", 12, COL_MUTED));
        brand.addView(names, weight());
        TextView how = ghostButton("كيف نلعب؟");
        how.setOnClickListener(v -> { Ui.haptic(v); go(HowToPlayActivity.class); });
        brand.addView(how);
        s.addView(brand);
        s.addView(space(20));

        LinearLayout hero = heroCard();
        TextView eyebrow = label("النسخة الجديدة • بلا إعلانات", 12, 0xFFC9C3F5);
        hero.addView(eyebrow);
        hero.addView(space(8));
        TextView h1 = tv("سيرة واحدة…\nواحد منكم براها!", 30, 0xFFFFFFFF, true);
        h1.setLineSpacing(dp(5), 1f);
        hero.addView(h1);
        hero.addView(space(8));
        hero.addView(label("اعرفوا السيرة، اسألوا بعضكم، واكتشفوا من يدّعي أنه يعرفها.", 14, 0xFFD8D3F7));
        hero.addView(space(18));
        TextView play = primaryButton("▶  ابدأ اللعب الآن");
        play.setTextSize(17);
        play.setBackgroundResource(R.drawable.bg_button_primary);
        play.setOnClickListener(v -> { Ui.haptic(v); go(CategoriesActivity.class); });
        hero.addView(play, matchWrap());
        s.addView(hero);
        s.addView(space(16));

        int siras = db.allSiras().size();
        int cats = db.categories().size();
        int hokm = db.hokm(null).size();
        int players = db.players().size();

        LinearLayout stats = row();
        stats.addView(statPill(String.valueOf(siras), "سيرة"), weight());
        stats.addView(hspace(10));
        stats.addView(statPill(String.valueOf(cats), "تصنيف"), weight());
        stats.addView(hspace(10));
        stats.addView(statPill(String.valueOf(hokm), "حكم"), weight());
        stats.addView(hspace(10));
        stats.addView(statPill(String.valueOf(players), "لاعب"), weight());
        s.addView(stats);
        s.addView(space(22));

        s.addView(sectionHeader("إدارة المحتوى", "كل شيء بين يديك"));
        s.addView(space(10));

        LinearLayout r1 = row();
        r1.addView(menuCard("📚", "السير والكلمات", "أضف، عدّل، واحذف", COL_PRIMARY, v -> go(SirasActivity.class)), weight());
        r1.addView(hspace(12));
        r1.addView(menuCard("⚖️", "الأحكام", "عجلة، يدوي، وذكاء اصطناعي", COL_SECONDARY, v -> go(HokmActivity.class)), weight());
        s.addView(r1);
        s.addView(space(12));
        LinearLayout r2 = row();
        r2.addView(menuCard("🗂️", "سجل الجولات", "نتائجك السابقة", COL_ACCENT, v -> go(HistoryActivity.class)), weight());
        r2.addView(hspace(12));
        r2.addView(menuCard("⚙️", "الإعدادات", "نسخ احتياطي وتفضيلات", COL_SUCCESS, v -> go(SettingsActivity.class)), weight());
        s.addView(r2);
        s.addView(space(12));
        TextView abilities = secondaryButton("🎒 الأدوات والقدرات — تعرّف على الجوائز وشرحها");
        abilities.setOnClickListener(v -> { Ui.haptic(v); go(AbilitiesActivity.class); });
        s.addView(abilities, matchWrap());
        s.addView(space(22));

        LinearLayout tip = cardAlt();
        TextView tipTitle = tv("💡 جرّب وضع الأعضاء", 15, COL_TEXT, true);
        tip.addView(tipTitle);
        tip.addView(space(4));
        tip.addView(label("كل لاعب يبدأ بثلاثة قلوب. من يُخطئ في التصويت يفقد قلباً… وآخر من يبقى يفوز.", 13, COL_MUTED));
        s.addView(tip);
        s.addView(space(18));
        TextView foot = label("صُنعت بحب • تعمل بالكامل دون إنترنت", 11, 0xFF6F7A9E);
        foot.setGravity(Gravity.CENTER);
        s.addView(foot, matchWrap());
    }

    private View menuCard(String emoji, String name, String desc, int color, View.OnClickListener click) {
        LinearLayout c = card();
        c.setClickable(true);
        c.setFocusable(true);
        TextView e = tv(emoji, 24, color, false);
        e.setGravity(Gravity.CENTER);
        e.setBackgroundResource(R.drawable.bg_badge);
        e.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        c.addView(e);
        c.addView(space(10));
        TextView n = tv(name, 15, COL_TEXT, true);
        c.addView(n);
        c.addView(space(3));
        c.addView(label(desc, 11, COL_MUTED));
        c.setOnClickListener(v -> { Ui.haptic(v); click.onClick(v); });
        pressFx(c);
        Ui.fadeIn(c);
        return c;
    }

    @Override protected void onResume() {
        super.onResume();
        // Rebuild on every resume so stats reflect imports, restores and edits
        // made in other screens.
        render();
    }
}
