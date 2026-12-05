package com.sira.menbarra;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.sira.menbarra.data.Hokm;
import com.sira.menbarra.data.Prompts;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HokmActivity extends BaseActivity {
    private static final String[] MOODS = {"عادية", "مضحكة", "تحدي", "محرجة", "جماعية"};
    private String filter = "";
    private String aiMood = "مضحكة";
    private static final String[] AI_TOPICS = {"متنوع", "عام", "عائلة وأقارب", "أصدقاء وشلة",
            "عمل ودراسة", "مواقف محرجة", "تمثيل وتقليد", "طعام وشرب", "سفر وطرقات",
            "رياضة", "تكنولوجيا وسوشال ميديا", "أسئلة شخصية", "تحديات حركية"};
    private LinearLayout listBox;
    private LinearLayout moodChips;
    private TextView countLabel;
    private final List<TextView> aiMoodChips = new ArrayList<>();
    private final List<TextView> aiCountChips = new ArrayList<>();
    private String aiTopic = "متنوع";
    private int aiCount = 10;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "إدارة الأحكام");

        LinearLayout intro = row();
        countLabel = label("", 12, COL_MUTED);
        intro.addView(countLabel, weight());
        TextView addBtn = primaryButton("+ حكم");
        addBtn.setOnClickListener(v -> editDialog(null));
        intro.addView(addBtn);
        s.addView(intro);
        s.addView(space(12));

        LinearLayout ai = heroCard();
        ai.addView(tv("✨ أحكام بالذكاء الاصطناعي", 16, 0xFFFFFFFF, true));
        ai.addView(space(4));
        ai.addView(label("اختر الفئة والموضوع وعدد الأحكام، انسخ البرومبت إلى أي تطبيق ذكاء اصطناعي، ثم الصق الرد هنا.", 12, 0xFFD8D3F7));
        ai.addView(space(12));

        ai.addView(label("الفئة", 11, 0xFFD8D3F7));
        ai.addView(space(4));
        LinearLayout mrow = row();
        for (String m : new String[]{"مضحكة", "تحدي", "محرجة", "جماعية"}) {
            TextView c = chip(m, m.equals(aiMood));
            aiMoodChips.add(c);
            c.setOnClickListener(v -> { Ui.haptic(v); aiMood = m; refreshAiMood(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(3); lp.rightMargin = dp(3);
            c.setLayoutParams(lp);
            mrow.addView(c);
        }
        ai.addView(mrow);
        ai.addView(space(10));

        ai.addView(label("الموضوع", 11, 0xFFD8D3F7));
        ai.addView(space(4));
        Spinner topic = new Spinner(this);
        ArrayAdapter<String> tAd = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, AI_TOPICS);
        topic.setAdapter(tAd);
        for (int i = 0; i < AI_TOPICS.length; i++) if (AI_TOPICS[i].equals(aiTopic)) topic.setSelection(i);
        topic.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                aiTopic = AI_TOPICS[position];
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        ai.addView(topic);
        ai.addView(space(10));

        ai.addView(label("عدد الأحكام", 11, 0xFFD8D3F7));
        ai.addView(space(4));
        LinearLayout crow = row();
        for (int n : new int[]{5, 10, 15, 20, 30}) {
            TextView c = chip(String.valueOf(n), n == aiCount);
            aiCountChips.add(c);
            c.setOnClickListener(v -> { Ui.haptic(v); aiCount = n; refreshAiMood(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(3); lp.rightMargin = dp(3);
            c.setLayoutParams(lp);
            crow.addView(c);
        }
        TextView customCount = chip("✏️", false);
        customCount.setOnClickListener(v -> { Ui.haptic(v); promptCount(); });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = dp(6);
        customCount.setLayoutParams(clp);
        crow.addView(customCount);
        ai.addView(crow);
        ai.addView(space(12));

        LinearLayout btns = row();
        TextView copy = primaryButton("📋 انسخ البرومبت");
        copy.setOnClickListener(v -> copy(Prompts.hokmPrompt(aiMood, aiTopic, aiCount),
                "تم نسخ برومبت " + aiCount + " حكماً • " + aiTopic));
        btns.addView(copy, weight());
        btns.addView(hspace(8));
        TextView paste = secondaryButton("📥 الصق الرد");
        paste.setOnClickListener(v -> pasteAi());
        btns.addView(paste, weight());
        ai.addView(btns);
        s.addView(ai);
        s.addView(space(18));

        s.addView(sectionHeader("كل الأحكام", "اضغط للتعديل"));
        s.addView(space(8));
        moodChips = row();
        s.addView(moodChips);
        s.addView(space(10));
        listBox = column();
        s.addView(listBox);
        renderChips();
        render();
    }

    private void promptCount() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(aiCount));
        input.setSelectAllOnFocus(true);
        input.setGravity(Gravity.CENTER);
        input.setTextColor(COL_TEXT);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        new AlertDialog.Builder(this)
                .setTitle("عدد الأحكام (3 - 40)")
                .setView(input)
                .setPositiveButton("تم", (d, w) -> {
                    try {
                        int n = Integer.parseInt(input.getText().toString().trim());
                        aiCount = Math.max(3, Math.min(40, n));
                    } catch (Exception e) {
                        toast("أدخل رقماً صحيحاً");
                        return;
                    }
                    refreshAiMood();
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private void refreshAiMood() {
        for (TextView c : aiMoodChips) {
            boolean sel = c.getText().toString().equals(aiMood);
            c.setBackgroundResource(sel ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        }
        for (TextView c : aiCountChips) {
            boolean sel = c.getText().toString().equals(String.valueOf(aiCount));
            c.setBackgroundResource(sel ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        }
    }

    private void renderChips() {
        moodChips.removeAllViews();
        List<String> moods = new ArrayList<>();
        moods.add("");
        for (String m : MOODS) moods.add(m);
        for (String m : moods) {
            String label = m.isEmpty() ? "الكل" : m;
            TextView c = chip(label, filter.equals(m));
            c.setOnClickListener(v -> { Ui.haptic(v); filter = m; renderChips(); render(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(4); lp.rightMargin = dp(4);
            c.setLayoutParams(lp);
            moodChips.addView(c);
        }
    }

    private void render() {
        listBox.removeAllViews();
        List<Hokm> all = db.hokm(filter.isEmpty() ? null : filter);
        countLabel.setText(all.size() + " حكماً" + (filter.isEmpty() ? " في المكتبة" : " في «" + filter + "»"));
        if (all.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(28), dp(16), dp(28));
            empty.addView(tv("⚖️", 32, COL_MUTED, false));
            empty.addView(space(6));
            TextView t = label("لا توجد أحكام في هذه الفئة", 13, COL_MUTED);
            t.setGravity(Gravity.CENTER);
            empty.addView(t);
            listBox.addView(empty);
            return;
        }
        for (Hokm h : all) {
            LinearLayout c = cardAlt();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            c.setLayoutParams(lp);
            LinearLayout top = row();
            TextView mood = tv(h.mood, 10, Color.WHITE, true);
            mood.setBackgroundResource(R.drawable.bg_badge);
            mood.setPadding(dp(10), dp(4), dp(10), dp(4));
            top.addView(mood);
            if (h.custom) {
                top.addView(hspace(6));
                TextView cu = tv("مخصص", 10, COL_ACCENT, false);
                top.addView(cu);
            }
            top.addView(new View(this), weight());
            TextView edit = tv("✏️", 16, COL_MUTED, false);
            edit.setPadding(dp(8), 0, dp(8), 0);
            edit.setClickable(true);
            edit.setOnClickListener(v -> { Ui.haptic(v); editDialog(h); });
            top.addView(edit);
            TextView del = tv("🗑️", 15, COL_DANGER, false);
            del.setPadding(dp(8), 0, dp(4), 0);
            del.setClickable(true);
            del.setOnClickListener(v -> confirmDelete(h));
            top.addView(del);
            c.addView(top);
            c.addView(space(6));
            c.addView(tv(h.text, 14, COL_TEXT, false));
            listBox.addView(c);
        }
    }

    private void editDialog(Hokm existing) {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), 0);

        EditText text = new EditText(this);
        text.setHint("نص الحكم… مثال: قلد صوت المذيع لمدة ١٠ ثوانٍ");
        text.setTextColor(COL_TEXT);
        text.setHintTextColor(COL_MUTED);
        text.setTextSize(15);
        text.setBackgroundResource(R.drawable.bg_input);
        text.setPadding(dp(12), dp(10), dp(12), dp(10));
        text.setMinLines(2);
        text.setGravity(Gravity.TOP | Gravity.START);
        text.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (existing != null) text.setText(existing.text);
        box.addView(text);
        box.addView(space(10));

        TextView moodLabel = label("الفئة", 12, COL_MUTED);
        box.addView(moodLabel);
        box.addView(space(4));
        Spinner mood = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, MOODS);
        mood.setAdapter(ad);
        if (existing != null) {
            for (int i = 0; i < MOODS.length; i++) if (MOODS[i].equals(existing.mood)) mood.setSelection(i);
        }
        box.addView(mood);
        sc.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "إضافة حكم" : "تعديل الحكم")
                .setView(sc)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String val = text.getText().toString().trim();
            if (val.isEmpty()) { toast("اكتب نص الحكم"); return; }
            String m = MOODS[mood.getSelectedItemPosition()];
            if (existing == null) db.addHokm(new Hokm(val, m, true));
            else { existing.text = val; existing.mood = m; db.updateHokm(existing); }
            d.dismiss();
            render();
            Ui.toast(this, "تم الحفظ");
        }));
        d.show();
    }

    private void confirmDelete(Hokm h) {
        new AlertDialog.Builder(this)
                .setTitle("حذف الحكم")
                .setMessage(h.text)
                .setPositiveButton("حذف", (d, w) -> { db.deleteHokm(h.id); render(); })
                .setNegativeButton("إلغاء", null).show();
    }

    private void copy(String text, String toast) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("برا السيرة", text));
        Ui.toast(this, toast);
    }

    private void pasteAi() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (!cm.hasPrimaryClip() || cm.getPrimaryClip() == null || cm.getPrimaryClip().getItemCount() == 0) {
            toast("الحافظة فارغة");
            return;
        }
        String raw = cm.getPrimaryClip().getItemAt(0).coerceToText(this).toString();
        if (raw.trim().isEmpty()) { toast("الحافظة فارغة"); return; }
        int added = 0;
        try {
            String json = raw;
            int a = raw.indexOf('{'), z = raw.lastIndexOf('}');
            if (a >= 0 && z > a) json = raw.substring(a, z + 1);
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("ahkam");
            if (arr == null) arr = root.optJSONArray("hokm");
            if (arr == null) arr = root.optJSONArray("items");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    Object o = arr.get(i);
                    String t;
                    String m = aiMood;
                    if (o instanceof JSONObject) {
                        JSONObject jo = (JSONObject) o;
                        t = jo.optString("text", jo.optString("hokm", ""));
                        m = jo.optString("mood", aiMood);
                    } else t = String.valueOf(o);
                    if (!t.trim().isEmpty()) { db.addHokm(new Hokm(t.trim(), m, true)); added++; }
                }
            }
        } catch (Exception e) {
            // plain text fallback: one hokm per line
            for (String line : raw.split("\\r?\\n")) {
                String t = line.replaceAll("^[\\s\\-\\*\\d\\.\\)]+", "").trim();
                if (t.length() >= 4) { db.addHokm(new Hokm(t, aiMood, true)); added++; }
            }
        }
        if (added > 0) {
            render();
            Ui.toast(this, "تمت إضافة " + added + " حكماً");
        } else {
            toast("لم أجد أحكاماً صالحة في النص");
        }
    }
}
