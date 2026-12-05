package com.sira.menbarra;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.data.Collectables;
import com.sira.menbarra.ui.BaseActivity;

public class AbilitiesActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "الأدوات والقدرات");

        LinearLayout hero = heroCard();
        hero.addView(tv("🎒 كيف تربح الأدوات؟", 19, 0xFFFFFFFF, true));
        hero.addView(space(6));
        hero.addView(label("بعد كل جولة، من خمّن صح (صوّت لبرا السيرة) أو عرف السيرة عنده فرصة يربح أداة عشوائية. ممكن أكثر من لاعب يربح، وليس دائماً. كل أداة لا تظهر إلا في وقتها الصحيح: كشف الأدوار عند البطاقة، حذف الخيارات عند التخمين، والحكم/النقاط بعد التصويت.", 13, 0xFFD8D3F7));
        s.addView(hero);
        s.addView(space(16));

        s.addView(sectionHeader("قائمة الأدوات", Collectables.types().length + " أداة"));
        s.addView(space(8));

        for (String type : Collectables.types()) {
            LinearLayout card = card();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(9);
            card.setLayoutParams(lp);

            LinearLayout top = row();
            TextView emoji = tv(Collectables.emojiOf(type), 24, Color.WHITE, false);
            emoji.setGravity(Gravity.CENTER);
            emoji.setBackgroundResource(R.drawable.bg_badge);
            emoji.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
            top.addView(emoji);
            top.addView(hspace(12));

            LinearLayout names = column();
            names.addView(tv(Collectables.nameOf(type), 15, COL_TEXT, true));
            names.addView(space(2));
            String rank = Collectables.rankName(Collectables.rankOf(type));
            TextView badge = label(rank, 10, rankColor(Collectables.rankOf(type)));
            names.addView(badge);
            top.addView(names, weight());
            card.addView(top);

            card.addView(space(8));
            card.addView(label(Collectables.descOf(type), 12, COL_MUTED));
            s.addView(card);
        }

        s.addView(space(6));
        LinearLayout note = cardAlt();
        note.addView(tv("ملاحظات", 14, COL_TEXT, true));
        note.addView(space(4));
        note.addView(label("• كل أداة تظهر فقط في مرحلتها المناسبة.\n• بعض الأدوات تخصّ برا السيرة فقط.\n• تُستهلك الأداة بعد الاستخدام.\n• إذا خرج اللاعب تبقى أدواته محفوظة.", 12, COL_MUTED));
        s.addView(note);
        s.addView(space(16));

        TextView back = primaryButton("فهمت");
        back.setOnClickListener(v -> finish());
        s.addView(back, matchWrap());
    }

    private int rankColor(String rank) {
        if (Collectables.R_METH.equals(rank)) return COL_ACCENT;
        if (Collectables.R_LEGENDARY.equals(rank)) return COL_DANGER;
        if (Collectables.R_EPIC.equals(rank)) return COL_SECONDARY;
        return COL_MUTED;
    }
}
