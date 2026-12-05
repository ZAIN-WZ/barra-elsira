package com.sira.menbarra;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.data.Category;
import com.sira.menbarra.data.Sira;
import com.sira.menbarra.ui.BaseActivity;

import java.util.ArrayList;
import java.util.List;

public class SiraEditActivity extends BaseActivity {
    private Sira editing;
    private String category;

    private EditText titleField, bodyField, keywordsField;
    private TextView categoryValue;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int id = integer(getIntent(), "id", 0);
        category = str(getIntent(), "category", "");
        if (id > 0) editing = db.sira(id);
        if (editing != null) category = editing.category;
        if (category == null || category.isEmpty()) {
            List<Category> cats = db.categories();
            category = cats.isEmpty() ? "عام" : cats.get(0).name;
        }

        LinearLayout s = screen(true);
        addTopBar(s, editing == null ? "إضافة سيرة يدوياً" : "تعديل السيرة");

        LinearLayout hint = cardAlt();
        hint.addView(tv("✍️ إضافة يدوية", 15, COL_TEXT, true));
        hint.addView(space(4));
        hint.addView(label("اكتب كلمة واحدة بسيطة يعرفها الجميع، ويمكنك إضافة نص وكلمات مفتاحية اختيارية تساعد اللاعبين على الوصف دون كشف السيرة.", 12, COL_MUTED));
        s.addView(hint);
        s.addView(space(16));

        titleField = input("الكلمة (يفضل كلمة واحدة بسيطة)", false);
        titleField.setText(editing == null ? "" : editing.title);
        s.addView(labeled("العنوان", titleField));
        s.addView(space(10));

        bodyField = input("نص السيرة… اختياري", true);
        bodyField.setMinLines(4);
        bodyField.setGravity(Gravity.TOP | Gravity.START);
        if (editing != null) bodyField.setText(editing.body == null ? "" : editing.body);
        s.addView(labeled("النص (اختياري)", bodyField));
        s.addView(space(10));

        keywordsField = input("كلمات مفتاحية مفصولة بفاصلة", false);
        if (editing != null) {
            StringBuilder sb = new StringBuilder();
            for (String k : editing.keywordList()) {
                if (sb.length() > 0) sb.append("، ");
                sb.append(k);
            }
            keywordsField.setText(sb.toString());
        }
        s.addView(labeled("كلمات مفتاحية (اختياري)", keywordsField));
        s.addView(space(10));

        LinearLayout catRow = cardAlt();
        LinearLayout cr = row();
        LinearLayout ct = column();
        ct.addView(label("نوع السيرة", 11, COL_MUTED));
        categoryValue = tv(category, 15, COL_TEXT, true);
        ct.addView(categoryValue);
        cr.addView(ct, weight());
        TextView change = ghostButton("تغيير");
        change.setOnClickListener(v -> chooseCategory());
        cr.addView(change);
        catRow.addView(cr);
        s.addView(catRow);
        s.addView(space(18));

        TextView save = primaryButton(editing == null ? "حفظ السيرة" : "حفظ التعديلات");
        save.setOnClickListener(v -> save());
        s.addView(save, matchWrap());

        if (editing != null) {
            s.addView(space(10));
            TextView del = ghostButton("🗑️ حذف هذه السيرة نهائياً");
            del.setTextColor(COL_DANGER);
            del.setOnClickListener(v -> confirmDelete());
            s.addView(del, matchWrap());
        }
    }

    private EditText input(String hint, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(COL_TEXT);
        e.setHintTextColor(COL_MUTED);
        e.setTextSize(15);
        e.setBackgroundResource(R.drawable.bg_input);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        e.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        if (!multiline) e.setSingleLine(true);
        return e;
    }

    private View labeled(String label, EditText field) {
        LinearLayout l = column();
        l.addView(label(label, 12, COL_MUTED));
        l.addView(space(5));
        l.addView(field, matchWrap());
        return l;
    }

    private void chooseCategory() {
        List<Category> cats = db.categories();
        String[] names = new String[cats.size()];
        for (int i = 0; i < cats.size(); i++) names[i] = cats.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("نوع السيرة")
                .setItems(names, (d, w) -> {
                    category = names[w];
                    categoryValue.setText(category);
                }).show();
    }

    private void save() {
        String t = titleField.getText().toString().trim();
        if (t.isEmpty()) { toast("عنوان السيرة مطلوب"); return; }
        String body = bodyField.getText().toString().trim();
        String[] kws = keywordsField.getText().toString().split("[,،\\n]");
        List<String> list = new ArrayList<>();
        for (String k : kws) if (!k.trim().isEmpty()) list.add(k.trim());
        if (editing == null) {
            Sira s = new Sira(t, body, category, "", "[]", true);
            s.setKeywordList(list);
            db.addSira(s);
            toast("تمت إضافة السيرة");
        } else {
            editing.title = t;
            editing.body = body;
            editing.category = category;
            editing.custom = true;
            editing.setKeywordList(list);
            db.updateSira(editing);
            toast("تم حفظ التعديلات");
        }
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("حذف السيرة")
                .setMessage("سيتم حذف السيرة نهائياً.")
                .setPositiveButton("حذف", (d, w) -> {
                    db.deleteSira(editing.id);
                    finish();
                })
                .setNegativeButton("إلغاء", null).show();
    }
}
