package com.sira.menbarra;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.data.Category;
import com.sira.menbarra.data.Sira;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

import java.util.List;

public class SirasActivity extends BaseActivity {
    private String category;
    private LinearLayout listBox;
    private String query = "";
    private boolean firstResume = true;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        category = str(getIntent(), "category", "");
        if (category.isEmpty()) buildCategories();
        else buildSiras();
    }

    @Override protected void onResume() {
        super.onResume();
        if (firstResume) { firstResume = false; return; }
        recreate();
    }

    // ================= categories =================
    private void buildCategories() {
        LinearLayout s = screen(true);
        addTopBar(s, "السير والكلمات");
        s.addView(label("اختر نوعاً لإدارة كلماته وسيره، أو أضف نوعاً جديداً بالكامل.", 13, COL_MUTED));
        s.addView(space(14));

        List<Category> cats = db.categories();
        int total = 0;
        for (Category c : cats) total += db.countSiras(c.name);
        LinearLayout stats = row();
        stats.addView(statPill(String.valueOf(total), "كلمة/سيرة"), weight());
        stats.addView(hspace(10));
        stats.addView(statPill(String.valueOf(cats.size()), "نوع"), weight());
        s.addView(stats);
        s.addView(space(16));

        for (Category c : cats) {
            LinearLayout card = cardAlt();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            card.setLayoutParams(lp);
            LinearLayout r = row();
            TextView e = tv(empty(c.emoji) ? "✨" : c.emoji, 22, parseColor(c.color, COL_PRIMARY), false);
            e.setGravity(Gravity.CENTER);
            e.setBackgroundResource(R.drawable.bg_badge);
            e.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
            r.addView(e);
            r.addView(hspace(12));
            LinearLayout t = column();
            t.addView(tv(c.name, 15, COL_TEXT, true));
            t.addView(label(db.countSiras(c.name) + " عنصراً", 11, COL_MUTED));
            r.addView(t, weight());
            TextView delCat = tv("🗑️", 15, COL_DANGER, false);
            delCat.setPadding(dp(8), dp(6), dp(8), dp(6));
            delCat.setClickable(true);
            delCat.setFocusable(true);
            delCat.setOnClickListener(v -> { Ui.haptic(v); confirmDeleteCategory(c); });
            r.addView(delCat);
            TextView editCat = tv("✏️", 15, COL_MUTED, false);
            editCat.setPadding(dp(10), dp(6), dp(10), dp(6));
            editCat.setClickable(true);
            editCat.setFocusable(true);
            editCat.setOnClickListener(v -> { Ui.haptic(v); editCategoryDialog(c); });
            r.addView(editCat);
            r.addView(tv("›", 24, COL_MUTED, false));
            card.addView(r);
            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(v -> {
                Ui.haptic(v);
                Intent i = new Intent(this, SirasActivity.class);
                i.putExtra("category", c.name);
                startActivity(i);
            });
            s.addView(card);
        }
        s.addView(space(8));
        TextView addAi = primaryButton("✨ صنف سير جديد بالذكاء الاصطناعي");
        addAi.setOnClickListener(v -> { Ui.haptic(v); go(AiCategoryActivity.class); });
        s.addView(addAi, matchWrap());
        s.addView(space(8));
        TextView addCat = ghostButton("+ إضافة نوع سيرة يدوياً");
        addCat.setOnClickListener(v -> addCategoryDialog());
        s.addView(addCat, matchWrap());
    }

    private void confirmDeleteCategory(Category c) {
        int n = db.countSiras(c.name);
        new AlertDialog.Builder(this)
                .setTitle("حذف النوع «" + c.name + "»")
                .setMessage("سيتم حذف النوع نفسه مع كل السير التابعة له (" + n + " عنصراً) نهائياً. لا يمكن التراجع.\n\nهل تريد المتابعة؟")
                .setPositiveButton("حذف الكل", (d, w) -> {
                    db.deleteCategory(c.name);
                    Ui.toast(this, "تم حذف النوع مع " + n + " عنصراً");
                    recreate();
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private void addCategoryDialog() {
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), 0);
        EditText name = new EditText(this);
        name.setHint("اسم النوع");
        name.setTextColor(COL_TEXT);
        name.setHintTextColor(COL_MUTED);
        name.setBackgroundResource(R.drawable.bg_input);
        name.setPadding(dp(12), dp(8), dp(12), dp(8));
        name.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(name);
        box.addView(space(8));
        EditText emoji = new EditText(this);
        emoji.setHint("رمز تعبيري (اختياري) ✨");
        emoji.setTextColor(COL_TEXT);
        emoji.setHintTextColor(COL_MUTED);
        emoji.setBackgroundResource(R.drawable.bg_input);
        emoji.setPadding(dp(12), dp(8), dp(12), dp(8));
        emoji.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(emoji);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("نوع سيرة جديد")
                .setView(box)
                .setPositiveButton("إضافة", null)
                .setNegativeButton("إلغاء", null).create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { toast("اكتب اسم النوع"); return; }
            String em = emoji.getText().toString().trim();
            if (em.isEmpty()) em = "✨";
            if (db.category(n) != null) { toast("هذا النوع موجود"); return; }
            db.upsertCategory(new Category(n, "نوع مخصص", em, "#7C5CFF"));
            d.dismiss();
            recreate();
        }));
        d.show();
    }

    private void editCategoryDialog(Category c) {
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), 0);

        EditText name = new EditText(this);
        name.setHint("اسم الصنف");
        name.setText(c.name);
        name.setTextColor(COL_TEXT);
        name.setHintTextColor(COL_MUTED);
        name.setBackgroundResource(R.drawable.bg_input);
        name.setPadding(dp(12), dp(8), dp(12), dp(8));
        name.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(name);
        box.addView(space(8));

        EditText emoji = new EditText(this);
        emoji.setHint("الأيقونة ✨");
        emoji.setText(c.emoji);
        emoji.setTextColor(COL_TEXT);
        emoji.setHintTextColor(COL_MUTED);
        emoji.setBackgroundResource(R.drawable.bg_input);
        emoji.setPadding(dp(12), dp(8), dp(12), dp(8));
        emoji.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(emoji);

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("تعديل الصنف")
                .setView(box)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null).create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            String em = emoji.getText().toString().trim();
            if (n.isEmpty()) { toast("اكتب اسم الصنف"); return; }
            if (em.isEmpty()) em = "✨";
            if (!n.equals(c.name) && db.category(n) != null) { toast("يوجد صنف بنفس الاسم"); return; }
            db.updateCategory(c.name, n, c.description, em, c.color);
            d.dismiss();
            Ui.toast(this, "تم تعديل الصنف");
            recreate();
        }));
        d.show();
    }

    // ================= siras =================
    private void buildSiras() {
        LinearLayout s = screen(true);
        addTopBar(s, category);

        Category cat = db.category(category);
        if (cat != null && !empty(cat.description)) {
            s.addView(label(cat.description, 12, COL_MUTED));
            s.addView(space(10));
        }

        LinearLayout quick = card();
        quick.addView(tv("+ إضافة كلمة سريعة", 14, COL_TEXT, true));
        quick.addView(space(6));
        LinearLayout addRow = row();
        EditText input = new EditText(this);
        input.setHint("اكتب كلمة واحدة بسيطة…");
        input.setTextColor(COL_TEXT);
        input.setHintTextColor(COL_MUTED);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(dp(12), 0, dp(12), 0);
        input.setSingleLine(true);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, dp(50), 1f);
        input.setLayoutParams(ilp);
        addRow.addView(input);
        addRow.addView(hspace(8));
        TextView add = primaryButton("إضافة");
        add.setPadding(dp(14), 0, dp(14), 0);
        add.setOnClickListener(v -> {
            String val = input.getText().toString().trim();
            if (val.isEmpty()) { toast("اكتب الكلمة أولاً"); return; }
            db.addSira(new Sira(val, "", category, "", "[]", true));
            input.setText("");
            toast("تمت الإضافة");
            renderSiras();
        });
        addRow.addView(add);
        quick.addView(addRow);
        s.addView(quick);
        s.addView(space(12));

        EditText search = new EditText(this);
        search.setHint("🔍 بحث في " + category);
        search.setTextColor(COL_TEXT);
        search.setHintTextColor(COL_MUTED);
        search.setBackgroundResource(R.drawable.bg_input);
        search.setPadding(dp(14), 0, dp(14), 0);
        search.setSingleLine(true);
        search.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        search.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { query = e.toString().trim(); renderSiras(); }
        });
        s.addView(search);
        s.addView(space(8));

        listBox = column();
        s.addView(listBox);
        renderSiras();
    }

    private void renderSiras() {
        if (listBox == null) return;
        listBox.removeAllViews();
        List<Sira> all = db.siras(category);
        int shown = 0;
        for (Sira sira : all) {
            if (!query.isEmpty() && !sira.title.contains(query) && !(sira.body != null && sira.body.contains(query))) continue;
            shown++;
            LinearLayout c = card();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            c.setLayoutParams(lp);
            LinearLayout top = row();
            LinearLayout t = column();
            t.addView(tv(sira.title, 15, COL_TEXT, true));
            if (sira.body != null && !sira.body.trim().isEmpty()) {
                TextView preview = label(sira.body.replace("\n", " "), 11, COL_MUTED);
                preview.setMaxLines(2);
                preview.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.addView(space(2));
                t.addView(preview);
            }
            top.addView(t, weight());
            if (sira.custom) {
                TextView cu = tv("مخصص", 9, COL_ACCENT, false);
                cu.setBackgroundResource(R.drawable.bg_badge);
                cu.setPadding(dp(8), dp(3), dp(8), dp(3));
                top.addView(cu);
                top.addView(hspace(6));
            }
            TextView edit = tv("✏️", 15, COL_MUTED, false);
            edit.setPadding(dp(8), 0, dp(8), 0);
            edit.setClickable(true);
            edit.setOnClickListener(v -> {
                Ui.haptic(v);
                Intent i = new Intent(this, SiraEditActivity.class);
                i.putExtra("id", sira.id);
                i.putExtra("category", category);
                startActivity(i);
            });
            top.addView(edit);
            TextView del = tv("🗑️", 14, COL_DANGER, false);
            del.setPadding(dp(4), 0, 0, 0);
            del.setClickable(true);
            del.setOnClickListener(v -> {
                Ui.haptic(v);
                new AlertDialog.Builder(this)
                        .setTitle("حذف السيرة")
                        .setMessage("حذف «" + sira.title + "» نهائياً؟")
                        .setPositiveButton("حذف", (d, w) -> {
                            db.deleteSira(sira.id);
                            renderSiras();
                        })
                        .setNegativeButton("إلغاء", null).show();
            });
            top.addView(del);
            c.addView(top);
            c.setClickable(true);
            c.setOnClickListener(v -> {
                Ui.haptic(v);
                Intent i = new Intent(this, SiraEditActivity.class);
                i.putExtra("id", sira.id);
                i.putExtra("category", category);
                startActivity(i);
            });
            listBox.addView(c);
        }
        TextView count = label(shown + " من " + all.size(), 11, COL_MUTED);
        count.setGravity(Gravity.CENTER);
        count.setPadding(0, dp(8), 0, dp(4));
        listBox.addView(count);
    }
}
