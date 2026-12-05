package com.sira.menbarra;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.data.Player;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Prefs;
import com.sira.menbarra.util.Ui;

import java.util.List;

public class SetupActivity extends BaseActivity {
    private String category;
    private String mode = "pointsMode";
    private String hokmMode;
    private boolean penalty;
    private boolean changeCategory;
    private boolean collectables;

    private LinearLayout playersBox;
    private LinearLayout modeBox;
    private LinearLayout hokmBox;
    private TextView startBtn;
    private TextView countLabel;

    private final String[] modes = {"pointsMode", "memberMode"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        category = str(getIntent(), "category", "");
        hokmMode = Prefs.hokmMode(this);
        penalty = Prefs.penalty(this);
        changeCategory = Prefs.changeCategory(this);
        collectables = Prefs.collectables(this);

        LinearLayout s = screen(true);
        addTopBar(s, "إعداد اللعبة");

        LinearLayout catCard = cardAlt();
        LinearLayout cr = row();
        TextView ce = tv(category.isEmpty() ? "🎲" : "✨", 24, COL_ACCENT, false);
        ce.setGravity(Gravity.CENTER);
        ce.setBackgroundResource(R.drawable.bg_badge);
        ce.setLayoutParams(new LinearLayout.LayoutParams(dp(50), dp(50)));
        cr.addView(ce);
        cr.addView(hspace(12));
        LinearLayout cn = column();
        cn.addView(label("نوع السيرة", 12, COL_MUTED));
        cn.addView(tv(category.isEmpty() ? "عشوائي كل جولة" : category, 18, COL_TEXT, true));
        cr.addView(cn, weight());
        TextView ch = ghostButton("تغيير");
        ch.setOnClickListener(v -> chooseCategory());
        cr.addView(ch);
        catCard.addView(cr);
        s.addView(catCard);
        s.addView(space(18));

        s.addView(sectionHeader("اللاعبون", "بلا حد أقصى"));
        s.addView(space(8));
        LinearLayout addRow = row();
        EditText name = new EditText(this);
        name.setHint("اسم اللاعب");
        name.setTextColor(COL_TEXT);
        name.setHintTextColor(COL_MUTED);
        name.setTextSize(15);
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setBackgroundResource(R.drawable.bg_input);
        name.setPadding(dp(14), 0, dp(14), 0);
        name.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        name.setLayoutParams(nlp);
        addRow.addView(name);
        addRow.addView(hspace(8));
        TextView add = primaryButton("+");
        add.setTextSize(24);
        add.setPadding(0, 0, 0, 0);
        add.setLayoutParams(new LinearLayout.LayoutParams(dp(54), dp(52)));
        add.setOnClickListener(v -> {
            Ui.haptic(v);
            String val = name.getText().toString().trim();
            if (val.isEmpty()) { toast("اكتب اسم اللاعب أولاً"); return; }
            if (val.length() > 24) { toast("الاسم طويل جداً"); return; }
            if (db.playerByName(val) != null) { toast("هذا الاسم موجود بالفعل"); return; }
            db.addPlayer(val);
            name.setText("");
            renderPlayers();
            Ui.toast(this, "تمت إضافة " + val);
        });
        addRow.addView(add);
        s.addView(addRow);
        s.addView(space(10));

        countLabel = label("", 12, COL_MUTED);
        s.addView(countLabel);
        s.addView(space(6));
        playersBox = column();
        s.addView(playersBox);
        s.addView(space(20));

        s.addView(sectionHeader("وضع اللعب", "اختر أسلوبك"));
        s.addView(space(8));
        modeBox = column();
        s.addView(modeBox);
        s.addView(space(20));

        s.addView(sectionHeader("الأحكام", "بعد كل جولة"));
        s.addView(space(8));
        hokmBox = column();
        s.addView(hokmBox);
        s.addView(space(18));

        LinearLayout options = card();
        options.addView(toggleRow("معاقبة الإجابة المضللة", "خصم ٥٠ نقطة يدوياً من أي لاعب بعد الجولة", penalty, v -> { penalty = v; Prefs.setPenalty(this, v); }));
        options.addView(divider());
        options.addView(toggleRow("تفعيل القدرات والجوائز", "فرصة للحصول على أداة عند التخمين الصحيح (وقد يربح أكثر من لاعب)", collectables, v -> { collectables = v; Prefs.setCollectables(this, v); }));
        s.addView(options);
        s.addView(space(20));

        startBtn = primaryButton("ابدأ الجولة الأولى");
        startBtn.setTextSize(17);
        startBtn.setOnClickListener(v -> startGame());
        s.addView(startBtn, matchWrap());
        s.addView(space(8));
        TextView hint = label("٣ لاعبين على الأقل • الجهاز ينتقل بينكم", 11, COL_MUTED);
        hint.setGravity(Gravity.CENTER);
        s.addView(hint, matchWrap());

        renderPlayers();
        renderModes();
        renderHokm();
    }

