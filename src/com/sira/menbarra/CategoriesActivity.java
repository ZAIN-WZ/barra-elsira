package com.sira.menbarra;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.data.Category;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

import java.util.List;

public class CategoriesActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "اختر نوع السيرة");

        LinearLayout random = heroCard();
        random.setClickable(true);
        random.setFocusable(true);
        LinearLayout rr = row();
        TextView re = tv("🎲", 30, COL_ACCENT, false);
        re.setGravity(Gravity.CENTER);
        GradientDrawable rg = new GradientDrawable();
        rg.setColor(0x33F6C453);
        rg.setCornerRadius(dp(18));
        rg.setStroke(dp(1), 0x66F6C453);
        re.setBackground(rg);
        re.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(58)));
        rr.addView(re);
        rr.addView(hspace(14));
        LinearLayout rn = column();
        rn.addView(tv("نوع عشوائي", 19, 0xFFFFFFFF, true));
        rn.addView(space(3));
        rn.addView(label("كل جولة نوع مختلف", 12, 0xFFD8D3F7));
        rr.addView(rn, weight());
        rr.addView(tv("‹", 24, 0xFFD8D3F7, false));
        random.addView(rr);
        random.setOnClickListener(v -> {
            Ui.haptic(v);
            Intent i = new Intent(this, SetupActivity.class);
            i.putExtra("category", "");
            startActivity(i);
        });
        pressFx(random);
        s.addView(random);
        s.addView(space(20));

        s.addView(sectionHeader("التصنيفات", db.categories().size() + " نوعاً"));
        s.addView(space(10));

        List<Category> cats = db.categories();
        LinearLayout pair = null;
        for (int idx = 0; idx < cats.size(); idx++) {
            Category c = cats.get(idx);
            int count = db.countSiras(c.name);
            View card = catCard(c, count);
            if (idx % 2 == 0) {
                pair = row();
                pair.addView(card, weight());
                pair.addView(hspace(12));
                s.addView(pair);
                s.addView(space(12));
            } else {
                pair.addView(card, weight());
            }
        }
        if (cats.size() % 2 == 1 && pair != null) {
            View filler = new View(this);
            pair.addView(filler, weight());
        }
        s.addView(space(8));
        TextView manage = ghostButton("إدارة السير والكلمات");
        manage.setOnClickListener(v -> go(SirasActivity.class));
        s.addView(manage, matchWrap());
    }

    private View catCard(Category c, int count) {
        int color = parseColor(c.color, COL_PRIMARY);
        LinearLayout l = column();
        l.setClickable(true);
        l.setFocusable(true);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{tint(color, 0.20f), 0xFF151C34});
        g.setCornerRadius(dp(22));
        g.setStroke(dp(1), withAlpha(color, 0x55));
        l.setBackground(g);
        l.setPadding(dp(14), dp(14), dp(14), dp(14));
        l.setMinimumHeight(dp(126));

        LinearLayout top = row();
        TextView e = tv(empty(c.emoji) ? "✨" : c.emoji, 24, color, false);
        e.setGravity(Gravity.CENTER);
        GradientDrawable eg = new GradientDrawable();
        eg.setColor(withAlpha(color, 0x2E));
        eg.setCornerRadius(dp(14));
        e.setBackground(eg);
        e.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        top.addView(e);
        View spacer = new View(this);
        top.addView(spacer, weight());
        top.addView(tv("‹", 18, 0x88FFFFFF, false));
        l.addView(top);
        l.addView(space(10));
        TextView n = tv(c.name, 15, COL_TEXT, true);
        n.setMaxLines(1);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        l.addView(n);
        l.addView(space(3));
        l.addView(label(count + " سيرة", 11, 0xFFD8D3F7));
        l.setOnClickListener(v -> {
            Ui.haptic(v);
            Intent i = new Intent(this, SetupActivity.class);
            i.putExtra("category", c.name);
            startActivity(i);
        });
        pressFx(l);
        Ui.fadeIn(l);
        return l;
    }

    private int tint(int color, float amount) {
        int base = 0xFF151C34;
        int r = (int) (Color.red(color) * amount + Color.red(base) * (1 - amount));
        int g = (int) (Color.green(color) * amount + Color.green(base) * (1 - amount));
        int b = (int) (Color.blue(color) * amount + Color.blue(base) * (1 - amount));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
