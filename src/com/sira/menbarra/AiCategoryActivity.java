package com.sira.menbarra;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
import android.widget.ScrollView;
import android.widget.TextView;

import com.sira.menbarra.data.Category;
import com.sira.menbarra.data.Prompts;
import com.sira.menbarra.data.Sira;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Creates a brand-new sira category from one-sira-per-line AI output.
 * The user copies the long English prompt to any AI app, then pastes the
 * result here. Every non-empty line becomes a sira in the new category.
 */
public class AiCategoryActivity extends BaseActivity {
    private EditText nameField;
    private EditText countField;
    private EditText pasteField;
    private TextView promptPreview;
    private TextView parsedInfo;
    private LinearLayout linesPreview;
    private TextView saveButton;

    private final List<String> parsedLines = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout s = screen(true);
        addTopBar(s, "صنف سير جديد بالذكاء الاصطناعي");

        LinearLayout hero = heroCard();
        hero.addView(tv("✨ ولّد صنف سير كامل بضغطة", 19, 0xFFFFFFFF, true));
        hero.addView(space(6));
        hero.addView(label("اكتب اسم الصنف وعدد السير، انسخ البرومبت الطويل إلى أي تطبيق ذكاء اصطناعي، ثم الصق الجواب هنا. المطلوب كلمة واحدة بسيطة وسهلة يعرفها كل الناس. كل سطر سيصبح سيرة مستقلة داخل صنف جديد. البرومبت يطلب كلمات بسيطة من كلمة واحدة يعرفها الجميع.", 13, 0xFFD8D3F7));
        s.addView(hero);
        s.addView(space(16));

        s.addView(sectionHeader("بيانات الصنف", "الاسم والعدد"));
        s.addView(space(8));

        nameField = input("اسم الصنف الجديد… مثال: أكلات شامية", false);
        s.addView(labeled("اسم الصنف", nameField));
        s.addView(space(10));

        countField = input("عدد السير المطلوب (١٠ – ١٥٠)", false);
        countField.setInputType(InputType.TYPE_CLASS_NUMBER);
        countField.setText("40");
        s.addView(labeled("عدد السير", countField));
        s.addView(space(16));

        s.addView(sectionHeader("البرومبت الإنجليزي الطويل", "انسخه كما هو"));
        s.addView(space(8));

        LinearLayout promptCard = cardAlt();
        promptPreview = label("", 11, COL_MUTED);
        promptPreview.setTypeface(android.graphics.Typeface.MONOSPACE);
        promptPreview.setTextIsSelectable(true);
        promptPreview.setLineSpacing(dp(3), 1f);
        promptCard.addView(promptPreview);
        s.addView(promptCard);
        s.addView(space(8));

        LinearLayout promptButtons = row();
        TextView copy = primaryButton("📋 انسخ البرومبت");
        copy.setOnClickListener(v -> {
            Ui.haptic(v);
            copyText(promptPreview.getText().toString());
            toast("تم نسخ البرومبت. الصقه في تطبيق الذكاء الاصطناعي.");
        });
        promptButtons.addView(copy, weight());
        promptButtons.addView(hspace(8));
        TextView openHint = ghostButton("ثم ارجع والصق الرد");
        promptButtons.addView(openHint, weight());
        s.addView(promptButtons);
        s.addView(space(16));

        s.addView(sectionHeader("جواب الذكاء الاصطناعي", "سطر واحد لكل سيرة"));
        s.addView(space(8));

