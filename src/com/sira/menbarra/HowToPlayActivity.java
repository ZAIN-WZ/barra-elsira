package com.sira.menbarra;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.ui.BaseActivity;

public class HowToPlayActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "كيف نلعب؟");

        LinearLayout hero = heroCard();
        hero.addView(tv("🎭", 30, 0xFFFFFFFF, false));
        hero.addView(space(8));
        hero.addView(tv("الفكرة في سطر واحد", 20, 0xFFFFFFFF, true));
        hero.addView(space(4));
        hero.addView(label("كل اللاعبين يعرفون السيرة… إلا واحداً. عليكم اكتشافه، وعليه أن يتصرف كأنه يعرفها.", 14, 0xFFD8D3F7));
        s.addView(hero);
        s.addView(space(18));

        step(s, "١", "اختيار النوع", "اختاروا نوع السيرة، أو اتركوا التطبيق يغيّره عشوائياً كل جولة.", "📚");
        step(s, "٢", "توزيع الأدوار", "مرّر الجهاز على كل لاعب. الجميع يرى السيرة، وواحد فقط يرى أنه «برا السيرة».", "🕵️");
        step(s, "٣", "الأسئلة التبادلية", "كل لاعب يسأل اللاعب الذي بعده سؤالاً عن السيرة، والجميع يسمع الجواب. لا مؤقت ولا ترتيب جاهز… الدور يدور عليكم.", "💬");
        step(s, "٤", "التصويت السري", "بعد الأسئلة، صوّتوا سراً: من هو برا السيرة؟ كل من يصيب الهدف يحصل على ١٠٠ نقطة.", "🗳️");
        step(s, "٥", "الكشف", "تُعلن النتيجة: هل انكشف برا السيرة أم هرب؟", "🎭");
        step(s, "٦", "تخمين برا السيرة", "بعد الكشف، يُسأل برا السيرة عن السيرة الصحيحة. إن عرفها يحصل على ١٠٠ نقطة كحد أقصى.", "🎯");
        step(s, "٧", "الحكم", "بعد النتيجة، اختيار الحكم صار عشوائياً: تتبدّل الأحكام بسرعة ثم تثبت على واحد، وإذا كان صعباً أعد الاختيار.", "🎡");

        s.addView(space(6));
        LinearLayout rules = card();
        rules.addView(tv("قواعد سريعة", 17, COL_TEXT, true));
        rules.addView(space(8));
        rules.addView(bullet("الحد الأدنى ٣ لاعبين، ولا يوجد حد أقصى."));
        rules.addView(bullet("في وضع الأعضاء: ٣ قلوب لكل لاعب. الكشف الخاطئ يفقدكم قلوباً."));
        rules.addView(bullet("القدرات تُمنح بفرصة ٥٠٪ لمن يصوّت صحيحاً."));
        rules.addView(bullet("عقوبة −٥٠ نقطة اختيارية لكل من أعطى إجابة مضللة."));
        rules.addView(bullet("يمكن تغيير نوع السيرة قبل أي جولة جديدة."));
        s.addView(rules);
        s.addView(space(18));

        TextView start = primaryButton("فهمت… لنبدأ");
        start.setOnClickListener(v -> go(CategoriesActivity.class));
        s.addView(start, matchWrap());
        s.addView(space(10));
        TextView foot = label("نصيحة: لا تُظهر شاشة دورك لأحد!", 11, COL_MUTED);
        foot.setGravity(Gravity.CENTER);
        s.addView(foot, matchWrap());
    }

    private void step(LinearLayout parent, String num, String title, String desc, String emoji) {
        LinearLayout c = card();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        c.setLayoutParams(lp);
        LinearLayout r = row();
        TextView n = tv(num, 16, 0xFFFFFFFF, true);
        n.setGravity(Gravity.CENTER);
        n.setBackgroundResource(R.drawable.bg_avatar);
        n.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        r.addView(n);
        r.addView(hspace(10));
        LinearLayout t = column();
        t.addView(tv(title, 15, COL_TEXT, true));
        t.addView(space(3));
        t.addView(label(desc, 12, COL_MUTED));
        r.addView(t, weight());
        r.addView(tv(emoji, 22, 0xFFFFFFFF, false));
        c.addView(r);
        parent.addView(c);
    }

    private View bullet(String text) {
        LinearLayout r = row();
        r.setPadding(0, dp(3), 0, dp(3));
        TextView dot = tv("•", 18, COL_ACCENT, true);
        r.addView(dot);
        r.addView(hspace(8));
        TextView t = label(text, 12, COL_MUTED);
        r.addView(t, weight());
        return r;
    }
}
