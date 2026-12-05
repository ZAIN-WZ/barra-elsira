package com.sira.menbarra;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.sira.menbarra.data.RoundRecord;
import com.sira.menbarra.ui.BaseActivity;
import com.sira.menbarra.util.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.List;

public class HistoryActivity extends BaseActivity {
    private boolean favOnly = false;
    private LinearLayout listBox;
    private TextView favChip, allChip;
    private TextView emptyView;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "سجل الجولات");

        LinearLayout chips = row();
        allChip = chip("كل الجولات", true);
        allChip.setOnClickListener(v -> { favOnly = false; syncChips(); render(); });
        favChip = chip("⭐ المفضلة", false);
        favChip.setOnClickListener(v -> { favOnly = true; syncChips(); render(); });
        chips.addView(allChip);
        chips.addView(hspace(8));
        chips.addView(favChip);
        s.addView(chips);
        s.addView(space(14));

        listBox = column();
        s.addView(listBox);
        render();
    }

    private void syncChips() {
        allChip.setBackgroundResource(!favOnly ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        allChip.setTextColor(!favOnly ? Color.WHITE : COL_TEXT);
        favChip.setBackgroundResource(favOnly ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        favChip.setTextColor(favOnly ? Color.WHITE : COL_TEXT);
    }

    private void render() {
        listBox.removeAllViews();
        List<RoundRecord> rounds = db.rounds(favOnly);
        if (rounds.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(36), dp(20), dp(36));
            empty.addView(tv("🗂️", 38, COL_MUTED, false));
            empty.addView(space(8));
            TextView t = label(favOnly ? "لا توجد جولات مفضلة بعد" : "لم تلعب أي جولة بعد", 14, COL_MUTED);
            t.setGravity(Gravity.CENTER);
            empty.addView(t);
            listBox.addView(empty);
            return;
        }
        for (RoundRecord r : rounds) {
            LinearLayout c = card();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            c.setLayoutParams(lp);

            LinearLayout top = row();
            top.addView(tv(r.category == null ? "—" : r.category, 12, COL_ACCENT, true));
            top.addView(hspace(8));
            top.addView(label(Ui.date(r.date), 11, COL_MUTED));
            top.addView(new View(this), weight());
            TextView star = tv(r.favorite ? "★" : "☆", 22, r.favorite ? COL_ACCENT : COL_MUTED, false);
            star.setPadding(dp(6), 0, dp(6), 0);
            star.setClickable(true);
            star.setOnClickListener(v -> {
                Ui.haptic(v);
                db.setFavorite(r.id, !r.favorite);
                render();
            });
            top.addView(star);
            c.addView(top);
            c.addView(space(6));

            String siraTitle = r.siraTitle == null || r.siraTitle.isEmpty() ? "سيرة" : r.siraTitle;
            c.addView(tv("سيرة: " + siraTitle, 16, COL_TEXT, true));
            c.addView(space(4));
            LinearLayout meta = row();
            meta.addView(label("براها: " + (r.outsider == null ? "؟" : r.outsider), 12, COL_DANGER));
            meta.addView(hspace(10));
            meta.addView(label(modeName(r.mode), 11, COL_MUTED));
            c.addView(meta);

            if (r.hokm != null && !r.hokm.isEmpty()) {
                c.addView(space(6));
                LinearLayout hk = row();
                hk.addView(tv("⚖️", 13, COL_ACCENT, false));
                hk.addView(hspace(4));
                TextView h = label(r.hokm, 12, 0xFFD8D3F7);
                h.setMaxLines(2);
                h.setEllipsize(android.text.TextUtils.TruncateAt.END);
                hk.addView(h, weight());
                c.addView(hk);
            }

            c.addView(space(8));
            TextView details = ghostButton("عرض التفاصيل");
            details.setOnClickListener(v -> { Ui.haptic(v); showDetails(r); });
            c.addView(details, matchWrap());
            listBox.addView(c);
        }
    }

    private void showDetails(RoundRecord r) {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(18), dp(20), dp(10));

        box.addView(label(Ui.date(r.date) + " • " + modeName(r.mode), 12, COL_MUTED));
        box.addView(space(8));
        box.addView(tv("السيرة: " + r.siraTitle, 16, COL_TEXT, true));
        box.addView(space(4));
        box.addView(label("برا السيرة: " + r.outsider, 14, COL_DANGER));
        if (r.hokm != null && !r.hokm.isEmpty()) {
            box.addView(space(4));
            box.addView(label("الحكم: " + r.hokm, 13, COL_ACCENT));
        }
        box.addView(divider());

        try {
            JSONObject pts = new JSONObject(r.points == null ? "{}" : r.points);
            if (pts.length() > 0) {
                box.addView(tv("تغيّر النقاط", 14, COL_TEXT, true));
                box.addView(space(6));
                Iterator<String> it = pts.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    int v = pts.optInt(k);
                    LinearLayout row = row();
                    row.addView(tv(k, 13, COL_TEXT, false), weight());
                    row.addView(tv((v >= 0 ? "+" : "") + v, 13, v >= 0 ? COL_SUCCESS : COL_DANGER, true));
                    box.addView(row);
                }
                box.addView(divider());
            }

            JSONObject votes = new JSONObject(r.votes == null ? "{}" : r.votes);
            if (votes.length() > 0) {
                box.addView(tv("التصويت", 14, COL_TEXT, true));
                box.addView(space(6));
                Iterator<String> it = votes.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    String v = votes.optString(k);
                    LinearLayout row = row();
                    row.addView(tv(k, 13, COL_MUTED, false), weight());
                    row.addView(tv("→ " + v, 13, COL_TEXT, false));
                    box.addView(row);
                }
                box.addView(divider());
            }

            JSONObject pen = new JSONObject(r.penalties == null ? "{}" : r.penalties);
            if (pen.length() > 0) {
                box.addView(tv("العقوبات", 14, COL_TEXT, true));
                box.addView(space(6));
                Iterator<String> it = pen.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    LinearLayout row = row();
                    row.addView(tv(k, 13, COL_MUTED, false), weight());
                    row.addView(tv(pen.optInt(k) + " نقطة", 13, COL_DANGER, true));
                    box.addView(row);
                }
            }
        } catch (Exception ignored) {}

        sc.addView(box);
        new AlertDialog.Builder(this)
                .setTitle("تفاصيل الجولة")
                .setView(sc)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("حذف", (d, w) -> {
                    db.deleteRound(r.id);
                    render();
                    toast("تم حذف الجولة");
                })
                .show();
    }

    private String modeName(String mode) {
        if ("memberMode".equals(mode)) return "وضع الأعضاء";
        return "وضع النقاط";
    }
}