        pasteField = input("الصق هنا الجواب… كل سطر = سيرة", true);
        pasteField.setMinLines(6);
        pasteField.setGravity(Gravity.TOP | Gravity.START);
        pasteField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { parsePasted(); }
        });
        s.addView(pasteField, matchWrap());
        s.addView(space(8));

        LinearLayout pasteButtons = row();
        TextView paste = primaryButton("📥 الصق من الحافظة");
        paste.setOnClickListener(v -> {
            Ui.haptic(v);
            pasteFromClipboard();
        });
        pasteButtons.addView(paste, weight());
        pasteButtons.addView(hspace(8));
        TextView clear = ghostButton("مسح");
        clear.setOnClickListener(v -> {
            Ui.haptic(v);
            pasteField.setText("");
        });
        pasteButtons.addView(clear, weight());
        s.addView(pasteButtons);
        s.addView(space(12));

        parsedInfo = label("لم يتم لصق أي سير بعد.", 12, COL_MUTED);
        s.addView(parsedInfo);
        s.addView(space(8));

        linesPreview = column();
        s.addView(linesPreview);
        s.addView(space(16));

        saveButton = primaryButton("💾 إنشاء الصنف وحفظ السير");
        saveButton.setEnabled(false);
        saveButton.setAlpha(0.5f);
        saveButton.setOnClickListener(v -> saveCategory());
        s.addView(saveButton, matchWrap());
        s.addView(space(8));
        TextView note = label("إن كان اسم الصنف موجوداً مسبقاً، اختر اسماً آخر أو أضف السير من شاشة الصنف نفسه.", 11, COL_MUTED);
        note.setGravity(Gravity.CENTER);
        s.addView(note, matchWrap());

        nameField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { refreshPrompt(); refreshSaveState(); }
        });
        countField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { refreshPrompt(); }
        });

        refreshPrompt();
    }

    private EditText input(String hint, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(COL_TEXT);
        e.setHintTextColor(COL_MUTED);
        e.setTextSize(14);
        e.setBackgroundResource(R.drawable.bg_input);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        e.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        e.setInputType(InputType.TYPE_CLASS_TEXT | (multiline
                ? InputType.TYPE_TEXT_FLAG_MULTI_LINE
                : InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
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

    private int requestedCount() {
        try {
            int n = Integer.parseInt(countField.getText().toString().trim());
            return Math.max(10, Math.min(150, n));
        } catch (Exception e) {
            return 40;
        }
    }

    private void refreshPrompt() {
        String name = nameField.getText().toString().trim();
        String cat = name.isEmpty() ? "أكلات وأماكن سورية" : name;
        promptPreview.setText(Prompts.sirasPrompt(cat, requestedCount()));
    }

    private void copyText(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("برا السيرة", text));
    }

    private void pasteFromClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (!cm.hasPrimaryClip() || cm.getPrimaryClip() == null || cm.getPrimaryClip().getItemCount() == 0) {
            toast("الحافظة فارغة");
            return;
        }
        String raw = cm.getPrimaryClip().getItemAt(0).coerceToText(this).toString();
        if (raw.trim().isEmpty()) {
            toast("الحافظة فارغة");
            return;
        }
        pasteField.setText(raw);
        toast("تم اللصق. راجع المعاينة ثم احفظ.");
    }

    private void parsePasted() {
        parsedLines.clear();
        String raw = pasteField.getText().toString();
        Set<String> seen = new LinkedHashSet<>();
        for (String line : raw.split("\\r?\\n")) {
            String t = cleanLine(line);
            if (t.isEmpty()) continue;
            if (!t.matches(".*[\\u0600-\\u06FF].*")) continue; // Arabic only
            if (t.length() > 80) continue;
            if (seen.add(t)) parsedLines.add(t);
        }
        renderPreview();
        refreshSaveState();
    }

    private String cleanLine(String line) {
        String t = line == null ? "" : line.trim();
        t = t.replaceAll("^[\\s\\-\\*•#\\d\\.\\)\\]\\[\\\"'«»]+", "");
        t = t.replaceAll("[\\s\\-\\*•#\\\"'«»]+$", "");
        t = t.replaceAll("^\\d+\\s*[-.)]\\s*", "");
        return t.trim();
    }

    private void renderPreview() {
        linesPreview.removeAllViews();
        if (parsedLines.isEmpty()) {
            parsedInfo.setText("لم يتم العثور على أسطر عربية صالحة. تأكد أن كل سيرة في سطر مستقل.");
            parsedInfo.setTextColor(COL_MUTED);
            return;
        }
        parsedInfo.setText("تم العثور على " + parsedLines.size() + " سيرة صالحة (بعد إزالة التكرار).");
        parsedInfo.setTextColor(COL_SUCCESS);

        LinearLayout box = cardAlt();
        int preview = Math.min(parsedLines.size(), 9);
        for (int i = 0; i < preview; i++) {
            LinearLayout r = row();
            r.setPadding(0, dp(3), 0, dp(3));
            TextView num = tv(String.valueOf(i + 1), 11, COL_ACCENT, true);
            num.setLayoutParams(new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(num);
            r.addView(tv(parsedLines.get(i), 13, COL_TEXT, false), weight());
            box.addView(r);
        }
        if (parsedLines.size() > preview) {
            box.addView(space(4));
            box.addView(label("… و" + (parsedLines.size() - preview) + " سيرة أخرى", 11, COL_MUTED));
        }
        linesPreview.addView(box);
    }

    private void refreshSaveState() {
        boolean ok = !nameField.getText().toString().trim().isEmpty() && !parsedLines.isEmpty();
        saveButton.setEnabled(ok);
        saveButton.setAlpha(ok ? 1f : 0.5f);
    }

    private void saveCategory() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) { toast("اكتب اسم الصنف أولاً"); return; }
        if (name.length() > 32) { toast("اسم الصنف طويل جداً"); return; }
        if (parsedLines.isEmpty()) { toast("الصق جواب الذكاء الاصطناعي أولاً"); return; }
        if (db.category(name) != null) {
            toast("يوجد صنف بنفس الاسم. اختر اسماً آخر.");
            return;
        }
        Category cat = new Category(name, "صنف مولّد بالذكاء الاصطناعي بطابع سوري", "✨", "#7C5CFF");
        db.upsertCategory(cat);
        db.getWritableDatabase().beginTransaction();
        try {
            for (String line : parsedLines) {
                db.addSira(new Sira(line, "", name, "", "[]", true));
            }
            db.getWritableDatabase().setTransactionSuccessful();
        } catch (Exception ignored) {
        } finally {
            db.getWritableDatabase().endTransaction();
        }
        toast("تم إنشاء صنف «" + name + "» بـ " + parsedLines.size() + " سيرة");
        finish();
    }
}