    private void chooseCategory() {
        List<com.sira.menbarra.data.Category> cats = db.categories();
        String[] names = new String[cats.size() + 1];
        names[0] = "عشوائي كل جولة";
        for (int i = 0; i < cats.size(); i++) names[i + 1] = cats.get(i).name;
        new android.app.AlertDialog.Builder(this)
                .setTitle("نوع السيرة")
                .setItems(names, (d, w) -> {
                    category = w == 0 ? "" : names[w];
                    d.dismiss();
                    recreate();
                }).show();
    }

    private void renderPlayers() {
        playersBox.removeAllViews();
        List<Player> ps = db.players();
        countLabel.setText(ps.size() + " لاعباً مضافاً");
        if (ps.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.addView(tv("👥", 28, COL_MUTED, false));
            empty.addView(space(6));
            TextView t = label("أضف أول لاعب من الحقل بالأعلى", 13, COL_MUTED);
            t.setGravity(Gravity.CENTER);
            empty.addView(t);
            playersBox.addView(empty);
            return;
        }
        for (Player p : ps) {
            LinearLayout r = row();
            r.setBackgroundResource(R.drawable.bg_card_alt);
            r.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(8);
            r.setLayoutParams(rlp);
            TextView av = tv(initial(p.name), 15, Color.WHITE, true);
            av.setGravity(Gravity.CENTER);
            av.setBackgroundResource(R.drawable.bg_avatar);
            av.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            r.addView(av);
            r.addView(hspace(10));
            LinearLayout n = column();
            n.addView(tv(p.name, 15, COL_TEXT, true));
            n.addView(label(p.points + " نقطة", 11, COL_MUTED));
            r.addView(n, weight());
            TextView del = tv("✕", 16, COL_DANGER, true);
            del.setGravity(Gravity.CENTER);
            del.setBackgroundResource(R.drawable.bg_button_ghost);
            del.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
            del.setClickable(true);
            del.setFocusable(true);
            del.setOnClickListener(v -> {
                Ui.haptic(v);
                new android.app.AlertDialog.Builder(this)
                        .setTitle("حذف اللاعب")
                        .setMessage("هل تريد حذف " + p.name + " من القائمة؟ ستبقى نقاطه محفوظة عند إعادة إضافته.")
                        .setPositiveButton("حذف", (d, w) -> { db.deletePlayer(p.id); renderPlayers(); })
                        .setNegativeButton("إلغاء", null).show();
            });
            r.addView(del);
            playersBox.addView(r);
        }
    }

    private String initial(String name) {
        if (name == null || name.isEmpty()) return "؟";
        return name.substring(0, 1);
    }

