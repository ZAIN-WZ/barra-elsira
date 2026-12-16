package com.sira.menbarra;

import android.content.Intent;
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

        TextView intro = label("كل نوع يحتوي على مجموعة كلمات وسير مختلفة. اختر نوعاً واحداً، أو دع الحظ يختار لك.", 13, COL_MUTED);
        s.addView(intro);
        s.addView(space(14));

        LinearLayout random = heroCard();
        random.setClickable(true);
        random.setFocusable(true);
        LinearLayout randomRow = row();
        TextView re = tv("🎲", 30, COL_ACCENT, false);
        re.setGravity(Gravity.CENTER);
        re.setBackgroundResource(R.drawable.bg_badge);
        re.setLayoutParams(new LinearLayout.LayoutParams(dp(62), dp(62)));
        randomRow.addView(re);
        randomRow.addView(hspace(12));
        LinearLayout rn = column();
        rn.addView(tv("نوع عشوائي كل جولة", 17, COL_TEXT, true));
        rn.addView(space(3));
        rn.addView(label("يتغير النوع تلقائياً بين الجولات — مفاجأة دائمة", 12, COL_MUTED));
        randomRow.addView(rn, weight());
        random.addView(randomRow);
        random.setOnClickListener(v -> {
            Ui.haptic(v);
            Intent i = new Intent(this, SetupActivity.class);
            i.putExtra("category", "");
            startActivity(i);
        });
        pressFx(random);
        s.addView(random);
        s.addView(space(18));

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
        LinearLayout l = card();
        l.setClickable(true);
        l.setFocusable(true);
        int color = parseColor(c.color, COL_PRIMARY);
        TextView e = tv(empty(c.emoji) ? "✨" : c.emoji, 24, color, false);
        e.setGravity(Gravity.CENTER);
        e.setBackgroundResource(R.drawable.bg_badge);
        e.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        l.addView(e);
        l.addView(space(10));
        TextView n = tv(c.name, 15, COL_TEXT, true);
        n.setMaxLines(1);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        l.addView(n);
        l.addView(space(3));
        l.addView(label(count + " سيرة", 11, COL_MUTED));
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
}
