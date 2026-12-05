package com.sira.menbarra;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.BackupManager;
import com.sira.menbarra.util.Prefs;
import com.sira.menbarra.util.Ui;

import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SettingsActivity extends BaseActivity {
    private static final int REQ_EXPORT = 7101;
    private static final int REQ_IMPORT = 7102;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "الإعدادات");

        s.addView(sectionHeader("التجربة", "على جهازك فقط"));
        s.addView(space(8));
        LinearLayout taste = card();
        taste.addView(toggleRow("الاهتزاز عند اللمس", "استجابة خفيفة لكل زر", Prefs.haptics(this), v -> Prefs.setHaptics(this, v)));
        taste.addView(divider());
        taste.addView(toggleRow("أصوات الواجهة", "نغمات قصيرة عند التفاعل", Prefs.sound(this), v -> Prefs.setSound(this, v)));
        taste.addView(divider());
        taste.addView(toggleRow("معاقبة الإجابة المضللة", "زر خصم ٥٠ نقطة بعد كل جولة", Prefs.penalty(this), v -> Prefs.setPenalty(this, v)));
        s.addView(taste);
        s.addView(space(20));

        s.addView(sectionHeader("النسخ الاحتياطي", "تصدير واستيراد كامل"));
        s.addView(space(8));
        LinearLayout backup = card();
        TextView exp = primaryButton("⬆️  تصدير كل البيانات");
        exp.setOnClickListener(v -> exportData());
        backup.addView(exp, matchWrap());
        backup.addView(space(10));
        TextView imp = secondaryButton("⬇️  استيراد نسخة احتياطية");
        imp.setOnClickListener(v -> importData());
        backup.addView(imp, matchWrap());
        backup.addView(space(10));
        TextView note = label("يشمل: السير، الكلمات، الأحكام، اللاعبين، النقاط، السجل، والقدرات. ملف ZIP واحد.", 11, COL_MUTED);
        note.setGravity(Gravity.CENTER);
        backup.addView(note);
        s.addView(backup);
        s.addView(space(20));

        s.addView(sectionHeader("البيانات", "بحذر"));
        s.addView(space(8));
        LinearLayout data = card();
        data.addView(actionRow("🔄", "تصفير نقاط اللاعبين", "يبقي الأسماء والقدرات", () -> confirm("تصفير النقاط", "ستعود نقاط جميع اللاعبين إلى صفر.", () -> {
            db.resetPoints();
            toast("تم تصفير النقاط");
        })));
        data.addView(divider());
        data.addView(actionRow("🗑️", "مسح سجل الجولات", "يحذف كل الجولات السابقة", () -> confirm("مسح السجل", "لا يمكن التراجع عن حذف سجل الجولات.", () -> {
            db.clearRounds();
            toast("تم مسح السجل");
        })));
        data.addView(divider());
        data.addView(actionRow("⚠️", "مسح كل المحتوى المخصص", "السير المضافة والأحكام المخصصة فقط", () -> confirm("مسح المحتوى المخصص", "ستُحذف السير والأحكام التي أضفتها أنت. المحتوى الأصلي يبقى.", () -> {
            for (com.sira.menbarra.data.Sira sira : db.allSiras()) if (sira.custom) db.deleteSira(sira.id);
            for (com.sira.menbarra.data.Hokm h : db.hokm(null)) if (h.custom) db.deleteHokm(h.id);
            toast("تم مسح المحتوى المخصص");
        })));
        s.addView(data);
        s.addView(space(20));

        LinearLayout about = heroCard();
        about.addView(tv("برا السيرة", 20, 0xFFFFFFFF, true));
        about.addView(space(4));
        about.addView(label("الإصدار 1.0 • يعمل دون إنترنت", 12, 0xFFD8D3F7));
        about.addView(space(8));
        about.addView(label("لا إعلانات، لا تتبّع، ولا جمع بيانات. كل شيء محفوظ على جهازك، وأنت من يملك نسخة احتياطية كاملة.", 12, 0xFFD8D3F7));
        s.addView(about);
        s.addView(space(18));
        TextView how = ghostButton("كيف نلعب؟");
        how.setOnClickListener(v -> go(HowToPlayActivity.class));
        s.addView(how, matchWrap());
    }

    private View actionRow(String emoji, String title, String desc, Runnable action) {
        LinearLayout r = row();
        r.setPadding(0, dp(2), 0, dp(2));
        TextView e = tv(emoji, 18, 0xFFFFFFFF, false);
        e.setGravity(Gravity.CENTER);
        e.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        r.addView(e);
        r.addView(hspace(8));
        LinearLayout t = column();
        t.addView(tv(title, 14, COL_TEXT, true));
        t.addView(label(desc, 11, COL_MUTED));
        r.addView(t, weight());
        TextView go = tv("›", 24, COL_MUTED, false);
        r.addView(go);
        r.setClickable(true);
        r.setFocusable(true);
        r.setOnClickListener(v -> { Ui.haptic(v); action.run(); });
        return r;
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

    private void confirm(String title, String msg, Runnable yes) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("تأكيد", (d, w) -> yes.run())
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void exportData() {
        String name = "barra-elsira-" + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ".zip";
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        i.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, REQ_EXPORT);
    }

    private void importData() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_IMPORT);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == REQ_EXPORT) {
            ProgressDialog pd = progress("جارٍ تصدير النسخة…");
            new Thread(() -> {
                try {
                    OutputStream os = getContentResolver().openOutputStream(uri);
                    BackupManager.export(this, os);
                    if (os != null) { os.flush(); os.close(); }
                    runOnUiThread(() -> { pd.dismiss(); toast("تم التصدير بنجاح"); });
                } catch (Exception e) {
                    runOnUiThread(() -> { pd.dismiss(); toast("تعذّر التصدير: " + e.getMessage()); });
                }
            }).start();
        } else if (req == REQ_IMPORT) {
            new AlertDialog.Builder(this)
                    .setTitle("طريقة الاستيراد")
                    .setMessage("هل تريد دمج النسخة مع بياناتك الحالية، أم استبدال كل شيء؟")
                    .setPositiveButton("دمج", (d, w) -> doImport(uri, false))
                    .setNeutralButton("استبدال كامل", (d, w) -> doImport(uri, true))
                    .setNegativeButton("إلغاء", null)
                    .show();
        }
    }

    private ProgressDialog progress(String msg) {
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage(msg);
        pd.setCancelable(false);
        pd.show();
        return pd;
    }

    private void doImport(Uri uri, boolean replace) {
        ProgressDialog pd = progress("جارٍ الاستيراد…");
        new Thread(() -> {
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                int[] counts = BackupManager.importFrom(this, is, replace);
                if (is != null) is.close();
                runOnUiThread(() -> {
                    pd.dismiss();
                    new AlertDialog.Builder(this)
                            .setTitle("تم الاستيراد")
                            .setMessage((replace ? "تم الاستبدال الكامل.\n\n" : "تم الدمج.\n\n")
                                    + "السير: " + counts[0] + "\nاللاعبون: " + counts[1] + "\nالأحكام: " + counts[2] + "\nالجولات: " + counts[3])
                            .setPositiveButton("تم", null).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> { pd.dismiss(); toast("تعذّر الاستيراد: " + e.getMessage()); });
            }
        }).start();
    }
}