    private void renderModes() {
        modeBox.removeAllViews();
        for (String m : modes) {
            boolean selected = m.equals(mode);
            LinearLayout card = selected ? heroCard() : card();
            card.setClickable(true);
            card.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            card.setLayoutParams(lp);

            LinearLayout r = row();
            TextView e = tv(emojiMode(m), 22, 0xFFFFFFFF, false);
            e.setGravity(Gravity.CENTER);
            e.setBackgroundResource(R.drawable.bg_badge);
            e.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
            r.addView(e);
            r.addView(hspace(12));
            LinearLayout text = column();
            text.addView(tv(nameMode(m), 16, COL_TEXT, true));
            text.addView(space(2));
            text.addView(label(descMode(m), 12, selected ? 0xFFD8D3F7 : COL_MUTED));
            r.addView(text, weight());
            TextView check = tv(selected ? "✓" : "", 15, Color.WHITE, true);
            check.setGravity(Gravity.CENTER);
            if (selected) check.setBackgroundResource(R.drawable.bg_avatar);
            else {
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                g.setColor(0x00000000);
                g.setStroke(dp(2), 0xFF33406A);
                check.setBackground(g);
            }
            check.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
            r.addView(check);
            card.addView(r);
            card.setOnClickListener(v -> {
                Ui.haptic(v);
                mode = m;
                renderModes();
            });
            modeBox.addView(card);
        }
    }

    private void renderHokm() {
        hokmBox.removeAllViews();
        String[] keys = {"wheel", "manual", "off"};
        String[] labels = {"🎲 حكم عشوائي", "📝 من اللاعبين", "🚫 بدون أحكام"};
        String[] descs = {"تتبدّل الأحكام عشوائياً ثم تثبت على حكم، ويمكن إعادة الاختيار", "اختر حكماً من القائمة أو اكتبه بنفسك", "جولات بلا أحكام"};
        for (int i = 0; i < keys.length; i++) {
            String k = keys[i];
            boolean sel = k.equals(hokmMode);
            LinearLayout card = sel ? heroCard() : card();
            card.setClickable(true);
            card.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            card.setLayoutParams(lp);
            TextView t = tv(labels[i], 15, COL_TEXT, true);
            card.addView(t);
            card.addView(space(2));
            card.addView(label(descs[i], 12, sel ? 0xFFD8D3F7 : COL_MUTED));
            card.setOnClickListener(v -> {
                Ui.haptic(v);
                hokmMode = k;
                Prefs.setHokmMode(this, k);
                renderHokm();
            });
            hokmBox.addView(card);
        }
    }

    private interface ToggleCb { void on(boolean v); }

    private View toggleRow(String title, String desc, boolean initial, ToggleCb cb) {
        LinearLayout r = row();
        r.setPadding(0, dp(4), 0, dp(4));
        LinearLayout t = column();
        t.addView(tv(title, 14, COL_TEXT, true));
        t.addView(space(2));
        t.addView(label(desc, 11, COL_MUTED));
        r.addView(t, weight());
        r.addView(hspace(10));
        final boolean[] val = {initial};
        TextView pill = tv(initial ? "مفعّل" : "متوقف", 11, initial ? Color.WHITE : COL_MUTED, true);
        pill.setGravity(Gravity.CENTER);
        pill.setBackgroundResource(initial ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        pill.setPadding(dp(12), dp(7), dp(12), dp(7));
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setOnClickListener(v -> {
            Ui.haptic(v);
            val[0] = !val[0];
            pill.setText(val[0] ? "مفعّل" : "متوقف");
            pill.setBackgroundResource(val[0] ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            pill.setTextColor(val[0] ? Color.WHITE : COL_MUTED);
            cb.on(val[0]);
        });
        r.addView(pill);
        return r;
    }

    private String emojiMode(String m) {
        if ("memberMode".equals(m)) return "❤️";
        return "🏆";
    }

    private String nameMode(String m) {
        if ("memberMode".equals(m)) return "وضع الأعضاء";
        return "وضع النقاط";
    }

    private String descMode(String m) {
        if ("memberMode".equals(m)) return "٣ قلوب لكل لاعب، آخر من يبقى يفوز";
        return "بلا نهاية… اجمع النقاط وتصدّر";
    }

    private void startGame() {
        if (db.players().size() < 3) {
            toast("تحتاج ٣ لاعبين على الأقل");
            return;
        }
        Intent i = new Intent(this, GameActivity.class);
        i.putExtra("category", category);
        i.putExtra("mode", mode);
        i.putExtra("hokmMode", hokmMode);
        i.putExtra("penalty", penalty);
        i.putExtra("changeCategory", changeCategory);
        i.putExtra("collectables", collectables);
        startActivity(i);
    }
}
